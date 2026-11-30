package io.github.nemynew.expressiveweather.ui.rear

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

/**
 * Shizuku 経由の `dumpsys display` から検出された物理・論理ディスプレイ情報。
 * HyperOS が通常アプリの DisplayManager から隠蔽するプライベート背屏も検出できる。
 */
data class ShizukuDisplayRecord(
    val displayId: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val powerState: String,
    val isLikelyRearDisplay: Boolean
)

/**
 * 特定ディスプレイ ID 上の最前面 Activity 状態（他ディスプレイと混線しないよう個別ブロック解析）。
 */
data class DisplayTopActivityInfo(
    val displayId: Int,
    val resumedComponent: String?,
    val isOurRearActivityTop: Boolean,
    val isSubScreenCenterTop: Boolean,
    val ourRearTaskId: Int?
)

/**
 * Shizuku 特権起動の検証結果。
 */
enum class RearLaunchStatus {
    SUCCESS,
    BLOCKED_BY_HYPEROS_KEYGUARD,
    FAILED
}

data class RearLaunchOutcome(
    val status: RearLaunchStatus,
    val detail: String
)

/**
 * Xiaomi HyperOS 背面ディスプレイ（妙享背屏 / SubScreenCenter）の端末環境診断スナップショット。
 */
data class HyperOsEnvironmentInfo(
    val isXiaomiDevice: Boolean = false,
    val hyperOsVersion: String? = null,
    val miuiVersion: String? = null,
    val isHyperOs3OrNewer: Boolean = false,
    val hasSubScreenCenter: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val isKeyguardLocked: Boolean = false
) {
    val displayOsLabel: String
        get() = when {
            !hyperOsVersion.isNullOrBlank() -> "HyperOS $hyperOsVersion"
            !miuiVersion.isNullOrBlank() -> "MIUI $miuiVersion"
            isXiaomiDevice -> "Xiaomi Android ${Build.VERSION.RELEASE}"
            else -> "Android ${Build.VERSION.RELEASE}"
        }
}

/**
 * Xiaomi HyperOS 2 / HyperOS 3 の背面ディスプレイ仕様に特化した診断・パーサー・設定ディープリンク集。
 *
 * - `ro.mi.os.version.name` / `ro.miui.ui.version.name` 検出
 * - `com.xiaomi.subscreencenter` パッケージ検出
 * - HyperOS 3 (`ActivityStarterImpl.isAllowedToStartOnRearDisplay` / `SECONDARY_DISPLAY_WHITE_PACKAGE`)
 *   によるロック画面中の背面起動拒否検知
 * - `dumpsys display` / `dumpsys activity activities` のディスプレイ単位精密パーサー
 * - HyperOS 自動起動 (`AutoStartManagementActivity`) / 省電力制限解除 (`HiddenAppsConfigActivity`) への直通リンク
 */
object HyperOsRearDiagnostics {
    private const val TAG = "HyperOsRearDiag"

    const val PKG_SUBSCREEN_CENTER = "com.xiaomi.subscreencenter"
    const val SUBSCREEN_LAUNCHER_COMPONENT = "com.xiaomi.subscreencenter/.SubScreenLauncher"
    const val PKG_SECURITY_CENTER = "com.miui.securitycenter"
    const val ACTIVITY_AUTOSTART = "com.miui.permcenter.autostart.AutoStartManagementActivity"
    const val PKG_POWER_KEEPER = "com.miui.powerkeeper"
    const val ACTIVITY_HIDDEN_APPS = "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"

