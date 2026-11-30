package com.expressiveaether.app.ui.rear

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.expressiveaether.app.R
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.RearDisplayPreferences
import com.expressiveaether.app.util.LocaleUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * GitHub 版専用：Shizuku による背面ディスプレイ永続化（キープアライブ＆OS AOD 割り込み自動復帰）
 * フォアグラウンドサービス。
 *
 * - 背面ディスプレイ (display 1 等) へ定期的にウェイクパルスを送信し HyperOS タイムアウトを回避
 * - com.xiaomi.subscreencenter 等の OS 標準 AOD 割り込みを検知して RearDisplayActivity へ自動復帰
 * - 近接センサー検知時（伏せ置き・ポケット収納中）は自動一時停止してバッテリー＆OLED焼き付きを保護
 */
class RearDisplayKeepAliveService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START = "com.expressiveaether.app.rear.SHIZUKU_START"
        const val ACTION_STOP = "com.expressiveaether.app.rear.SHIZUKU_STOP"
        const val EXTRA_DISPLAY_ID = "extra_rear_display_id"

        private const val CHANNEL_ID = "rear_display_shizuku_keepalive"
        private const val NOTIFICATION_ID = 4918
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watchdogJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var sensorManager: SensorManager? = null
    private var proximitySensor: Sensor? = null
    private var unlockReceiver: BroadcastReceiver? = null

    @Volatile
    private var isNearProximity: Boolean = false

    @Volatile
    private var targetDisplayId: Int = 1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopWatchdogAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val requestedId = intent?.getIntExtra(EXTRA_DISPLAY_ID, -1) ?: -1
                targetDisplayId = if (requestedId > 0) {
                    requestedId
                } else {
                    RearDisplayController.findPrimaryRearDisplay(this)?.displayId
                        ?: ShizukuRearBridge.state.value.discoveredDisplays.firstOrNull()?.displayId
                        ?: 1
                }
                startForegroundInternal()
                startProximitySensorIfAvailable()
                registerUnlockReceiver()
                startWatchdogLoop()
                return START_STICKY
            }
        }
    }

    /**
     * HyperOS 3 のロック画面ホワイトリスト制限で一時的に背面起動が保留された場合、
     * 端末のロック解除（ACTION_USER_PRESENT）を検知した瞬間に自動で背面ディスプレイへ即復帰する。
     */
    private fun registerUnlockReceiver() {
        if (unlockReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action != Intent.ACTION_USER_PRESENT) return
                val cfg = RearDisplayPreferences.load(applicationContext)
                if (!cfg.shizukuAutoRecoverFromAod) return
                if (cfg.shizukuProximityGuard && isNearProximity) return
                serviceScope.launch {
                    ShizukuRearBridge.launchRearActivityWithOutcome(applicationContext, targetDisplayId)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        unlockReceiver = receiver
    }

    private fun startForegroundInternal() {
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (wakeLock == null && pm != null) {
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ExpressiveWeather::RearShizukuWatchdog"
            ).apply {
                setReferenceCounted(false)
                acquire(60 * 60 * 1000L)
            }
        }
    }

    private fun startProximitySensorIfAvailable() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        sensorManager = sm
        val sensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) ?: return
        proximitySensor = sensor
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun startWatchdogLoop() {
        watchdogJob?.cancel()
        ShizukuRearBridge.updateKeepAliveServiceState(
            running = true,
            displayId = targetDisplayId,
            proximityPaused = false
        )

        watchdogJob = serviceScope.launch {
            val initCfg = RearDisplayPreferences.load(applicationContext)
            if (initCfg.shizukuRearDpi > 0) {
                ShizukuRearBridge.applyRearDisplayDpi(applicationContext, targetDisplayId, initCfg.shizukuRearDpi)
            }
            if (initCfg.shizukuRearRotation in 0..3) {
                ShizukuRearBridge.applyRearDisplayRotation(applicationContext, targetDisplayId, initCfg.shizukuRearRotation)
            }
            // 起動直後に一度背面ディスプレイへ確実に立ち上げ
            ShizukuRearBridge.launchRearActivityWithOutcome(applicationContext, targetDisplayId)

            var wasPaused = false
            while (isActive) {
                val cfg = RearDisplayPreferences.load(applicationContext)
                val intervalMs = cfg.shizukuIntervalSeconds.coerceIn(5, 30) * 1000L
                val shouldPauseForProximity = cfg.shizukuProximityGuard && isNearProximity

                if (shouldPauseForProximity) {
                    if (!wasPaused) {
                        wasPaused = true
                        ShizukuRearBridge.updateKeepAliveServiceState(
                            running = true,
                            displayId = targetDisplayId,
                            proximityPaused = true
                        )
                    }
                    delay(1500L)
                    continue
                }

                if (wasPaused) {
                    wasPaused = false
                    ShizukuRearBridge.updateKeepAliveServiceState(
                        running = true,
                        displayId = targetDisplayId,
                        proximityPaused = false
                    )
                    // 伏せ置き・ポケットから取り出された瞬間に即復帰
                    ShizukuRearBridge.launchRearActivityPrivileged(applicationContext, targetDisplayId)
                }

                // WakeLock 更新
                wakeLock?.let { wl ->
                    if (!wl.isHeld) wl.acquire(60 * 60 * 1000L)
                }

                ShizukuRearBridge.sendKeepAliveAndWatchdog(
                    context = applicationContext,
                    displayId = targetDisplayId,
                    autoRecoverFromAod = cfg.shizukuAutoRecoverFromAod
                )
                delay(intervalMs)
            }
        }
    }

    private fun stopWatchdogAndSelf() {
        watchdogJob?.cancel()
        watchdogJob = null
        releaseResources()
        ShizukuRearBridge.updateKeepAliveServiceState(
            running = false,
            displayId = -1,
            proximityPaused = false
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseResources() {
        unlockReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        unlockReceiver = null
        sensorManager?.unregisterListener(this)
        sensorManager = null
        proximitySensor = null
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        watchdogJob?.cancel()
        releaseResources()
        ShizukuRearBridge.updateKeepAliveServiceState(
            running = false,
            displayId = -1,
            proximityPaused = false
        )
        ShizukuRearBridge.unbindUserService()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_PROXIMITY) return
        val maxRange = event.sensor.maximumRange.coerceAtLeast(1f)
        val dist = event.values.firstOrNull() ?: maxRange
        isNearProximity = dist < maxRange && dist < 4.0f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val lang = LocaleUtils.getSavedLanguage(this)
            val channel = NotificationChannel(
                CHANNEL_ID,
                channelName(lang),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val lang = LocaleUtils.getSavedLanguage(this)
        val openIntent = Intent(this, RearDisplaySettingsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, RearDisplayKeepAliveService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fluent_weather_partly_cloudy_day_24)
            .setContentTitle(notifTitle(lang))
            .setContentText(notifBody(lang, targetDisplayId))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, stopActionText(lang), stopPending)
            .build()
    }

    private fun channelName(lang: AppLanguage): String = when (lang) {
        AppLanguage.JAPANESE -> "背面ディスプレイ永続化 (Shizuku)"
        AppLanguage.KOREAN -> "후면 디스플레이 유지 (Shizuku)"
        AppLanguage.ENGLISH -> "Rear Display Keep-Alive (Shizuku)"
        AppLanguage.HINDI -> "Rear Display Keep-Alive (Shizuku)"
        AppLanguage.SIMPLIFIED_CHINESE -> "背屏常驻保活 (Shizuku)"
        AppLanguage.TRADITIONAL_CHINESE -> "背屏常駐保活 (Shizuku)"
        AppLanguage.SPANISH -> "Pantalla trasera activa (Shizuku)"
        AppLanguage.FRENCH -> "Maintien écran arrière (Shizuku)"
        AppLanguage.PORTUGUESE -> "Tela traseira ativa (Shizuku)"
        AppLanguage.RUSSIAN -> "Удержание заднего экрана (Shizuku)"
        AppLanguage.VIETNAMESE -> "Giữ màn hình sau (Shizuku)"
    }

    private fun notifTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.JAPANESE -> "背面ディスプレイ永続化が稼働中"
        AppLanguage.KOREAN -> "후면 디스플레이 유지 실행 중"
        AppLanguage.ENGLISH -> "Rear Display Keep-Alive Active"
        AppLanguage.HINDI -> "Rear Display Keep-Alive Active"
        AppLanguage.SIMPLIFIED_CHINESE -> "背屏 Shizuku 常驻保活运行中"
        AppLanguage.TRADITIONAL_CHINESE -> "背屏 Shizuku 常駐保活運作中"
        AppLanguage.SPANISH -> "Pantalla trasera persistente activa"
        AppLanguage.FRENCH -> "Maintien de l'écran arrière actif"
        AppLanguage.PORTUGUESE -> "Tela traseira persistente ativa"
        AppLanguage.RUSSIAN -> "Удержание заднего экрана активно"
        AppLanguage.VIETNAMESE -> "Đang giữ màn hình phụ hoạt động"
    }

    private fun notifBody(lang: AppLanguage, displayId: Int): String = when (lang) {
        AppLanguage.JAPANESE -> "ディスプレイ #$displayId を OS AOD への切替から保護中"
        AppLanguage.KOREAN -> "디스플레이 #$displayId 의 OS AOD 전환을 방지하는 중"
        AppLanguage.ENGLISH -> "Keeping Display #$displayId awake and guarding against OS AOD"
        AppLanguage.HINDI -> "Keeping Display #$displayId awake and guarding against OS AOD"
        AppLanguage.SIMPLIFIED_CHINESE -> "正在保护副屏 #$displayId 防止自动切回系统 AOD"
        AppLanguage.TRADITIONAL_CHINESE -> "正在保護副螢幕 #$displayId 防止自動切回系統 AOD"
        AppLanguage.SPANISH -> "Manteniendo pantalla #$displayId activa frente al AOD"
        AppLanguage.FRENCH -> "Maintien de l'écran #$displayId actif contre l'AOD système"
        AppLanguage.PORTUGUESE -> "Mantendo tela #$displayId ativa contra o AOD do sistema"
        AppLanguage.RUSSIAN -> "Защита экрана #$displayId от перехода в системный AOD"
        AppLanguage.VIETNAMESE -> "Đang giữ màn hình #$displayId tránh chuyển về AOD hệ thống"
    }

    private fun stopActionText(lang: AppLanguage): String = when (lang) {
        AppLanguage.JAPANESE -> "停止"
        AppLanguage.KOREAN -> "중지"
        AppLanguage.ENGLISH -> "Stop"
        AppLanguage.HINDI -> "Stop"
        AppLanguage.SIMPLIFIED_CHINESE -> "停止"
        AppLanguage.TRADITIONAL_CHINESE -> "停止"
        AppLanguage.SPANISH -> "Detener"
        AppLanguage.FRENCH -> "Arrêter"
        AppLanguage.PORTUGUESE -> "Parar"
        AppLanguage.RUSSIAN -> "Остановить"
        AppLanguage.VIETNAMESE -> "Dừng"
    }
}
