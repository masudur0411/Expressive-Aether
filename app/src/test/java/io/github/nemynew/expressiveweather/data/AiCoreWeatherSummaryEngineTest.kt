package io.github.nemynew.expressiveweather.data

import com.google.mlkit.genai.common.FeatureStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCoreWeatherSummaryEngineTest {

    private fun sampleWeather(
        condition: WeatherCondition = WeatherCondition.FEW_CLOUDS,
        tempC: Int = 18,
        maxC: Int = 22,
        minC: Int = 11,
        uv: Int = 4,
        windKmH: Double = 10.0,
        rainProb: Int = 10
    ): WeatherData {
        return WeatherData(
            city = City(id = "tokyo", name = "東京", nameEn = "Tokyo", country = "Japan", latitude = 35.69, longitude = 139.69),
            currentTempC = tempC,
            feelsLikeC = tempC - 1,
            minTempC = minC,
            maxTempC = maxC,
            condition = condition,
            conditionSummary = condition.label,
            humidity = 55,
            uvIndex = uv,
            uvLabel = "Moderate",
            windSpeedKmH = windKmH,
            windDirection = "SW",
            windDegree = 225f,
            pressureHpa = 1014,
            visibilityKm = 10.0,
            airQuality = AirQuality(aqi = 24, levelLabel = "優良", pm25 = 5.0, pm10 = 10.0, advice = "良好"),
            sunSchedule = SunSchedule(sunrise = "06:20", sunset = "16:30", dayProgress = 0.5f, daylightHours = "10h 10m"),
            hourlyForecast = listOf(
                HourlyForecast(
                    timeLabel = "14:00",
                    hour = 14,
                    tempC = tempC,
                    condition = condition,
                    precipProb = rainProb,
                    humidity = 55,
                    windSpeedKmH = windKmH
                ),
                HourlyForecast(
                    timeLabel = "15:00",
                    hour = 15,
                    tempC = tempC + 1,
                    condition = condition,
                    precipProb = rainProb,
                    humidity = 55,
                    windSpeedKmH = windKmH
                )
            ),
            dailyForecast = emptyList(),
            lastUpdatedTime = "14:00",
            isDay = true,
            precipitationProbabilityMax = rainProb
        )
    }

    @Test
    fun buildWeatherPrompt_containsGroundedMetricsAndTargetLanguage() {
        val weather = sampleWeather(condition = WeatherCondition.RAIN, tempC = 14, maxC = 17, minC = 10, rainProb = 80)
        val promptJa = AiCoreWeatherSummaryEngine.buildWeatherPrompt(
            weather = weather,
            language = AppLanguage.JAPANESE,
            temperatureUnit = TemperatureUnit.CELSIUS,
            windSpeedUnit = WindSpeedUnit.MS
        )
        assertTrue(promptJa.contains("Japanese"))
        assertTrue(promptJa.contains("14°C"))
        assertTrue(promptJa.contains("17°C/10°C"))
        assertTrue(promptJa.contains("80%"))

        val promptEn = AiCoreWeatherSummaryEngine.buildWeatherPrompt(
            weather = weather,
            language = AppLanguage.ENGLISH,
            temperatureUnit = TemperatureUnit.FAHRENHEIT,
            windSpeedUnit = WindSpeedUnit.MPH
        )
        assertTrue(promptEn.contains("English"))
        assertTrue(promptEn.contains("°F"))
        assertTrue(promptEn.contains("mph"))
    }

    @Test
    fun sanitizeSummaryText_stripsMarkdownAndRejectsTooShort() {
        assertNull(AiCoreWeatherSummaryEngine.sanitizeSummaryText("ok"))
        val sanitized = AiCoreWeatherSummaryEngine.sanitizeSummaryText(
            "## Summary\n- **Today** is sunny and __pleasant__.\n\nBring light layers."
        )
        assertNotNull(sanitized)
        assertFalse(sanitized!!.contains("**"))
        assertFalse(sanitized.contains("##"))
        assertFalse(sanitized.contains("__"))
        assertTrue(sanitized.contains("Today is sunny and pleasant."))
    }

    @Test
    fun buildOnDeviceFallbackSummary_adaptsToRainAndLanguage() {
        val rainy = sampleWeather(condition = WeatherCondition.RAIN, tempC = 15, rainProb = 85)
        val ja = AiCoreWeatherSummaryEngine.buildOnDeviceFallbackSummary(
            rainy, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS
        )
        val en = AiCoreWeatherSummaryEngine.buildOnDeviceFallbackSummary(
            rainy, AppLanguage.ENGLISH, TemperatureUnit.FAHRENHEIT, WindSpeedUnit.MPH
        )
        assertTrue(ja.contains("東京"))
        assertTrue(ja.contains("雨"))
        assertTrue(en.contains("Tokyo"))
        assertTrue(en.contains("umbrella"))
    }

    @Test
    fun buildCacheKey_changesWhenWeatherOrLanguageChanges() {
        val w1 = sampleWeather(tempC = 18)
        val w2 = sampleWeather(tempC = 22)
        val k1 = AiCoreWeatherSummaryEngine.buildCacheKey(w1, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS)
        val k2 = AiCoreWeatherSummaryEngine.buildCacheKey(w2, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS)
        val k3 = AiCoreWeatherSummaryEngine.buildCacheKey(w1, AppLanguage.ENGLISH, TemperatureUnit.CELSIUS, WindSpeedUnit.MS)
        assertEquals(k1, AiCoreWeatherSummaryEngine.buildCacheKey(w1, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS))
        assertNotEquals(k1, k2)
        assertNotEquals(k1, k3)
    }

    @Test
    fun mapFeatureStatus_distinguishesSupportedAndUnsupportedDevices() {
        assertEquals(AiCoreDeviceSupport.AVAILABLE, AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.AVAILABLE))
        assertTrue(AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.AVAILABLE).isSupported)

        assertEquals(AiCoreDeviceSupport.DOWNLOADABLE, AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.DOWNLOADABLE))
        assertTrue(AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.DOWNLOADABLE).isSupported)

        assertEquals(AiCoreDeviceSupport.DOWNLOADING, AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.DOWNLOADING))
        assertTrue(AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.DOWNLOADING).isSupported)

        assertEquals(AiCoreDeviceSupport.UNAVAILABLE, AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.UNAVAILABLE))
        assertFalse(AiCoreWeatherSummaryEngine.mapFeatureStatus(FeatureStatus.UNAVAILABLE).isSupported)
        assertFalse(AiCoreWeatherSummaryEngine.mapFeatureStatus(-999).isSupported)
    }

    @Test
    fun buildWeatherPrompt_includesYesterdayTodayTomorrowAndDeltas() {
        val base = sampleWeather(condition = WeatherCondition.RAIN, tempC = 9, maxC = 14, minC = 8, rainProb = 80)
        val enriched = base.copy(
            yesterdayWeather = YesterdayWeatherSummary(
                condition = WeatherCondition.CLEAR,
                maxTempC = 20,
                minTempC = 11,
                precipitationSumMm = 0.0
            ),
            dailyForecast = listOf(
                DailyForecast("今日", "11/28", WeatherCondition.RAIN, 8, 14, 80),
                DailyForecast("明日", "11/29", WeatherCondition.CLEAR, 7, 19, 10)
            )
        )
        val prompt = AiCoreWeatherSummaryEngine.buildWeatherPrompt(
            weather = enriched,
            language = AppLanguage.JAPANESE,
            temperatureUnit = TemperatureUnit.CELSIUS,
            windSpeedUnit = WindSpeedUnit.MS
        )
        assertTrue(prompt.contains("YESTERDAY:"))
        assertTrue(prompt.contains("-6°C cooler"))
        assertTrue(prompt.contains("TODAY:"))
        assertTrue(prompt.contains("TOMORROW:"))
        assertTrue(prompt.contains("+5°C warmer"))

        val keyBase = AiCoreWeatherSummaryEngine.buildCacheKey(base, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS)
        val keyEnriched = AiCoreWeatherSummaryEngine.buildCacheKey(enriched, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS)
        assertNotEquals(keyBase, keyEnriched)
    }

    @Test
    fun parseSummaryAndOutfit_extractsBothOrFallsBackGracefully() {
        val rawTwoLines = """
            SUMMARY: 今日は晴れ時々曇りで過ごしやすい気温です。明日は少し肌寒くなります。
            OUTFIT: 薄手のカーディガンに長袖シャツを合わせると快適です。
        """.trimIndent()
        val parsed = AiCoreWeatherSummaryEngine.parseSummaryAndOutfit(rawTwoLines, "フォールバック服装")
        assertNotNull(parsed)
        assertTrue(parsed!!.summary.contains("晴れ時々曇り"))
        assertFalse(parsed.summary.contains("OUTFIT"))
        assertTrue(parsed.outfitSuggestion.contains("カーディガン"))

        // OUTFIT 行が省略された場合はフォールバック服装を自動補完
        val rawSingle = "今日は穏やかな晴天が続く見込みです。"
        val fallbackParsed = AiCoreWeatherSummaryEngine.parseSummaryAndOutfit(rawSingle, "長袖シャツがおすすめです。")
        assertNotNull(fallbackParsed)
        assertEquals("長袖シャツがおすすめです。", fallbackParsed!!.outfitSuggestion)
    }

    @Test
    fun buildOnDeviceOutfitSuggestion_adaptsToWeatherAndCoversAllTenLanguages() {
        val freezingSnow = sampleWeather(condition = WeatherCondition.SNOW, tempC = 1, maxC = 3, minC = -2, rainProb = 80)
        val jaSnow = AiCoreWeatherSummaryEngine.buildOnDeviceOutfitSuggestion(freezingSnow, AppLanguage.JAPANESE)
        assertTrue(jaSnow.contains("コート"))
        assertTrue(jaSnow.contains("ブーツ"))

        val hotSunnyUv = sampleWeather(condition = WeatherCondition.CLEAR, tempC = 33, maxC = 35, minC = 25, uv = 9, rainProb = 5)
        val enHot = AiCoreWeatherSummaryEngine.buildOnDeviceOutfitSuggestion(hotSunnyUv, AppLanguage.ENGLISH)
        assertTrue(enHot.contains("sunscreen"))

        val rainyWindy = sampleWeather(condition = WeatherCondition.RAIN, tempC = 15, maxC = 17, minC = 11, windKmH = 34.0, rainProb = 85)
        for (lang in AppLanguage.entries) {
            val suggestion = AiCoreWeatherSummaryEngine.buildOnDeviceOutfitSuggestion(rainyWindy, lang)
            assertTrue("Outfit suggestion should be non-blank for $lang", suggestion.isNotBlank())
        }

        val prompt = AiCoreWeatherSummaryEngine.buildWeatherPrompt(
            rainyWindy, AppLanguage.JAPANESE, TemperatureUnit.CELSIUS, WindSpeedUnit.MS
        )
        assertTrue(prompt.contains("OUTFIT:"))
        assertTrue(prompt.contains("OUTFIT SIGNALS:"))
    }
}
