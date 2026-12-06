package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class MorningBriefingTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun at(day: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance(utc).apply {
            set(2026, Calendar.JANUARY, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun delay_laterToday_isUntilChosenTime() {
        // 06:15 now, briefing at 07:00 -> 45 minutes.
        val delay = computeBriefingDelayMillis(at(10, 6, 15), 7 * 60, utc)
        assertEquals(45 * 60_000L, delay)
    }

    @Test
    fun delay_alreadyPassed_rollsToTomorrow() {
        // 08:00 now, briefing at 07:00 -> 23 hours.
        val delay = computeBriefingDelayMillis(at(10, 8, 0), 7 * 60, utc)
        assertEquals(23 * 3_600_000L, delay)
    }

    @Test
    fun delay_exactlyAtChosenTime_rollsToTomorrow() {
        // Exactly 07:00:00 -> next occurrence is tomorrow (a full day).
        val delay = computeBriefingDelayMillis(at(10, 7, 0), 7 * 60, utc)
        assertEquals(24 * 3_600_000L, delay)
    }

    @Test
    fun delay_midnightBriefing_fromLateEvening() {
        // 23:30 now, briefing at 00:00 -> 30 minutes.
        val delay = computeBriefingDelayMillis(at(10, 23, 30), 0, utc)
        assertEquals(30 * 60_000L, delay)
    }

    @Test
    fun bodyLines_withoutAlert_hasThreeLines() {
        val lines = MorningBriefingText.bodyLines(
            conditionName = "Clear Sky",
            currentTemp = 24,
            feelsLike = 26,
            high = 31,
            low = 19,
            rainChancePct = 10,
            unitSymbol = "°C",
            alertHeadline = null
        )
        assertEquals(3, lines.size)
        assertEquals("Clear Sky, 24°C (feels like 26°C)", lines[0])
        assertEquals("Today: H 31°C / L 19°C", lines[1])
        assertEquals("Rain chance: 10%", lines[2])
    }

    @Test
    fun bodyLines_withAlert_appendsWarningLine() {
        val lines = MorningBriefingText.bodyLines(
            conditionName = "Rain",
            currentTemp = 27,
            feelsLike = 30,
            high = 29,
            low = 24,
            rainChancePct = 80,
            unitSymbol = "°C",
            alertHeadline = "Heavy rainfall warning for Pakur"
        )
        assertEquals(4, lines.size)
        assertTrue(lines[3].contains("Heavy rainfall warning for Pakur"))
    }

    @Test
    fun bodyLines_blankAlert_isOmitted() {
        val lines = MorningBriefingText.bodyLines(
            conditionName = "Cloudy",
            currentTemp = 20,
            feelsLike = 20,
            high = 23,
            low = 15,
            rainChancePct = 0,
            unitSymbol = "°F",
            alertHeadline = "  "
        )
        assertEquals(3, lines.size)
        assertFalse(lines.any { it.contains("⚠") })
    }

    @Test
    fun title_includesCity() {
        assertEquals("🌤️ Morning Briefing — Pakur", MorningBriefingText.title("Pakur"))
    }
}
