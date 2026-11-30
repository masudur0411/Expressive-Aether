package io.github.nemynew.expressiveweather.wearsync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WearWeatherSnapshotTest {

    @Test
    fun jsonRoundTrip_preservesAllFieldsAndPrecipBars() {
        val sample = WearWeatherSnapshot.sample("ja").copy(
            alertHeadline = "大雨注意報",
            alertLevel = 2,
            useFahrenheit = true,
            windUnitId = "mph"
        )
        val raw = sample.toJson()
        val decoded = WearWeatherSnapshot.fromJson(raw)
        assertNotNull(decoded)
        assertEquals(sample.cityName, decoded!!.cityName)
        assertEquals(sample.currentTempC, decoded.currentTempC)
        assertEquals(sample.usAqi, decoded.usAqi)
        assertEquals(sample.precipBars.size, decoded.precipBars.size)
        assertEquals(sample.hourly.size, decoded.hourly.size)
        assertEquals(sample.daily.size, decoded.daily.size)
        assertEquals("大雨注意報", decoded.alertHeadline)
        assertTrue(decoded.hasActiveRainInNextHour())
    }

    @Test
    fun tempAndWindFormatting_respectsUnits() {
        val cSnap = WearWeatherSnapshot.sample("ja").copy(currentTempC = 20, useFahrenheit = false, windSpeedKmH = 18.0, windUnitId = "ms")
        assertEquals("20°", cSnap.formatTemp(cSnap.currentTempC))
        assertEquals("20°C", cSnap.formatTemp(cSnap.currentTempC, withUnit = true))
        assertEquals("5.0m/s", cSnap.formatWindSpeed())

        val fSnap = cSnap.copy(useFahrenheit = true, windUnitId = "mph")
        assertEquals("68°", fSnap.formatTemp(fSnap.currentTempC))
        assertEquals("68°F", fSnap.formatTemp(fSnap.currentTempC, withUnit = true))
        assertEquals("11mph", fSnap.formatWindSpeed())
    }

    @Test
    fun paletteAndLocalization_coverAllConditionsAndLanguages() {
        for (cond in WearConditionCode.entries) {
            val dayTokens = WearExpressivePalette.forWeather(cond, isDay = true)
            val nightTokens = WearExpressivePalette.forWeather(cond, isDay = false)
            assertTrue(dayTokens.primary != 0)
            assertTrue(nightTokens.primary != 0)
            assertEquals(4, dayTokens.skyColors.size)
            assertEquals(4, nightTokens.skyColors.size)
            assertTrue(dayTokens.skyColors[0] != nightTokens.skyColors[0])
            assertTrue(WearLocalization.conditionLabel(cond, "ja").isNotBlank())
            assertTrue(WearLocalization.conditionLabel(cond, "en").isNotBlank())
            assertTrue(WearLocalization.conditionLabel(cond, "ko").isNotBlank())
        }
        val sunnyDay = WearExpressivePalette.forWeather(WearConditionCode.CLEAR, isDay = true)
        val cloudyDay = WearExpressivePalette.forWeather(WearConditionCode.CLOUDY, isDay = true)
        val stormDay = WearExpressivePalette.forWeather(WearConditionCode.THUNDERSTORM, isDay = true)
        assertTrue(sunnyDay.skyColors[0] != cloudyDay.skyColors[0])
        assertTrue(cloudyDay.skyColors[0] != stormDay.skyColors[0])
        assertEquals("良好", WearLocalization.aqiCategory(35, "ja"))
        assertEquals("Good", WearLocalization.aqiCategory(35, "en"))
        assertEquals("あと15分で雨", WearLocalization.rainInMinutes(15, "ja"))
    }

    @Test
    fun bentoFieldsAndMoonPhaseCalculator_workAccurately() {
        val sample = WearWeatherSnapshot.sample("ja").copy(
            visibilityKm = 18.5,
            dewPointC = 7,
            sunrise = "05:42",
            sunset = "17:19",
            dayProgress = 0.45f,
            precipitationSumMm = 6.2
        )
        val decoded = WearWeatherSnapshot.fromJson(sample.toJson())
        assertNotNull(decoded)
        assertEquals(18.5, decoded!!.visibilityKm, 0.01)
        assertEquals(7, decoded.dewPointC)
        assertEquals("05:42", decoded.sunrise)
        assertEquals("17:19", decoded.sunset)
        assertEquals(0.45f, decoded.dayProgress, 0.001f)
        assertEquals(6.2, decoded.precipitationSumMm, 0.01)

        // 基準新月 2000-01-06 18:14 UTC => phaseFraction ≈ 0.0, 新月
        val newMoon = WearMoonPhaseCalculator.calculate(947_182_440_000L, "ja")
        assertEquals("新月", newMoon.phaseName)
        assertEquals(0, newMoon.illuminationPercent)

        // 半周期後 (~14.765日) => 満月, illumination ≈ 100%
        val fullMoonMs = 947_182_440_000L + (14.765 * 86_400_000L).toLong()
        val fullMoon = WearMoonPhaseCalculator.calculate(fullMoonMs, "ja")
        assertEquals("満月", fullMoon.phaseName)
        assertTrue(fullMoon.illuminationPercent >= 98)
        assertTrue(WearMoonPhaseCalculator.formatAge(fullMoon.ageDays, "ja").startsWith("月齢"))
        assertTrue(WearMoonPhaseCalculator.formatAge(fullMoon.ageDays, "en").startsWith("Age "))
    }

    @Test
    fun allTenLanguages_haveCompleteNonEnglishFallbackLocalization() {
        assertEquals("zh-Hant", WearLocalization.normalizeLanguageCode("zh-Hant-TW"))
        assertEquals("zh-Hant", WearLocalization.normalizeLanguageCode("zh_TW"))
        assertEquals("zh-Hant", WearLocalization.normalizeLanguageCode("zh-HK"))
        assertEquals("zh-Hans", WearLocalization.normalizeLanguageCode("zh-Hans-CN"))
        assertEquals("zh-Hans", WearLocalization.normalizeLanguageCode("zh-CN"))

        val allTen = listOf("ja", "ko", "zh-CN", "zh-TW", "en", "es", "fr", "pt", "ru", "vi")
        for (lang in allTen) {
            assertTrue(WearLocalization.todayLabel(lang).isNotBlank())
            assertTrue(WearLocalization.currentLocationLabel(lang).isNotBlank())
            assertTrue(WearLocalization.sunLabel(lang).isNotBlank())
            assertTrue(WearLocalization.moonLabel(lang).isNotBlank())
            assertTrue(WearLocalization.dewPointShort(lang).isNotBlank())
            assertTrue(WearLocalization.bentoTilesTitle(lang).isNotBlank())
            assertTrue(WearLocalization.windHumidityTitle(lang).isNotBlank())
            assertTrue(WearLocalization.sunMoonTitle(lang).isNotBlank())
            assertTrue(WearLocalization.pressureVisTitle(lang).isNotBlank())
            assertTrue(WearLocalization.syncedFromPhoneLabel(lang).isNotBlank())
            assertTrue(WearLocalization.standaloneLabel(lang).isNotBlank())
            for (aqi in listOf(25, 75, 125, 175, 250, 350)) {
                assertTrue(WearLocalization.aqiCategory(aqi, lang).isNotBlank())
            }
            for (uv in listOf(1, 4, 7, 9, 12)) {
                assertTrue(WearLocalization.uvCategory(uv, lang).isNotBlank())
            }
            for (vis in listOf(15.0, 7.0, 3.0, 0.8)) {
                assertTrue(WearLocalization.visibilityQuality(vis, lang).isNotBlank())
            }
            for (deg in listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)) {
                assertTrue(WearLocalization.cardinalDirection(deg, lang).isNotBlank())
            }
            val moon = WearMoonPhaseCalculator.calculate(947_182_440_000L + 14_765_000L * 86_400L / 1000L, lang)
            assertTrue(moon.phaseName.isNotBlank())
            assertTrue(WearMoonPhaseCalculator.formatAge(moon.ageDays, lang).isNotBlank())
            if (lang != "en") {
                assertTrue("Expected localized moon label for $lang", WearLocalization.moonLabel(lang) != "Moon")
                assertTrue("Expected localized standalone label for $lang", WearLocalization.standaloneLabel(lang) != "Watch Standalone")
            }
        }
    }
}
