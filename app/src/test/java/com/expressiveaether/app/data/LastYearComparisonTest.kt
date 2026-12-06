package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Expressive Aether — unit tests for the "Last year today" comparison
 * line (pure function over today's forecast high vs last year's high).
 */
class LastYearComparisonTest {

    @Test
    fun warmerInCelsius() {
        assertEquals(
            "Today is 5°C warmer than last year",
            lastYearComparisonLine(todayHighC = 30, lastYearHighC = 25, unit = TemperatureUnit.CELSIUS)
        )
    }

    @Test
    fun coolerInCelsius() {
        assertEquals(
            "Today is 3°C cooler than last year",
            lastYearComparisonLine(todayHighC = 22, lastYearHighC = 25, unit = TemperatureUnit.CELSIUS)
        )
    }

    @Test
    fun sameTemperature() {
        assertEquals(
            "About the same as last year",
            lastYearComparisonLine(todayHighC = 25, lastYearHighC = 25, unit = TemperatureUnit.CELSIUS)
        )
    }

    @Test
    fun warmerInFahrenheitUsesConvertedDelta() {
        // 30°C = 86°F, 25°C = 77°F -> delta 9°F (not 5 * 9/5 rounded twice)
        assertEquals(
            "Today is 9°F warmer than last year",
            lastYearComparisonLine(todayHighC = 30, lastYearHighC = 25, unit = TemperatureUnit.FAHRENHEIT)
        )
    }
}
