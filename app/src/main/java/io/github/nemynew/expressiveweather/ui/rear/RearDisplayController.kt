package io.github.nemynew.expressiveweather.ui.rear

import android.app.ActivityOptions
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.window.area.WindowAreaCapability
import androidx.window.area.WindowAreaController
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaPresentationSessionCallback
import androidx.window.area.WindowAreaSession
import androidx.window.area.WindowAreaSessionCallback
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * 検出されたセカンダリ／背面ディスプレイ情報
 */
data class SecondaryDisplayInfo(
    val displayId: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float,
    val isPresentationCategory: Boolean,
    val isLikelyRearDisplay: Boolean
) {
    val resolutionLabel: String get() = "${widthPx}×${heightPx}"
}

/**
 * Jetpack WindowManager の公式リアディスプレイ機能ステータス
 */
data class WindowAreaRearCapability(
    val canTransferToRear: Boolean = false,
    val canPresentOnRear: Boolean = false,
    val statusText: String = "unavailable"
)

/**
 * Xiaomi 18 Pro Max / 17 Pro (妙享背屏)・MIX Flip・Galaxy Z Flip・Pixel Fold など
 * 各種背面ディスプレイ／カバー画面をマルチエンジンで制御するコントローラー。
 *
 * 1. Android 標準 DisplayManager + ActivityOptions.setLaunchDisplayId (Xiaomi 17/18 Pro, 外部/サブ画面)
 * 2. Jetpack WindowManager WindowAreaController (Android 14+ 公式リアディスプレイ転送・デュアルプレゼン)
 * 3. Android Presentation API + ComposeView (メイン画面を維持したままサブ画面へ直接投影)
 */
object RearDisplayController {
    private const val TAG = "RearDisplayController"

    /**
     * Xiaomi / Redmi / POCO 端末（HyperOS / MIUI 妙享背屏ターゲット）かどうか
     */
    fun isXiaomiDevice(): Boolean {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        val b = Build.BRAND.orEmpty().lowercase()
        return m.contains("xiaomi") || b.contains("xiaomi") || b.contains("redmi") || b.contains("poco")
    }

    /**
     * 画面サイズ・ディスプレイIDから「背面ディスプレイ／カバー画面用の超コンパクト表示に切り替えるべきか」判定する。
     * - displayId != DEFAULT_DISPLAY（サブ画面上での起動）
     * - または Xiaomi 17 Pro (904×572 ≈ 360×229dp) / 18 Pro Max (912×596 ≈ 365×238dp) /
     *   MIX Flip / Galaxy Z Flip カバー画面のような小型窓サイズ
     */
    fun isCompactRearWindow(
        displayId: Int,
        widthDp: Int,
        heightDp: Int
    ): Boolean {
        if (displayId != Display.DEFAULT_DISPLAY) return true
        if (widthDp <= 0 || heightDp <= 0) return false
        val isHorizontalMini = widthDp in 180..480 && heightDp in 120..320
        val isSquareMini = widthDp in 180..360 && heightDp in 180..390
        return isHorizontalMini || isSquareMini
    }

    /**
     * DisplayManager 経由で接続・内蔵されているセカンダリ／背面ディスプレイ一覧を検出する。
     */
    fun findSecondaryDisplays(context: Context): List<SecondaryDisplayInfo> {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return emptyList()
        val presentationIds = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .map { it.displayId }
            .toSet()

        return dm.displays
            .filter { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }
            .map { display ->
                val mode = display.mode
                val widthPx = mode?.physicalWidth ?: run {
                    @Suppress("DEPRECATION")
                    val m = DisplayMetrics()
                    @Suppress("DEPRECATION")
                    display.getRealMetrics(m)
                    m.widthPixels
                }
                val heightPx = mode?.physicalHeight ?: run {
                    @Suppress("DEPRECATION")
                    val m = DisplayMetrics()
                    @Suppress("DEPRECATION")
                    display.getRealMetrics(m)
                    m.heightPixels
                }
                val name = display.name.orEmpty()
                val lower = name.lowercase()
                val isLikelyRear = lower.contains("rear") ||
                    lower.contains("sub") ||
                    lower.contains("back") ||
                    lower.contains("cover") ||
                    lower.contains("secondary") ||
                    lower.contains("builtin") ||
                    (widthPx in 300..1400 && heightPx in 200..1200)

                SecondaryDisplayInfo(
                    displayId = display.displayId,
                    name = name.ifBlank { "Display #${display.displayId}" },
                    widthPx = widthPx,
                    heightPx = heightPx,
                    refreshRateHz = mode?.refreshRate ?: display.refreshRate,
                    isPresentationCategory = display.displayId in presentationIds,
                    isLikelyRearDisplay = isLikelyRear
                )
            }
            .sortedWith(
                compareByDescending<SecondaryDisplayInfo> { it.isLikelyRearDisplay }
                    .thenByDescending { it.isPresentationCategory }
                    .thenBy { it.displayId }
            )
    }

