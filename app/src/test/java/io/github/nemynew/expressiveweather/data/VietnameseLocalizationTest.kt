package io.github.nemynew.expressiveweather.data

import io.github.nemynew.expressiveweather.theme.AccentColorMode
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.ui.widget.MaterialWidgetShape
import io.github.nemynew.expressiveweather.ui.widget.WidgetConfig
import io.github.nemynew.expressiveweather.ui.widget.WidgetStyle
import io.github.nemynew.expressiveweather.ui.widget.WidgetUiModelBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class VietnameseLocalizationTest {

    private fun containsVietnameseDiacritic(text: String): Boolean {
        return text.any { ch -> ch > '\u007F' }
    }

    private fun assertLocalizedVietnamese(
        context: String,
        vi: String,
        en: String,
        ja: String
    ) {
        assertTrue("$context should not be blank", vi.isNotBlank())
        assertNotEquals("$context should differ from English ($en)", en, vi)
        assertNotEquals("$context should differ from Japanese ($ja)", ja, vi)
    }

    @Test
    fun appLanguage_resolvesVietnameseCodesLocaleAndDisplayNames() {
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromCode("vi"))
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromCode("vi-VN"))
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromCode("VI"))
        assertEquals("Tiếng Việt", AppLanguage.VIETNAMESE.displayName)
        assertEquals(Locale.forLanguageTag("vi-VN"), AppLanguage.VIETNAMESE.locale)

        // Full 10x10 getDisplayNameIn matrix
        assertEquals(10, AppLanguage.entries.size)
        for (target in AppLanguage.entries) {
            for (displayLang in AppLanguage.entries) {
                val name = target.getDisplayNameIn(displayLang)
                assertTrue(
                    "Display name of $target in $displayLang should not be blank",
                    name.isNotBlank()
                )
            }
        }
        assertEquals("Vietnamese", AppLanguage.VIETNAMESE.getDisplayNameIn(AppLanguage.ENGLISH))
        assertEquals("ベトナム語", AppLanguage.VIETNAMESE.getDisplayNameIn(AppLanguage.JAPANESE))
        assertEquals("Tiếng Việt", AppLanguage.VIETNAMESE.getDisplayNameIn(AppLanguage.VIETNAMESE))
        assertEquals("Tiếng Nhật", AppLanguage.JAPANESE.getDisplayNameIn(AppLanguage.VIETNAMESE))
    }

    @Test
    fun weatherConditionsDirectionsDaysAndTime_localizeToVietnamese() {
        WeatherCondition.entries.forEach { cond ->
            val label = cond.getLocalizedLabel(AppLanguage.VIETNAMESE)
            val tagline = cond.getLocalizedTagline(AppLanguage.VIETNAMESE)
            assertLocalizedVietnamese(
                context = "Condition $cond label",
                vi = label,
                en = cond.getLocalizedLabel(AppLanguage.ENGLISH),
                ja = cond.getLocalizedLabel(AppLanguage.JAPANESE)
            )
            assertLocalizedVietnamese(
                context = "Condition $cond tagline",
                vi = tagline,
                en = cond.getLocalizedTagline(AppLanguage.ENGLISH),
                ja = cond.getLocalizedTagline(AppLanguage.JAPANESE)
            )
        }

        // All 16 compass points in Vietnamese
        val expectedDirections = listOf(
            "北" to "B",
            "北北東" to "BĐB",
            "北東" to "ĐB",
            "東北東" to "ĐĐB",
            "東" to "Đ",
            "東南東" to "ĐĐN",
            "南東" to "ĐN",
            "南南東" to "NĐN",
            "南" to "N",
            "南南西" to "NTN",
            "南西" to "TN",
            "西南西" to "TTN",
            "西" to "T",
            "西北西" to "TTB",
            "北西" to "TB",
            "北北西" to "BTB"
        )
        for ((jaDir, viDir) in expectedDirections) {
            assertEquals("Wind direction $jaDir", viDir, getLocalizedWindDirection(jaDir, AppLanguage.VIETNAMESE))
        }

        // Day labels round-trip
        val dayPairs = listOf(
            Triple("Today", "今日", "Hôm nay"),
            Triple("Tomorrow", "明日", "Ngày mai"),
            Triple("Mon", "月", "T2"),
            Triple("Tue", "火", "T3"),
            Triple("Wed", "水", "T4"),
            Triple("Thu", "木", "T5"),
            Triple("Fri", "金", "T6"),
            Triple("Sat", "土", "T7"),
            Triple("Sun", "日", "CN")
        )
        for ((en, ja, vi) in dayPairs) {
            assertEquals(vi, getLocalizedDayLabel(en, AppLanguage.VIETNAMESE))
            assertEquals(vi, getLocalizedDayLabel(ja, AppLanguage.VIETNAMESE))
            assertEquals(en, getLocalizedDayLabel(vi, AppLanguage.ENGLISH))
            assertEquals(ja, getLocalizedDayLabel(vi, AppLanguage.JAPANESE))
        }

        assertEquals("Hiện tại", getLocalizedTimeLabel("Now", AppLanguage.VIETNAMESE))
        assertEquals("Hiện tại", getLocalizedTimeLabel("現在", AppLanguage.VIETNAMESE))
        assertEquals("Now", getLocalizedTimeLabel("Hiện tại", AppLanguage.ENGLISH))
        assertEquals("現在", getLocalizedTimeLabel("Hiện tại", AppLanguage.JAPANESE))
    }

    @Test
    fun cityLocalizationAndMasterSearch_supportVietnameseCities() {
        val hanoi = City("hanoi", "ハノイ", "Hanoi", "ベトナム", 21.0285, 105.8542)
        val hcmc = City("hcmc", "ホーチミン", "Ho Chi Minh City", "ベトナム", 10.8231, 106.6297)
        val danang = City("danang", "ダナン", "Da Nang", "ベトナム", 16.0544, 108.2022)

        assertEquals("Hà Nội", hanoi.localizedName(AppLanguage.VIETNAMESE))
        assertEquals("TP. Hồ Chí Minh", hcmc.localizedName(AppLanguage.VIETNAMESE))
        assertEquals("Đà Nẵng", danang.localizedName(AppLanguage.VIETNAMESE))

        val hanoiResults = CitySearchEngine.searchLocalMaster("Hà Nội", AppLanguage.VIETNAMESE)
        assertTrue("Master search should find Hanoi for 'Hà Nội'", hanoiResults.isNotEmpty())
        assertEquals("Hà Nội", hanoiResults.first().localizedName(AppLanguage.VIETNAMESE))
        assertEquals("Việt Nam", hanoiResults.first().country)
        assertFalse(
            isLocationOrCountryInJapan(
                hanoiResults.first().country,
                hanoiResults.first().latitude,
                hanoiResults.first().longitude
            )
        )

        val hcmcResults = CitySearchEngine.searchLocalMaster("Hồ Chí Minh", AppLanguage.VIETNAMESE)
        assertTrue("Master search should find Ho Chi Minh City", hcmcResults.isNotEmpty())
        assertEquals("TP. Hồ Chí Minh", hcmcResults.first().localizedName(AppLanguage.VIETNAMESE))

        val danangResults = CitySearchEngine.searchLocalMaster("Đà Nẵng", AppLanguage.VIETNAMESE)
        assertTrue("Master search should find Da Nang", danangResults.isNotEmpty())
        assertEquals("Đà Nẵng", danangResults.first().localizedName(AppLanguage.VIETNAMESE))
    }

    @Test
    fun unitsThemesWidgetsAlertsMoonDrynessAndNowcast_localizeToVietnamese() {
        // Vietnam standard wind unit is km/h
        assertEquals("km/h", WindSpeedUnit.FOLLOW_LANGUAGE.getDisplayUnit(AppLanguage.VIETNAMESE))

        // Update intervals & haptics
        WeatherUpdateInterval.entries.forEach { interval ->
            assertLocalizedVietnamese(
                context = "WeatherUpdateInterval $interval",
                vi = interval.getLabel(AppLanguage.VIETNAMESE),
                en = interval.getLabel(AppLanguage.ENGLISH),
                ja = interval.getLabel(AppLanguage.JAPANESE)
            )
        }
        HapticIntensity.entries.forEach { haptic ->
            assertLocalizedVietnamese(
                context = "HapticIntensity $haptic",
                vi = haptic.getLabel(AppLanguage.VIETNAMESE),
                en = haptic.getLabel(AppLanguage.ENGLISH),
                ja = haptic.getLabel(AppLanguage.JAPANESE)
            )
        }

        // Theme modes, presets, accent color modes
        ThemeMode.entries.forEach { mode ->
            assertLocalizedVietnamese(
                context = "ThemeMode $mode",
                vi = mode.displayName(AppLanguage.VIETNAMESE),
                en = mode.displayName(AppLanguage.ENGLISH),
                ja = mode.displayName(AppLanguage.JAPANESE)
            )
        }
        ThemePreset.entries.forEach { preset ->
            assertLocalizedVietnamese(
                context = "ThemePreset $preset",
                vi = preset.displayName(AppLanguage.VIETNAMESE),
                en = preset.displayName(AppLanguage.ENGLISH),
                ja = preset.displayName(AppLanguage.JAPANESE)
            )
        }
        AccentColorMode.entries.forEach { mode ->
            assertLocalizedVietnamese(
                context = "AccentColorMode $mode",
                vi = mode.title(AppLanguage.VIETNAMESE),
                en = mode.title(AppLanguage.ENGLISH),
                ja = mode.title(AppLanguage.JAPANESE)
            )
        }

        // Widgets
        WidgetStyle.entries.forEach { style ->
            assertLocalizedVietnamese(
                context = "WidgetStyle $style",
                vi = style.getDescription(AppLanguage.VIETNAMESE),
                en = style.getDescription(AppLanguage.ENGLISH),
                ja = style.getDescription(AppLanguage.JAPANESE)
            )
        }
        assertLocalizedVietnamese(
            context = "MaterialWidgetShape.PILL",
            vi = MaterialWidgetShape.PILL.getDisplayName(AppLanguage.VIETNAMESE),
            en = MaterialWidgetShape.PILL.getDisplayName(AppLanguage.ENGLISH),
            ja = MaterialWidgetShape.PILL.getDisplayName(AppLanguage.JAPANESE)
        )

        val hanoi = City("hanoi", "Hà Nội", "Hanoi", "Việt Nam", 21.0285, 105.8542)
        val placeholder = WidgetUiModelBuilder.build(
            config = WidgetConfig(appWidgetId = 888),
            weather = null,
            language = AppLanguage.VIETNAMESE,
            temperatureUnit = TemperatureUnit.CELSIUS,
            windSpeedUnit = WindSpeedUnit.FOLLOW_LANGUAGE,
            fallbackCity = hanoi,
            isRefreshing = false
        )
        val enPlaceholder = WidgetUiModelBuilder.build(
            config = WidgetConfig(appWidgetId = 888),
            weather = null,
            language = AppLanguage.ENGLISH,
            temperatureUnit = TemperatureUnit.CELSIUS,
            windSpeedUnit = WindSpeedUnit.FOLLOW_LANGUAGE,
            fallbackCity = hanoi,
            isRefreshing = false
        )
        assertEquals("Hà Nội", placeholder.cityName)
        assertTrue(placeholder.conditionLabel.isNotBlank())
        assertNotEquals(enPlaceholder.conditionLabel, placeholder.conditionLabel)

        // JMA Warnings, Kikikuru, Global Alerts, Bug/Feature categories
        val heavyRain = JmaWarningMaster.getLocalizedWarningName("大雨警報", AppLanguage.VIETNAMESE)
        assertLocalizedVietnamese(
            context = "JMA warning 大雨警報",
            vi = heavyRain,
            en = JmaWarningMaster.getLocalizedWarningName("大雨警報", AppLanguage.ENGLISH),
            ja = "大雨警報"
        )
        assertLocalizedVietnamese(
            context = "AlertLevel.LEVEL_4",
            vi = AlertLevel.LEVEL_4.getTitle(AppLanguage.VIETNAMESE),
            en = AlertLevel.LEVEL_4.getTitle(AppLanguage.ENGLISH),
            ja = AlertLevel.LEVEL_4.getTitle(AppLanguage.JAPANESE)
        )
        assertLocalizedVietnamese(
            context = "DisasterType.LANDSLIDE",
            vi = DisasterType.LANDSLIDE.getLabel(AppLanguage.VIETNAMESE),
            en = DisasterType.LANDSLIDE.getLabel(AppLanguage.ENGLISH),
            ja = DisasterType.LANDSLIDE.getLabel(AppLanguage.JAPANESE)
        )
        assertLocalizedVietnamese(
            context = "NWS Tornado Warning",
            vi = GlobalAlertItem.translateNwsEvent("Tornado Warning", AppLanguage.VIETNAMESE),
            en = GlobalAlertItem.translateNwsEvent("Tornado Warning", AppLanguage.ENGLISH),
            ja = GlobalAlertItem.translateNwsEvent("Tornado Warning", AppLanguage.JAPANESE)
        )
        assertLocalizedVietnamese(
            context = "GDACS TC",
            vi = GlobalAlertItem.translateGdacsEvent("Test", "TC", AppLanguage.VIETNAMESE),
            en = GlobalAlertItem.translateGdacsEvent("Test", "TC", AppLanguage.ENGLISH),
            ja = GlobalAlertItem.translateGdacsEvent("Test", "TC", AppLanguage.JAPANESE)
        )
        assertLocalizedVietnamese(
            context = "WMO Heavy Rain",
            vi = GlobalAlertItem.translateWmoEvent("Heavy Rain", AppLanguage.VIETNAMESE),
            en = GlobalAlertItem.translateWmoEvent("Heavy Rain", AppLanguage.ENGLISH),
            ja = GlobalAlertItem.translateWmoEvent("Heavy Rain", AppLanguage.JAPANESE)
        )
        assertLocalizedVietnamese(
            context = "MeteoAlarm Wind",
            vi = GlobalAlertItem.translateMeteoAlarmEvent("Wind", AppLanguage.VIETNAMESE),
            en = GlobalAlertItem.translateMeteoAlarmEvent("Wind", AppLanguage.ENGLISH),
            ja = GlobalAlertItem.translateMeteoAlarmEvent("Wind", AppLanguage.JAPANESE)
        )

        BugReportCategory.entries.forEach { cat ->
            assertLocalizedVietnamese(
                context = "BugReportCategory $cat",
                vi = cat.label(AppLanguage.VIETNAMESE),
                en = cat.label(AppLanguage.ENGLISH),
                ja = cat.label(AppLanguage.JAPANESE)
            )
        }
        FeatureRequestCategory.entries.forEach { cat ->
            assertLocalizedVietnamese(
                context = "FeatureRequestCategory $cat",
                vi = cat.label(AppLanguage.VIETNAMESE),
                en = cat.label(AppLanguage.ENGLISH),
                ja = cat.label(AppLanguage.JAPANESE)
            )
        }

        // Moon phase & Dryness index & Precipitation nowcast
        val moon = MoonPhaseCalculator.calculate(AppLanguage.VIETNAMESE)
        val enMoon = MoonPhaseCalculator.calculate(AppLanguage.ENGLISH)
        val jaMoon = MoonPhaseCalculator.calculate(AppLanguage.JAPANESE)
        assertLocalizedVietnamese("MoonPhase", moon.phaseName, enMoon.phaseName, jaMoon.phaseName)

        DrynessRank.entries.forEach { rank ->
            assertLocalizedVietnamese(
                context = "DrynessRank $rank label",
                vi = rank.label(AppLanguage.VIETNAMESE),
                en = rank.label(AppLanguage.ENGLISH),
                ja = rank.label(AppLanguage.JAPANESE)
            )
            assertLocalizedVietnamese(
                context = "DrynessRank $rank guidance",
                vi = rank.guidance(AppLanguage.VIETNAMESE),
                en = rank.guidance(AppLanguage.ENGLISH),
                ja = rank.guidance(AppLanguage.JAPANESE)
            )
        }

        val mockNowcast = PrecipitationAnalyzer.createMock(RainStatus.RAIN_APPROACHING)
        val viHeadline = mockNowcast.localizedHeadlines[AppLanguage.VIETNAMESE.code].orEmpty()
        assertTrue("Expected Vietnamese nowcast headline, got: $viHeadline", viHeadline.isNotBlank())
        assertTrue("Expected Vietnamese diacritics in nowcast headline: $viHeadline", containsVietnameseDiacritic(viHeadline))
        assertNotEquals(mockNowcast.localizedHeadlines[AppLanguage.ENGLISH.code], viHeadline)
        assertNotEquals(mockNowcast.localizedHeadlines[AppLanguage.JAPANESE.code], viHeadline)

        // VietnameseStrings spot-checks
        assertTrue(containsVietnameseDiacritic(VietnameseStrings.settingsTitle))
        assertTrue(containsVietnameseDiacritic(VietnameseStrings.dataSourcesTitle))
        assertTrue(containsVietnameseDiacritic(VietnameseStrings.changeLanguageTitle))
        assertNotEquals(EnglishStrings.settingsTitle, VietnameseStrings.settingsTitle)
        assertNotEquals(EnglishStrings.dataSourcesTitle, VietnameseStrings.dataSourcesTitle)
        assertNotEquals(EnglishStrings.changeLanguageTitle, VietnameseStrings.changeLanguageTitle)
    }
}
