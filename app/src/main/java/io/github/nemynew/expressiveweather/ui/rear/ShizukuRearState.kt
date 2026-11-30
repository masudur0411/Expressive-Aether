package io.github.nemynew.expressiveweather.ui.rear

enum class ShizukuRequestOutcome {
    ALREADY_GRANTED,
    DIALOG_REQUESTED,
    NOT_RUNNING,
    NOT_INSTALLED,
    PRE_V11,
    FAILED
}

/**
 * Shizuku 背面ディスプレイ永続化＆HyperOS 制御エンジンのライブステータス。
 */
data class ShizukuRearState(
    val isSupportedInBuild: Boolean = false,
    val isShizukuInstalled: Boolean = false,
    val isShizukuRunning: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val isUserServiceBound: Boolean = false,
    val privilegedUid: Int = -1,
    val isKeepAliveRunning: Boolean = false,
    val activeTargetDisplayId: Int = -1,
    val isProximityPaused: Boolean = false,
    val pulseCount: Int = 0,
    val recoveryCount: Int = 0,
    val lastBlockedByKeyguard: Boolean = false,
    val targetDisplayPowerState: String? = null,
    val discoveredDisplays: List<ShizukuDisplayRecord> = emptyList(),
    val appliedDpiOverride: Int? = null,
    val appliedRotationOverride: Int? = null,
    val lastStatusNote: String? = null
)
