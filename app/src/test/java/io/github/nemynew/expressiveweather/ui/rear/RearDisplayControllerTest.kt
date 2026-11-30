package io.github.nemynew.expressiveweather.ui.rear

import android.view.Display
import io.github.nemynew.expressiveweather.BuildConfig
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.RearCameraAvoidance
import io.github.nemynew.expressiveweather.data.RearDisplayStartPage
import io.github.nemynew.expressiveweather.data.RearDisplayStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RearDisplayControllerTest {

    @Test
    fun isCompactRearWindow_detectsXiaomi18ProMaxAnd17ProAndFlipScreens() {
        // Xiaomi 18 Pro Max rear AMOLED (912×596px ≈ 365×238dp)
        assertTrue(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 365, 238))
        // Xiaomi 17 Pro rear AMOLED (904×572px ≈ 360×229dp)
        assertTrue(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 360, 229))
        // Xiaomi MIX Flip / Galaxy Z Flip square cover screen (~350×340dp)
        assertTrue(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 350, 340))
        // Non-default displayId always triggers compact rear UI
        assertTrue(RearDisplayController.isCompactRearWindow(1, 412, 915))
    }

    @Test
    fun isCompactRearWindow_returnsFalseForNormalPhoneAndTabletMainDisplays() {
        // Standard flagship phone (Galaxy S25 Ultra / Pixel 9 Pro)
        assertFalse(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 412, 915))
        // Landscape phone
        assertFalse(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 915, 412))
        // Foldable inner screen / tablet
        assertFalse(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 800, 840))
        // Invalid dimensions
        assertFalse(RearDisplayController.isCompactRearWindow(Display.DEFAULT_DISPLAY, 0, 0))
    }

    @Test
    fun rearDisplayEnums_roundTripIdsAndProvideAll10LanguageLabels() {
        RearDisplayStyle.entries.forEach { style ->
            assertEquals(style, RearDisplayStyle.fromId(style.id))
            AppLanguage.entries.forEach { lang ->
                assertTrue("Blank style label for $style / $lang", style.label(lang).isNotBlank())
            }
        }
        assertEquals(RearDisplayStyle.AMBIENT_WEATHER, RearDisplayStyle.fromId("unknown"))

        RearCameraAvoidance.entries.forEach { mode ->
            assertEquals(mode, RearCameraAvoidance.fromId(mode.id))
            AppLanguage.entries.forEach { lang ->
                assertTrue("Blank camera avoidance label for $mode / $lang", mode.label(lang).isNotBlank())
            }
        }
        assertEquals(RearCameraAvoidance.AUTO, RearCameraAvoidance.fromId("unknown"))

        RearDisplayStartPage.entries.forEach { page ->
            assertEquals(page, RearDisplayStartPage.fromId(page.id))
            assertTrue(page.pageIndex in 0..3)
            AppLanguage.entries.forEach { lang ->
                assertTrue("Blank start page label for $page / $lang", page.label(lang).isNotBlank())
            }
        }
        assertEquals(RearDisplayStartPage.HERO, RearDisplayStartPage.fromId("unknown"))
    }

    @Test
    fun shizukuRearBridge_isDisabledInPlayFlavorAndEnabledInGithubFlavor() {
        val expectedEnabled = !BuildConfig.IS_PLAY_DISTRIBUTION
        assertEquals(expectedEnabled, BuildConfig.ENABLE_SHIZUKU_REAR_PERSISTENCE)
        assertEquals(expectedEnabled, ShizukuRearBridge.isSupportedInBuild)
        assertEquals(expectedEnabled, ShizukuRearBridge.state.value.isSupportedInBuild)
    }

    @Test
    fun hyperOsDiagnostics_detectsHyperOs3VersionThreshold() {
        assertTrue(HyperOsRearDiagnostics.isHyperOsVersionAtLeast("OS3.0.318.0.WPCCNXM", 3))
        assertTrue(HyperOsRearDiagnostics.isHyperOsVersionAtLeast("3.0.12", 3))
        assertFalse(HyperOsRearDiagnostics.isHyperOsVersionAtLeast("OS2.0.104.0.VNCCNXM", 3))
        assertFalse(HyperOsRearDiagnostics.isHyperOsVersionAtLeast("V816.0.5.0", 3000))
        assertFalse(HyperOsRearDiagnostics.isHyperOsVersionAtLeast(null, 3))
    }

    @Test
    fun hyperOsDiagnostics_parsesDumpsysDisplaysIncludingPrivateRearSubScreen() {
        val sample = """
            mBaseDisplayInfo=DisplayInfo{"Built-in Screen", displayId 0, real 1440 x 3200, 120.0 fps, density 560, state ON}
            mBaseDisplayInfo=DisplayInfo{"SubScreen Built-in", displayId 1, real 912 x 596, 60.0 fps, density 320, state DOZE}
        """.trimIndent()
        val parsed = HyperOsRearDiagnostics.parseDumpsysDisplays(sample)
        assertEquals(1, parsed.size)
        val rear = parsed.first()
        assertEquals(1, rear.displayId)
        assertEquals(912, rear.widthPx)
        assertEquals(596, rear.heightPx)
        assertEquals(320, rear.densityDpi)
        assertEquals("DOZE", rear.powerState)
        assertTrue(rear.isLikelyRearDisplay)
    }

    @Test
    fun hyperOsDiagnostics_isolatesTargetDisplayTopActivityFromDisplay0() {
        val dump = """
            Display #0 (activities from top to bottom):
              * Task{abc123 #42 type=standard}
                mResumedActivity: ActivityRecord{111 u0 io.github.nemynew.expressiveweather/.ui.rear.RearDisplayActivity t42}
            Display #1 (activities from top to bottom):
              * Task{def456 #88 type=standard}
                mResumedActivity: ActivityRecord{222 u0 com.xiaomi.subscreencenter/.SubScreenLauncher t88}
        """.trimIndent()
        val disp1 = HyperOsRearDiagnostics.parseDisplayTopActivity(dump, targetDisplayId = 1)
        assertFalse(disp1.isOurRearActivityTop)
        assertTrue(disp1.isSubScreenCenterTop)
        assertEquals(42, disp1.ourRearTaskId)

        val outcome = HyperOsRearDiagnostics.evaluateLaunchOutcome(
            amStartOutput = "Starting: Intent { cmp=io.github.nemynew.expressiveweather/.ui.rear.RearDisplayActivity }",
            postTopActivity = disp1,
            isKeyguardLocked = true,
            targetDisplayId = 1
        )
        assertEquals(RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD, outcome.status)
    }

    @Test
    fun mergeSecondaryDisplays_deduplicatesAndAddsHiddenShizukuDisplays() {
        val framework = listOf(
            SecondaryDisplayInfo(
                displayId = 2,
                name = "HDMI",
                widthPx = 1920,
                heightPx = 1080,
                refreshRateHz = 60f,
                isPresentationCategory = true,
                isLikelyRearDisplay = false
            )
        )
        val shizuku = listOf(
            ShizukuDisplayRecord(
                displayId = 1,
                name = "SubScreen",
                widthPx = 912,
                heightPx = 596,
                densityDpi = 320,
                refreshRateHz = 60f,
                powerState = "ON",
                isLikelyRearDisplay = true
            ),
            ShizukuDisplayRecord(
                displayId = 2,
                name = "HDMI",
                widthPx = 1920,
                heightPx = 1080,
                densityDpi = 320,
                refreshRateHz = 60f,
                powerState = "ON",
                isLikelyRearDisplay = false
            )
        )
        val merged = RearDisplayController.mergeSecondaryDisplays(framework, shizuku)
        assertEquals(2, merged.size)
        assertEquals(1, merged.first().displayId)
        assertTrue(merged.first().isLikelyRearDisplay)
    }
}
