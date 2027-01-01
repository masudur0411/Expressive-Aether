package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesTest {

    private fun sampleWeather(
        tempC: Int = 28,
        humidity: Int = 55,
        windMs: Double = 3.0,
        gustMs: Double = 5.0,
        uv: Double = 4.0,
        aqi: Int = 45,
        visKm: Double = 16.0,
        condition: WeatherCondition = WeatherCondition.CLEAR_NIGHT
    ): WeatherData {
        return WeatherData(
            city = City(id = "1", name = "New Delhi", nameEn = "New Delhi", latitude = 28.6139, longitude = 77.2090),
            currentTempC = tempC,
            feelsLikeC = tempC,
            condition = condition,
            conditionName = condition.label,
            maxTempC = tempC + 4,
            minTempC = tempC - 5,
            humidity = humidity,
            windSpeedMs = windMs,
            windGustsMs = gustMs,
            windDegree = 180f,
            pressureHpa = 1012,
            visibilityKm = visKm,
            uvIndex = uv,
            uvIndexMax = uv,
            aqi = aqi,
            precipitationMm = 0.0,
            precipitationProbabilityMax = 10,
            hourlyForecast = emptyList(),
            dailyForecast = emptyList(),
            sunriseTime = "06:15",
            sunsetTime = "18:30",
            isDay = condition == WeatherCondition.CLEAR_DAY
        )
    }

    @Test
    fun personalAlertEvaluator_triggersMatchingRules() {
        val weather = sampleWeather(
            tempC = 42,
            gustMs = 15.0, // 54 km/h
            uv = 9.0,
            aqi = 195
        )
        val config = PersonalAlertConfig(enabled = true)
        val matches = PersonalAlertEvaluator.evaluate(weather, config, TemperatureUnit.CELSIUS)

        assertEquals(4, matches.size)
        assertTrue(matches.any { it.type == PersonalAlertRuleType.AQI })
        assertTrue(matches.any { it.type == PersonalAlertRuleType.UV })
        assertTrue(matches.any { it.type == PersonalAlertRuleType.WIND_GUST })
        assertTrue(matches.any { it.type == PersonalAlertRuleType.HIGH_TEMP })
    }

    @Test
    fun personalAlertEvaluator_returnsEmptyWhenDisabled() {
        val weather = sampleWeather(tempC = 45, aqi = 300, uv = 11.0, gustMs = 20.0)
        val matches = PersonalAlertEvaluator.evaluate(weather, PersonalAlertConfig(enabled = false))
        assertTrue(matches.isEmpty())
    }

    @Test
    fun outdoorIndices_stargazingHigherOnClearLowHumidityNight() {
        val clear = sampleWeather(condition = WeatherCondition.CLEAR_NIGHT, humidity = 40, visKm = 20.0)
        val stormy = sampleWeather(condition = WeatherCondition.THUNDERSTORM, humidity = 92, visKm = 3.0)

        val clearScore = OutdoorIndicesCalculator.calculateStargazingScore(clear, moonIlluminationPct = 10)
        val stormyScore = OutdoorIndicesCalculator.calculateStargazingScore(stormy, moonIlluminationPct = 90)

        assertTrue(clearScore.score >= 80)
        assertTrue(stormyScore.score < 20)
    }

    @Test
    fun outdoorIndices_heatStressReflectsHotHumidWeather() {
        val hotHumid = sampleWeather(tempC = 38, humidity = 75, windMs = 1.0, uv = 9.0)
        val mild = sampleWeather(tempC = 22, humidity = 45, windMs = 4.0, uv = 3.0)

        val hotInfo = OutdoorIndicesCalculator.calculateHeatStressIndex(hotHumid)
        val mildInfo = OutdoorIndicesCalculator.calculateHeatStressIndex(mild)

        assertTrue(hotInfo.wbgtApproxC > mildInfo.wbgtApproxC)
        assertTrue(hotInfo.wbgtApproxC >= 31)
    }

    @Test
    fun morningBriefingText_includesOptionalSavedCitySummary() {
        val lines = MorningBriefingText.bodyLines(
            conditionName = "Clear",
            currentTemp = 26,
            feelsLike = 27,
            high = 31,
            low = 19,
            rainChancePct = 5,
            unitSymbol = "°C",
            alertHeadline = null,
            savedCitySummary = "📍 Mumbai: 32°C (Humid) (+6°C warmer)"
        )
        assertTrue(lines.any { it.contains("Mumbai") })
    }
}
