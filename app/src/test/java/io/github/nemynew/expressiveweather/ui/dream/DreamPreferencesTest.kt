package io.github.nemynew.expressiveweather.ui.dream

import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.DreamDisplayStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DreamPreferencesTest {

    @Test
    fun dreamDisplayStyle_roundTripsIdsAndProvidesAll10LanguageLabels() {
        DreamDisplayStyle.entries.forEach { style ->
            assertEquals(style, DreamDisplayStyle.fromId(style.id))
            AppLanguage.entries.forEach { lang ->
                assertTrue("Blank label for $style / $lang", style.label(lang).isNotBlank())
            }
        }
        assertEquals(DreamDisplayStyle.LIVE_WEATHER, DreamDisplayStyle.fromId("unknown_style"))
        assertEquals(DreamDisplayStyle.LIVE_WEATHER, DreamDisplayStyle.fromId(null))
    }

    @Test
    fun dreamPixelShift_staysWithinSafeOledBoundsAcrossAllSteps() {
        for (step in -2..16) {
            val shift = computeDreamPixelShift(step)
            assertTrue("X shift out of bounds: ${shift.xDp}", abs(shift.xDp) <= 6f)
            assertTrue("Y shift out of bounds: ${shift.yDp}", abs(shift.yDp) <= 4f)
        }
        assertEquals(computeDreamPixelShift(0), computeDreamPixelShift(8))
    }

    @Test
    fun dreamWideLayout_detectsTabletsAndLandscapePhonesCorrectly() {
        // Pixel Tablet landscape & portrait
        assertTrue(isDreamWideLayout(1280f, 800f))
        assertTrue(isDreamWideLayout(800f, 1280f))
        // Phone landscape charging stand
        assertTrue(isDreamWideLayout(840f, 390f))
        // Phone portrait charging stand
        assertFalse(isDreamWideLayout(412f, 915f))
        // Invalid dimensions
        assertFalse(isDreamWideLayout(0f, 0f))
    }
}
