package io.github.nemynew.expressiveweather.ui.rear

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.util.LocaleUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * クイック設定パネル（HyperOS コントロールセンター）から 1 タップで背面ディスプレイ天気モードを起動するタイル。
 *
 * 1. Shizuku 稼働＋権限許可済みの場合：MRSS と同等の特権エンジンで Xiaomi 妙享背屏 (Display #1 等) へ直接起動
 * 2. 通常権限で背面ディスプレイ検出済みの場合：ActivityOptions.setLaunchDisplayId で直接起動
 * 3. いずれも未検出・未許可の場合：背面ディスプレイ設定＆シミュレーター画面を開く
 */
class RearDisplayTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        ShizukuRearBridge.refreshState(applicationContext)
        val shizuku = ShizukuRearBridge.state.value
        val shizukuReady = shizuku.isShizukuRunning && shizuku.isPermissionGranted
        val rear = RearDisplayController.findPrimaryRearDisplay(applicationContext)
        val shizukuDisp = shizuku.discoveredDisplays.firstOrNull()
        val lang = LocaleUtils.getSavedLanguage(applicationContext)

        tile.label = when (lang) {
            AppLanguage.JAPANESE -> "背面天気"
            AppLanguage.KOREAN -> "후면 날씨"
            AppLanguage.ENGLISH -> "Rear Weather"
            AppLanguage.SIMPLIFIED_CHINESE -> "背屏天气"
            AppLanguage.TRADITIONAL_CHINESE -> "背屏天氣"
            AppLanguage.SPANISH -> "Clima trasero"
            AppLanguage.FRENCH -> "Météo arrière"
            AppLanguage.PORTUGUESE -> "Clima traseiro"
            AppLanguage.RUSSIAN -> "Тыльный экран"
            AppLanguage.VIETNAMESE -> "Màn hình phụ"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                shizuku.isKeepAliveRunning -> "Shizuku #${shizuku.activeTargetDisplayId}"
                rear != null -> rear.resolutionLabel
                shizukuReady && shizukuDisp != null -> "Shizuku #${shizukuDisp.displayId}"
                shizukuReady -> "Shizuku Ready"
                else -> when (lang) {
                    AppLanguage.JAPANESE -> "背面画面設定"
                    AppLanguage.KOREAN -> "후면 화면 설정"
                    AppLanguage.ENGLISH -> "Rear Display"
                    AppLanguage.SIMPLIFIED_CHINESE -> "背屏设置"
                    AppLanguage.TRADITIONAL_CHINESE -> "背屏設定"
                    AppLanguage.SPANISH -> "Pantalla trasera"
                    AppLanguage.FRENCH -> "Écran arrière"
                    AppLanguage.PORTUGUESE -> "Tela traseira"
                    AppLanguage.RUSSIAN -> "Настройки"
                    AppLanguage.VIETNAMESE -> "Cài đặt"
                }
            }
        }
        tile.state = if (rear != null || shizukuReady) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        ShizukuRearBridge.refreshState(applicationContext)
        val shizuku = ShizukuRearBridge.state.value
        val shizukuReady = shizuku.isShizukuRunning && shizuku.isPermissionGranted
        val rear = RearDisplayController.findPrimaryRearDisplay(applicationContext)

        if (shizukuReady) {
            val targetId = rear?.displayId
                ?: shizuku.discoveredDisplays.firstOrNull()?.displayId
                ?: 1
            tileScope.launch {
                val discovered = ShizukuRearBridge.discoverDisplaysPrivileged(applicationContext)
                val resolvedId = rear?.displayId ?: discovered.firstOrNull()?.displayId ?: targetId
                ShizukuRearBridge.launchRearActivityWithOutcome(applicationContext, resolvedId)
            }
            return
        }

        if (rear != null) {
            val launched = RearDisplayController.launchRearActivityOnDisplay(applicationContext, rear.displayId)
            if (launched) return
        }

        val settingsIntent = Intent(applicationContext, RearDisplaySettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                4018,
                settingsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pending)
        } else {
            startActivityAndCollapseLegacy(settingsIntent)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun startActivityAndCollapseLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }
}