    fun inspectEnvironment(context: Context): HyperOsEnvironmentInfo {
        val ctx = context.applicationContext
        val isXiaomi = RearDisplayController.isXiaomiDevice()
        val hyperOsVer = readSystemProperty("ro.mi.os.version.name").takeIf { it.isNotBlank() }
        val miuiVer = readSystemProperty("ro.miui.ui.version.name").takeIf { it.isNotBlank() }
        val isHyperOs3 = isHyperOsVersionAtLeast(hyperOsVer, 3)
        val hasSubScreen = isPackageInstalled(ctx, PKG_SUBSCREEN_CENTER)
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
            try {
                pm.isIgnoringBatteryOptimizations(ctx.packageName)
            } catch (_: Throwable) {
                false
            }
        } else {
            true
        }
        val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val keyguardLocked = try {
            km?.isKeyguardLocked == true
        } catch (_: Throwable) {
            false
        }
        return HyperOsEnvironmentInfo(
            isXiaomiDevice = isXiaomi,
            hyperOsVersion = hyperOsVer,
            miuiVersion = miuiVer,
            isHyperOs3OrNewer = isHyperOs3,
            hasSubScreenCenter = hasSubScreen,
            isIgnoringBatteryOptimizations = ignoringBattery,
            isKeyguardLocked = keyguardLocked
        )
    }

    internal fun isHyperOsVersionAtLeast(versionName: String?, minMajor: Int): Boolean {
        if (versionName.isNullOrBlank()) return false
        val match = Regex("""(\d+)""").find(versionName) ?: return false
        val major = match.groupValues[1].toIntOrNull() ?: return false
        return major >= minMajor
    }

    /**
     * `dumpsys display` 出力から Display #0 以外の全ディスプレイ（HyperOS プライベート背屏含む）を抽出する。
     */
    internal fun parseDumpsysDisplays(output: String): List<ShizukuDisplayRecord> {
        if (output.isBlank()) return emptyList()
        val results = LinkedHashMap<Int, ShizukuDisplayRecord>()

        // DisplayInfo{"Built-in Screen", displayId 1, ..., real 912 x 596, ..., density 320, ..., state ON}
        val infoRegex = Regex(
            """DisplayInfo\{"([^"]*)",\s*displayId\s+(\d+).*?real\s+(\d+)\s*x\s*(\d+)(.*)\}"""
        )
        val densityRegex = Regex("""density\s+(\d+)""")
        val fpsRegex = Regex("""(\d+(?:\.\d+)?)\s*fps""")
        val stateRegex = Regex("""state\s+([A-Z_]+)""")

        output.lineSequence().forEach { line ->
            val m = infoRegex.find(line) ?: return@forEach
            val name = m.groupValues[1].trim()
            val displayId = m.groupValues[2].toIntOrNull() ?: return@forEach
            if (displayId <= 0) return@forEach
            val width = m.groupValues[3].toIntOrNull() ?: 0
            val height = m.groupValues[4].toIntOrNull() ?: 0
            val rest = m.groupValues[5]
            val density = densityRegex.find(rest)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val fps = fpsRegex.find(rest)?.groupValues?.get(1)?.toFloatOrNull() ?: 60f
            val state = stateRegex.find(rest)?.groupValues?.get(1) ?: "UNKNOWN"

            val lower = name.lowercase()
            val isLikelyRear = lower.contains("rear") ||
                lower.contains("sub") ||
                lower.contains("back") ||
                lower.contains("cover") ||
                lower.contains("secondary") ||
                lower.contains("built-in") ||
                lower.contains("builtin") ||
                (width in 240..1440 && height in 200..1200)

            results[displayId] = ShizukuDisplayRecord(
                displayId = displayId,
                name = name.ifBlank { "Display #$displayId" },
                widthPx = width,
                heightPx = height,
                densityDpi = density,
                refreshRateHz = fps,
                powerState = state,
                isLikelyRearDisplay = isLikelyRear
            )
        }

        // フォールバック: `cmd display get-displays` や短縮 dumpsys の `mDisplayId=1` 形式
        if (results.isEmpty()) {
            val fallbackIdRegex = Regex("""mDisplayId=(\d+)""")
            fallbackIdRegex.findAll(output).forEach { match ->
                val id = match.groupValues[1].toIntOrNull() ?: return@forEach
                if (id > 0 && id !in results) {
                    results[id] = ShizukuDisplayRecord(
                        displayId = id,
                        name = "Display #$id",
                        widthPx = 0,
                        heightPx = 0,
                        densityDpi = 0,
                        refreshRateHz = 60f,
                        powerState = "UNKNOWN",
                        isLikelyRearDisplay = id == 1
                    )
                }
            }
        }

        return results.values.sortedWith(
            compareByDescending<ShizukuDisplayRecord> { it.isLikelyRearDisplay }
                .thenBy { it.displayId }
        )
    }

    /**
     * `dumpsys activity activities` 出力から、指定された `Display #<targetDisplayId>` ブロックのみを切り出し、
     * 他ディスプレイ（Display #0 等）の誤検出を完全に防いだうえで最前面状態を解析する。
     */
    internal fun parseDisplayTopActivity(
        dumpsysActivitiesOutput: String,
        targetDisplayId: Int,
        ourActivitySimpleName: String = "RearDisplayActivity"
    ): DisplayTopActivityInfo {
        if (dumpsysActivitiesOutput.isBlank()) {
            return DisplayTopActivityInfo(
                displayId = targetDisplayId,
                resumedComponent = null,
                isOurRearActivityTop = false,
                isSubScreenCenterTop = false,
                ourRearTaskId = null
            )
        }

        val displayHeaderRegex = Regex("""^\s*Display\s+#(\d+)\b""")
        val resumedRegex = Regex("""(?:mResumedActivity|topResumedActivity)[^\{]*\{[^\s]+\s+u\d+\s+([^\s\}]+)""")
        val taskRegex = Regex("""\*?\s*Task\{[^\s]+\s+#(\d+)\b""")

        var currentDisplayId: Int? = null
        var targetResumed: String? = null
        var ourTaskId: Int? = null
        var lastSeenTaskId: Int? = null

        dumpsysActivitiesOutput.lineSequence().forEach { line ->
            val headerMatch = displayHeaderRegex.find(line)
            if (headerMatch != null) {
                currentDisplayId = headerMatch.groupValues[1].toIntOrNull()
                lastSeenTaskId = null
                return@forEach
            }

            taskRegex.find(line)?.let { tm ->
                lastSeenTaskId = tm.groupValues[1].toIntOrNull()
            }
            if (line.contains(ourActivitySimpleName) && ourTaskId == null && lastSeenTaskId != null) {
                ourTaskId = lastSeenTaskId
            }

            if (currentDisplayId == targetDisplayId) {
                val resumedMatch = resumedRegex.find(line)
                if (resumedMatch != null && targetResumed == null) {
                    targetResumed = resumedMatch.groupValues[1]
                }
            }
        }

        val resumedLower = targetResumed.orEmpty().lowercase()
        val isOurs = targetResumed?.contains(ourActivitySimpleName) == true
        val isSubScreen = resumedLower.contains("subscreencenter") ||
            resumedLower.contains("subscreen") ||
            resumedLower.contains(".aod") ||
            resumedLower.contains("aodservice")

        return DisplayTopActivityInfo(
            displayId = targetDisplayId,
            resumedComponent = targetResumed,
            isOurRearActivityTop = isOurs,
            isSubScreenCenterTop = isSubScreen,
            ourRearTaskId = ourTaskId
        )
    }

    /**
     * `am start` 出力と起動後検証結果から、HyperOS 3 ロック画面制限（SECONDARY_DISPLAY_WHITE_PACKAGE）
     * による拒否か、正常起動かを正確に判定する。
     */
    internal fun evaluateLaunchOutcome(
        amStartOutput: String?,
        postTopActivity: DisplayTopActivityInfo?,
        isKeyguardLocked: Boolean,
        targetDisplayId: Int
    ): RearLaunchOutcome {
        val raw = amStartOutput.orEmpty().trim()
        if (raw.startsWith("ERR:")) {
            return RearLaunchOutcome(RearLaunchStatus.FAILED, raw.take(140))
        }
        val lower = raw.lowercase()
        val explicitDeny = lower.contains("deny") ||
            lower.contains("not allowed") ||
            lower.contains("securityexception") ||
            lower.contains("secondary_display_white_package")

        if (postTopActivity != null) {
            if (postTopActivity.isOurRearActivityTop) {
                return RearLaunchOutcome(
                    RearLaunchStatus.SUCCESS,
                    "Display #$targetDisplayId verified active"
                )
            }
            if (isKeyguardLocked || explicitDeny) {
                return RearLaunchOutcome(
                    RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD,
                    "HyperOS lockscreen policy blocked Display #$targetDisplayId while locked"
                )
            }
        }

        if (explicitDeny) {
            return RearLaunchOutcome(
                RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD,
                raw.take(140)
            )
        }
        if (lower.contains("error:") || lower.contains("exception")) {
            return RearLaunchOutcome(RearLaunchStatus.FAILED, raw.take(140))
        }
        return RearLaunchOutcome(
            RearLaunchStatus.SUCCESS,
            "Display #$targetDisplayId launched via Shizuku"
        )
    }

    /**
     * HyperOS / MIUI の「自動起動（Autostart）」管理画面を 1 タップで開く。
     * ROM 差異でブロックされた場合は標準のアプリ詳細画面へ安全にフォールバック。
     */
    fun openHyperOsAutostartSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent().setComponent(ComponentName(PKG_SECURITY_CENTER, ACTIVITY_AUTOSTART)),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
        )
        for (intent in candidates) {
            if (tryStartActivity(context, intent)) return true
        }
        return openAppDetailsSettings(context)
    }

    /**
     * HyperOS / MIUI の「バッテリーセーバー制限なし」設定画面を 1 タップで開く。
     * PowerKeeper → 標準 Android バッテリー最適化除外 → アプリ詳細の順にフォールバック。
     */
    fun openHyperOsBatterySettings(context: Context): Boolean {
        val powerKeeperIntent = Intent().apply {
            component = ComponentName(PKG_POWER_KEEPER, ACTIVITY_HIDDEN_APPS)
            putExtra("package_name", context.packageName)
            putExtra("package_label", "Expressive Weather")
        }
        if (tryStartActivity(context, powerKeeperIntent)) return true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val ignoreIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            if (tryStartActivity(context, ignoreIntent)) return true
        }
        return openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        return tryStartActivity(context, intent)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolved != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Throwable) {
            Log.w(TAG, "tryStartActivity failed for ${intent.component ?: intent.action}: ${e.message}")
            false
        }
    }

    private fun readSystemProperty(key: String): String {
        return try {
            val cls = Class.forName("android.os.SystemProperties")
            val getter = cls.getMethod("get", String::class.java, String::class.java)
            (getter.invoke(null, key, "") as? String).orEmpty().trim()
        } catch (_: Throwable) {
            ""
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
        } catch (_: Throwable) {
            false
        }
    }
}
