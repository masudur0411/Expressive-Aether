package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesTest {

    private fun sampleWeather(
        tempC: Int = 28,
        humidity: Int = 55,
        windKmH: Double = 10.8,
        gustKmH: Double = 18.0,
        uv: Int = 4,
        aqi: Int = 45,
        visKm: Double = 16.0,
        condition: WeatherCondition = WeatherCondition.CLEAR,
        isDay: Boolean = false
    ): WeatherData {
        return WeatherData(
            city = City(
                id = "1",
                name = "New Delhi",
                nameEn = "New Delhi",
                country = "IN",
                latitude = 28.6139,
                longitude = 77.2090
            ),
            currentTempC = tempC,
            feelsLikeC = tempC,
            minTempC = tempC - 5,
            maxTempC = tempC + 4,
            condition = condition,
            conditionSummary = condition.englishLabel,
            conditionName = condition.label,
            humidity = humidity,
            uvIndex = uv,
            uvLabel = "Moderate",
            windSpeedKmH = windKmH,
            windDirection = "S",
            windDegree = 180f,
            pressureHpa = 1012,
            visibilityKm = visKm,
            airQuality = AirQuality(
                aqi = aqi,
                levelLabel = "Good",
                pm25 = 12.0,
                pm10 = 20.0,
                advice = ""
            ),
            sunSchedule = SunSchedule(
                sunrise = "06:15",
                sunset = "18:30",
                dayProgress = 0.5f,
                daylightHours = "12h 15m"
            ),
            hourlyForecast = emptyList(),
            dailyForecast = emptyList(),
            lastUpdatedTime = "12:00",
            isDay = isDay,
            windGustsKmH = gustKmH
        )
    }

    @Test
    fun personalAlertEvaluator_triggersMatchingRules() {
        val weather = sampleWeather(
            tempC = 42,
            gustKmH = 54.0,
            uv = 9,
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
        val weather = sampleWeather(tempC = 45, aqi = 300, uv = 11, gustKmH = 72.0)
        val matches = PersonalAlertEvaluator.evaluate(weather, PersonalAlertConfig(enabled = false))
        assertTrue(matches.isEmpty())
    }

    @Test
    fun outdoorIndices_stargazingHigherOnClearLowHumidityNight() {
        val clear = sampleWeather(condition = WeatherCondition.CLEAR, humidity = 40, visKm = 20.0)
        val stormy = sampleWeather(condition = WeatherCondition.THUNDERSTORM, humidity = 92, visKm = 3.0)

        val clearScore = OutdoorIndicesCalculator.calculateStargazingScore(clear, moonIlluminationPct = 10)
        val stormyScore = OutdoorIndicesCalculator.calculateStargazingScore(stormy, moonIlluminationPct = 90)

        assertTrue(clearScore.score >= 80)
        assertTrue(stormyScore.score < 20)
    }

    @Test
    fun outdoorIndices_heatStressReflectsHotHumidWeather() {
        val hotHumid = sampleWeather(tempC = 38, humidity = 75, windKmH = 3.6, uv = 9)
        val mild = sampleWeather(tempC = 22, humidity = 45, windKmH = 14.4, uv = 3)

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