    /**
     * 最優先の背面／セカンダリディスプレイを取得する。
     */
    fun findPrimaryRearDisplay(context: Context): SecondaryDisplayInfo? =
        findSecondaryDisplays(context).firstOrNull()

    /**
     * 標準 DisplayManager の検出結果と Shizuku (`dumpsys display`) で検出した
     * HyperOS 非公開背屏リストを ID 重複排除して統合する。
     */
    fun mergeSecondaryDisplays(
        frameworkDisplays: List<SecondaryDisplayInfo>,
        shizukuDisplays: List<ShizukuDisplayRecord>
    ): List<SecondaryDisplayInfo> {
        val merged = LinkedHashMap<Int, SecondaryDisplayInfo>()
        frameworkDisplays.forEach { merged[it.displayId] = it }
        shizukuDisplays.forEach { rec ->
            if (rec.displayId > 0 && rec.displayId !in merged) {
                merged[rec.displayId] = SecondaryDisplayInfo(
                    displayId = rec.displayId,
                    name = "${rec.name} (Shizuku • ${rec.powerState})",
                    widthPx = rec.widthPx,
                    heightPx = rec.heightPx,
                    refreshRateHz = rec.refreshRateHz,
                    isPresentationCategory = false,
                    isLikelyRearDisplay = rec.isLikelyRearDisplay
                )
            }
        }
        return merged.values.sortedWith(
            compareByDescending<SecondaryDisplayInfo> { it.isLikelyRearDisplay }
                .thenByDescending { it.isPresentationCategory }
                .thenBy { it.displayId }
        )
    }

