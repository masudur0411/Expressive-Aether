package io.github.nemynew.expressiveweather.ui.rear

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Google Play 版用の完全ノーオペスタブ。
 * Play ストア審査ポリシー準拠のため、Shizuku ライブラリ・特権シェル実行・
 * ShizukuProvider・関連権限は Play フレーバーから完全に除外している。
 */
object ShizukuRearBridge {
    const val isSupportedInBuild: Boolean = false

    private val _state = MutableStateFlow(ShizukuRearState(isSupportedInBuild = false))
    val state: StateFlow<ShizukuRearState> = _state.asStateFlow()

    fun attachListeners(context: Context) = Unit

    fun detachListeners() = Unit

    fun refreshState(context: Context) = Unit

    fun requestPermissionWithOutcome(context: Context): ShizukuRequestOutcome =
        ShizukuRequestOutcome.NOT_INSTALLED

    fun requestPermission(): Boolean = false

    fun openShizukuManager(context: Context): Boolean = false

    fun openShizukuStore(context: Context): Boolean = false

    suspend fun discoverDisplaysPrivileged(context: Context): List<ShizukuDisplayRecord> =
        emptyList()

    suspend fun launchRearActivityWithOutcome(context: Context, displayId: Int): RearLaunchOutcome =
        RearLaunchOutcome(
            status = RearLaunchStatus.FAILED,
            detail = "Not available in Google Play build"
        )

    suspend fun launchRearActivityPrivileged(context: Context, displayId: Int): Boolean = false

    suspend fun applyRearDisplayDpi(context: Context, displayId: Int, dpi: Int): Boolean = false

    suspend fun applyRearDisplayRotation(context: Context, displayId: Int, rotation: Int): Boolean = false

    suspend fun returnToHyperOsSubScreenHome(context: Context, displayId: Int): Boolean = false

    fun startKeepAlive(context: Context, displayId: Int): Boolean = false

    fun stopKeepAlive(context: Context) = Unit
}
