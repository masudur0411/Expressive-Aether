package io.github.nemynew.expressiveweather.ui.rear

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.nemynew.expressiveweather.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuProvider

/**
 * GitHub 版専用：Shizuku (UID 2000 Shell / UID 0 Root) 連携ブリッジ。
 * Xiaomi 18 Pro Max / 17 Pro 等の背面ディスプレイで OS 標準 AOD へ自動切替されてしまう問題に対し、
 * - 背面ディスプレイ専用キーイベント／ウェイクパルス (input -d <id> keyevent)
 * - OS AOD (com.xiaomi.subscreencenter) 割り込み検知＆自動復帰 (am start --display <id>)
 * を Root 不要で提供する。
 */
object ShizukuRearBridge {
    private const val TAG = "ShizukuRearBridge"
    private const val REQUEST_CODE_SHIZUKU = 9180
    private const val SHIZUKU_MANAGER_PKG = "moe.shizuku.privileged.api"

    const val isSupportedInBuild: Boolean = true

    private val _state = MutableStateFlow(ShizukuRearState(isSupportedInBuild = true))
    val state: StateFlow<ShizukuRearState> = _state.asStateFlow()

    private val userServiceFlow = MutableStateFlow<IShizukuRearService?>(null)
    private val bindMutex = Mutex()
    private var appContext: Context? = null
    private var listenersRegistered = false
    private var activeUserServiceArgs: Shizuku.UserServiceArgs? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        appContext?.let { refreshState(it) }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userServiceFlow.value = null
        _state.update {
            it.copy(
                isShizukuRunning = false,
                isPermissionGranted = false,
                isUserServiceBound = false,
                privilegedUid = -1
            )
        }
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { reqCode, grantResult ->
        if (reqCode == REQUEST_CODE_SHIZUKU) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            _state.update { it.copy(isPermissionGranted = granted) }
            appContext?.let { refreshState(it) }
        }
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null || !service.pingBinder()) return
            val iface = IShizukuRearService.Stub.asInterface(service)
            userServiceFlow.value = iface
            val uid = try {
                iface.uid
            } catch (_: Exception) {
                -1
            }
            _state.update {
                it.copy(
                    isUserServiceBound = true,
                    privilegedUid = uid
                )
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userServiceFlow.value = null
            _state.update { it.copy(isUserServiceBound = false, privilegedUid = -1) }
        }
    }

    fun attachListeners(context: Context) {
        appContext = context.applicationContext
        if (!listenersRegistered) {
            try {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permissionResultListener)
                listenersRegistered = true
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to register Shizuku listeners: ${e.message}")
            }
        }
        refreshState(context)
    }

    fun detachListeners() {
        if (!listenersRegistered) return
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        } catch (_: Throwable) {
        }
        listenersRegistered = false
    }

    fun refreshState(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val installed = isPackageInstalled(ctx, SHIZUKU_MANAGER_PKG)
        var running = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        if (installed && !running) {
            try {
                ShizukuProvider.requestBinderForNonProviderProcess(ctx)
                running = Shizuku.pingBinder()
            } catch (_: Throwable) {
            }
        }
        val granted = if (running) {
            try {
                if (Shizuku.isPreV11()) false
                else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (_: Throwable) {
                false
            }
        } else false

        val bound = userServiceFlow.value?.asBinder()?.isBinderAlive == true
        _state.update {
            it.copy(
                isSupportedInBuild = true,
                isShizukuInstalled = installed,
                isShizukuRunning = running,
                isPermissionGranted = granted,
                isUserServiceBound = bound
            )
        }
    }

    fun requestPermissionWithOutcome(context: Context): ShizukuRequestOutcome {
        refreshState(context)
        val cur = _state.value
        if (!cur.isShizukuInstalled && !cur.isShizukuRunning) {
            return ShizukuRequestOutcome.NOT_INSTALLED
        }
        if (!cur.isShizukuRunning) {
            return ShizukuRequestOutcome.NOT_RUNNING
        }
        return try {
            if (Shizuku.isPreV11()) return ShizukuRequestOutcome.PRE_V11
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                _state.update { it.copy(isPermissionGranted = true) }
                return ShizukuRequestOutcome.ALREADY_GRANTED
            }
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            ShizukuRequestOutcome.DIALOG_REQUESTED
        } catch (e: Throwable) {
            Log.w(TAG, "requestPermission failed: ${e.javaClass.name}: ${e.message}", e)
            ShizukuRequestOutcome.FAILED
        }
    }

    fun requestPermission(): Boolean {
        val ctx = appContext
        return if (ctx != null) {
            val res = requestPermissionWithOutcome(ctx)
            res == ShizukuRequestOutcome.ALREADY_GRANTED || res == ShizukuRequestOutcome.DIALOG_REQUESTED
        } else {
            try {
                if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    _state.update { it.copy(isPermissionGranted = true) }
                    return true
                }
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
                true
            } catch (e: Throwable) {
                Log.w(TAG, "requestPermission failed: ${e.message}")
                false
            }
        }
    }

    fun openShizukuManager(context: Context): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_MANAGER_PKG)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to open Shizuku Manager: ${e.message}")
            false
        }
    }

    fun openShizukuStore(context: Context): Boolean {
        return try {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$SHIZUKU_MANAGER_PKG")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(marketIntent)
            true
        } catch (_: Throwable) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://shizuku.rikka.app/")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(webIntent)
                true
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to open Shizuku store page: ${e.message}")
                false
            }
        }
    }

    internal suspend fun getOrBindService(context: Context): IShizukuRearService? = withContext(Dispatchers.IO) {
        val ctx = context.applicationContext
        appContext = ctx
        refreshState(ctx)
        val curState = _state.value
        if (!curState.isShizukuRunning || !curState.isPermissionGranted) return@withContext null

        bindMutex.withLock {
            val existing = userServiceFlow.value
            if (existing != null && existing.asBinder().isBinderAlive) {
                return@withLock existing
            }
            val args = Shizuku.UserServiceArgs(
                ComponentName(ctx.packageName, ShizukuRearUserService::class.java.name)
            )
                .daemon(false)
                .processNameSuffix("rear_shizuku")
                .debuggable(BuildConfig.DEBUG)
                .version(BuildConfig.VERSION_CODE)
            activeUserServiceArgs = args

            try {
                Shizuku.bindUserService(args, userServiceConnection)
            } catch (e: Throwable) {
                Log.w(TAG, "bindUserService failed: ${e.message}")
                return@withLock null
            }

            withTimeoutOrNull(4_000L) {
                userServiceFlow.filterNotNull().first()
            }
        }
    }

    internal fun unbindUserService() {
        val args = activeUserServiceArgs ?: return
        try {
            Shizuku.unbindUserService(args, userServiceConnection, true)
        } catch (_: Throwable) {
        }
        userServiceFlow.value = null
        _state.update { it.copy(isUserServiceBound = false, privilegedUid = -1) }
    }

    internal suspend fun execPrivileged(context: Context, command: String): String? = withContext(Dispatchers.IO) {
        val svc = getOrBindService(context) ?: return@withContext null
        try {
            svc.exec(command)
        } catch (e: Throwable) {
            Log.w(TAG, "execPrivileged failed: ${e.message}")
            userServiceFlow.value = null
            _state.update { it.copy(isUserServiceBound = false) }
            null
        }
    }

    /**
     * Shizuku 経由で `dumpsys display` を解析し、HyperOS が非公開化している背面ディスプレイも含めて全検出する。
     */
    suspend fun discoverDisplaysPrivileged(context: Context): List<ShizukuDisplayRecord> {
        val out = execPrivileged(
            context,
            "dumpsys display | grep -E 'DisplayInfo\\{|mDisplayId=' | head -n 40"
        ) ?: return emptyList()
        val parsed = HyperOsRearDiagnostics.parseDumpsysDisplays(out)
        val primary = parsed.firstOrNull()
        _state.update {
            it.copy(
                discoveredDisplays = parsed,
                targetDisplayPowerState = primary?.powerState ?: it.targetDisplayPowerState
            )
        }
        return parsed
    }

    /**
     * Shizuku 特権経由で対象ディスプレイ ID 上に RearDisplayActivity をマルチ戦略で起動・検証する。
     * - 背面ディスプレイを有効化／ウェイクアップ
     * - 独立タスクアフィニティ + 単一ウィンドウモードで直接起動
     * - 起動後に `Display #<id>` ブロックのみを精密検証し、他ディスプレイへ退避された場合はタスク移動を試行
     * - HyperOS 3 のロック画面ホワイトリスト制限 (`SECONDARY_DISPLAY_WHITE_PACKAGE`) を明示検知
     */
    suspend fun launchRearActivityWithOutcome(context: Context, displayId: Int): RearLaunchOutcome {
        val env = HyperOsRearDiagnostics.inspectEnvironment(context)
        val component = "${context.packageName}/${RearDisplayActivity::class.java.name}"

        // 1. 背面ディスプレイの電源状態を確認し、OFF なら有効化＆ウェイクパルス送信
        val displays = discoverDisplaysPrivileged(context)
        val targetInfo = displays.firstOrNull { it.displayId == displayId }
        if (targetInfo != null && targetInfo.powerState.equals("OFF", ignoreCase = true)) {
            execPrivileged(context, "cmd display enable-display $displayId")
        }
        execPrivileged(context, "input -d $displayId keyevent 224")

        // 2. 独立タスク (FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK = 0x10008000) で背面ディスプレイへ直接起動
        val amOut = execPrivileged(
            context,
            "am start --display $displayId --windowingMode 1 -f 0x10008000 -n $component"
        )
        if (amOut == null) {
            return RearLaunchOutcome(RearLaunchStatus.FAILED, "Shizuku service unavailable")
        }

        // 3. 実際に Display #<id> 上へ着地したか精密検証（Display #0 への誤フォールバックを検出）
        val postDump = queryDisplayTopActivity(context, displayId)
        var outcome = HyperOsRearDiagnostics.evaluateLaunchOutcome(
            amStartOutput = amOut,
            postTopActivity = postDump,
            isKeyguardLocked = env.isKeyguardLocked,
            targetDisplayId = displayId
        )

        // 4. 別ディスプレイのタスクに残っている場合は MRSS 方式のタスク移動（move-to-display / move-stack）を試行
        if (outcome.status != RearLaunchStatus.SUCCESS && !env.isKeyguardLocked && postDump?.ourRearTaskId != null) {
            val taskId = postDump.ourRearTaskId
            execPrivileged(context, "am task move-to-display $taskId $displayId 2>/dev/null || am display move-stack $taskId $displayId 2>/dev/null")
            val retryDump = queryDisplayTopActivity(context, displayId)
            outcome = HyperOsRearDiagnostics.evaluateLaunchOutcome(
                amStartOutput = amOut,
                postTopActivity = retryDump,
                isKeyguardLocked = env.isKeyguardLocked,
                targetDisplayId = displayId
            )
        }

        _state.update {
            it.copy(
                lastBlockedByKeyguard = outcome.status == RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD,
                lastStatusNote = outcome.detail
            )
        }
        return outcome
    }

    /**
     * Shizuku 特権経由で対象ディスプレイ ID 上に RearDisplayActivity を強制起動・復帰する。
     */
    suspend fun launchRearActivityPrivileged(context: Context, displayId: Int): Boolean {
        return launchRearActivityWithOutcome(context, displayId).status == RearLaunchStatus.SUCCESS
    }

    /**
     * 背面ディスプレイの DPI スケーリングを Shizuku 経由で即時変更／リセットする（HyperOS 妙享背屏向け）。
     * @param dpi 0 以下で OS 標準へリセット、160..560 で指定 DPI を適用
     */
    suspend fun applyRearDisplayDpi(context: Context, displayId: Int, dpi: Int): Boolean {
        val cmd = if (dpi <= 0) {
            "wm density reset -d $displayId"
        } else {
            "wm density ${dpi.coerceIn(160, 560)} -d $displayId"
        }
        val out = execPrivileged(context, cmd) ?: return false
        val ok = !out.contains("Error", ignoreCase = true) && !out.startsWith("ERR:")
        if (ok) {
            _state.update {
                it.copy(
                    appliedDpiOverride = if (dpi <= 0) null else dpi.coerceIn(160, 560),
                    lastStatusNote = if (dpi <= 0) {
                        "Display #$displayId DPI reset to default"
                    } else {
                        "Display #$displayId DPI -> ${dpi.coerceIn(160, 560)}"
                    }
                )
            }
        }
        return ok
    }

    /**
     * 背面ディスプレイの回転角を Shizuku 経由で固定／自動解除する（デスク時計スタンド向け）。
     * @param rotation -1 で自動 (free)、0/1/2/3 で 0°/90°/180°/270° 固定
     */
    suspend fun applyRearDisplayRotation(context: Context, displayId: Int, rotation: Int): Boolean {
        val cmd = if (rotation !in 0..3) {
            "wm user-rotation -d $displayId free"
        } else {
            "wm user-rotation -d $displayId lock $rotation"
        }
        val out = execPrivileged(context, cmd) ?: return false
        val ok = !out.contains("Error", ignoreCase = true) && !out.startsWith("ERR:")
        if (ok) {
            val deg = rotation * 90
            _state.update {
                it.copy(
                    appliedRotationOverride = if (rotation in 0..3) rotation else null,
                    lastStatusNote = if (rotation in 0..3) {
                        "Display #$displayId rotation locked to ${deg}°"
                    } else {
                        "Display #$displayId rotation set to auto"
                    }
                )
            }
        }
        return ok
    }

    /**
     * Shizuku 永続化を停止し、Xiaomi HyperOS 標準の妙享背屏ホーム (SubScreenLauncher) へ安全に戻す。
     */
    suspend fun returnToHyperOsSubScreenHome(context: Context, displayId: Int): Boolean {
        stopKeepAlive(context)
        val env = HyperOsRearDiagnostics.inspectEnvironment(context)
        val out = if (env.hasSubScreenCenter) {
            execPrivileged(
                context,
                "am start --display $displayId -n ${HyperOsRearDiagnostics.SUBSCREEN_LAUNCHER_COMPONENT} 2>/dev/null || input -d $displayId keyevent 3"
            )
        } else {
            execPrivileged(context, "input -d $displayId keyevent 3")
        }
        val ok = out != null && !out.startsWith("ERR:")
        _state.update {
            it.copy(
                lastStatusNote = if (ok) "Returned Display #$displayId to HyperOS Rear Home" else out?.take(120)
            )
        }
        return ok
    }

    internal suspend fun queryDisplayTopActivity(
        context: Context,
        displayId: Int
    ): DisplayTopActivityInfo? {
        val dump = execPrivileged(
            context,
            "dumpsys activity activities | grep -E 'Display #|Task\\{|mResumedActivity|topResumedActivity|RearDisplayActivity' | head -n 90"
        ) ?: return null
        return HyperOsRearDiagnostics.parseDisplayTopActivity(dump, displayId)
    }

    /**
     * 背面ディスプレイの無操作タイマーをリセットする軽量キープアライブパルス。
     * HyperOS 3 のロック画面ホワイトリスト制限を考慮し、ロック中に Display #0 へ誤起動しないよう制御する。
     * @return true if OS AOD / subscreencenter takeover was detected and recovered
     */
    internal suspend fun sendKeepAliveAndWatchdog(
        context: Context,
        displayId: Int,
        autoRecoverFromAod: Boolean
    ): Boolean {
        val env = HyperOsRearDiagnostics.inspectEnvironment(context)

        // 1. 背面ディスプレイのユーザーアクティビティを更新し、HyperOS 背面タイムアウトをリセット
        execPrivileged(context, "input -d $displayId keyevent 224")

        var recovered = false
        var blockedByKeyguard = false
        if (autoRecoverFromAod) {
            // 2. Display #<displayId> ブロック単体で最前面 Activity を精密チェック
            val topInfo = queryDisplayTopActivity(context, displayId)
            val needsRecovery = topInfo == null || !topInfo.isOurRearActivityTop || topInfo.isSubScreenCenterTop

            if (needsRecovery) {
                if (env.isKeyguardLocked && env.isHyperOs3OrNewer) {
                    // HyperOS 3 はロック中に SECONDARY_DISPLAY_WHITE_PACKAGE 以外を Display #0 へ弾くため、
                    // ロック解除 (ACTION_USER_PRESENT) での即座復帰を待機する
                    blockedByKeyguard = true
                } else {
                    val outcome = launchRearActivityWithOutcome(context, displayId)
                    recovered = outcome.status == RearLaunchStatus.SUCCESS
                    blockedByKeyguard = outcome.status == RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD
                }
            }
        }

        _state.update { cur ->
            cur.copy(
                pulseCount = cur.pulseCount + 1,
                recoveryCount = if (recovered) cur.recoveryCount + 1 else cur.recoveryCount,
                lastBlockedByKeyguard = blockedByKeyguard
            )
        }
        return recovered
    }

    fun startKeepAlive(context: Context, displayId: Int): Boolean {
        val ctx = context.applicationContext
        refreshState(ctx)
        if (!_state.value.isShizukuRunning || !_state.value.isPermissionGranted) {
            return false
        }
        val intent = Intent(ctx, RearDisplayKeepAliveService::class.java).apply {
            action = RearDisplayKeepAliveService.ACTION_START
            putExtra(RearDisplayKeepAliveService.EXTRA_DISPLAY_ID, displayId)
        }
        return try {
            ContextCompat.startForegroundService(ctx, intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "startKeepAlive failed: ${e.message}")
            false
        }
    }

    fun stopKeepAlive(context: Context) {
        val ctx = context.applicationContext
        val intent = Intent(ctx, RearDisplayKeepAliveService::class.java).apply {
            action = RearDisplayKeepAliveService.ACTION_STOP
        }
        try {
            ctx.startService(intent)
        } catch (_: Exception) {
        }
        updateKeepAliveServiceState(running = false, displayId = -1, proximityPaused = false)
    }

    internal fun updateKeepAliveServiceState(
        running: Boolean,
        displayId: Int,
        proximityPaused: Boolean
    ) {
        _state.update {
            it.copy(
                isKeepAliveRunning = running,
                activeTargetDisplayId = if (running) displayId else -1,
                isProximityPaused = proximityPaused,
                pulseCount = if (running) it.pulseCount else 0,
                recoveryCount = if (running) it.recoveryCount else 0
            )
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