    /**
     * 指定ディスプレイ ID 上に RearDisplayActivity を直接起動する（API 26+）。
     * HyperOS の `miui.rear.policy=1` + `ActivityOptions.setLaunchDisplayId` に対応。
     */
    fun launchRearActivityOnDisplay(context: Context, displayId: Int): Boolean {
        val intent = Intent(context, RearDisplayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(RearDisplayActivity.EXTRA_TARGET_DISPLAY_ID, displayId)
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val options = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
                context.startActivity(intent, options.toBundle())
            } else {
                context.startActivity(intent)
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "launchRearActivityOnDisplay($displayId) failed: ${e.message}")
            false
        }
    }

    /**
     * メイン画面を操作したままセカンダリ／背面ディスプレイへ Compose UI を直接投影する Presentation。
     */
    fun showPresentationOnDisplay(
        activity: ComponentActivity,
        displayId: Int,
        content: @Composable () -> Unit
    ): Presentation? {
        val dm = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null
        val display = dm.getDisplay(displayId) ?: return null
        return try {
            val presentation = object : Presentation(activity, display) {
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    window?.apply {
                        addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            attributes = attributes.apply {
                                layoutInDisplayCutoutMode =
                                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                            }
                        }
                    }
                    val composeView = ComposeView(context).apply {
                        setViewTreeLifecycleOwner(activity)
                        setViewTreeViewModelStoreOwner(activity)
                        setViewTreeSavedStateRegistryOwner(activity)
                        setContent { content() }
                    }
                    setContentView(composeView)
                }
            }
            presentation.show()
            presentation
        } catch (e: Exception) {
            Log.w(TAG, "showPresentationOnDisplay($displayId) failed: ${e.message}")
            null
        }
    }

    /**
     * Jetpack WindowManager WindowAreaController による公式リアディスプレイ機能を監視する。
     */
    @OptIn(ExperimentalWindowApi::class)
    fun observeWindowAreaInfo(): Flow<WindowAreaInfo?> {
        return try {
            WindowAreaController.getOrCreate()
                .windowAreaInfos
                .map { list ->
                    list.firstOrNull { info ->
                        info.type == WindowAreaInfo.Type.TYPE_REAR_FACING
                    } ?: list.firstOrNull()
                }
                .catch { emit(null) }
        } catch (e: Throwable) {
            Log.w(TAG, "WindowAreaController unavailable: ${e.message}")
            flowOf(null)
        }
    }

    @OptIn(ExperimentalWindowApi::class)
    fun inspectWindowAreaCapability(info: WindowAreaInfo?): WindowAreaRearCapability {
        if (info == null) return WindowAreaRearCapability()
        val transferStatus = info.getCapability(
            WindowAreaCapability.Operation.OPERATION_TRANSFER_ACTIVITY_TO_AREA
        ).status
        val presentStatus = info.getCapability(
            WindowAreaCapability.Operation.OPERATION_PRESENT_ON_AREA
        ).status
        val canTransfer = transferStatus == WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE ||
            transferStatus == WindowAreaCapability.Status.WINDOW_AREA_STATUS_ACTIVE
        val canPresent = presentStatus == WindowAreaCapability.Status.WINDOW_AREA_STATUS_AVAILABLE ||
            presentStatus == WindowAreaCapability.Status.WINDOW_AREA_STATUS_ACTIVE
        return WindowAreaRearCapability(
            canTransferToRear = canTransfer,
            canPresentOnRear = canPresent,
            statusText = "$transferStatus / $presentStatus"
        )
    }

    /**
     * Jetpack WindowManager 公式 Rear Display Mode（Activity 転送）を開始する。
     */
    @OptIn(ExperimentalWindowApi::class)
    fun startWindowAreaTransfer(
        activity: ComponentActivity,
        info: WindowAreaInfo,
        onStarted: (WindowAreaSession) -> Unit,
        onEnded: (Throwable?) -> Unit
    ): Boolean {
        return try {
            WindowAreaController.getOrCreate().transferActivityToWindowArea(
                token = info.token,
                activity = activity,
                executor = ContextCompat.getMainExecutor(activity),
                windowAreaSessionCallback = object : WindowAreaSessionCallback {
                    override fun onSessionStarted(session: WindowAreaSession) {
                        onStarted(session)
                    }

                    override fun onSessionEnded(t: Throwable?) {
                        onEnded(t)
                    }
                }
            )
            true
        } catch (e: Throwable) {
            Log.w(TAG, "startWindowAreaTransfer failed: ${e.message}")
            onEnded(e)
            false
        }
    }

    /**
     * Jetpack WindowManager 公式デュアルスクリーンプレゼンテーションを背面ディスプレイ上で開始する。
     */
    @OptIn(ExperimentalWindowApi::class)
    fun startWindowAreaPresentation(
        activity: ComponentActivity,
        info: WindowAreaInfo,
        content: @Composable () -> Unit,
        onStarted: (WindowAreaSessionPresenter) -> Unit,
        onEnded: (Throwable?) -> Unit
    ): Boolean {
        return try {
            WindowAreaController.getOrCreate().presentContentOnWindowArea(
                token = info.token,
                activity = activity,
                executor = ContextCompat.getMainExecutor(activity),
                windowAreaPresentationSessionCallback = object : WindowAreaPresentationSessionCallback {
                    override fun onSessionStarted(session: WindowAreaSessionPresenter) {
                        val composeView = ComposeView(session.context).apply {
                            setViewTreeLifecycleOwner(activity)
                            setViewTreeViewModelStoreOwner(activity)
                            setViewTreeSavedStateRegistryOwner(activity)
                            setContent { content() }
                        }
                        session.setContentView(composeView)
                        onStarted(session)
                    }

                    override fun onSessionEnded(t: Throwable?) {
                        onEnded(t)
                    }

                    override fun onContainerVisibilityChanged(isVisible: Boolean) {
                        // Lifecycle managed by activity
                    }
                }
            )
            true
        } catch (e: Throwable) {
            Log.w(TAG, "startWindowAreaPresentation failed: ${e.message}")
            onEnded(e)
            false
        }
    }
}
