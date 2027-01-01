package com.expressiveaether.app.ui.screens

import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.WeatherUpdateInterval

/**
 * 設定画面 (SettingsActivity / LanguageSelectionActivity / ExperimentalFeaturesActivity) 間で
 * 最小限のインメモリ状態を引き継ぐ軽量データホルダー。
 * 永続化・監視は WeatherRepository (SharedPreferences + settingsVersion Flow) が担う。
 */
object SettingsDataHolder {
    var weatherData: WeatherData? = null
    var language: AppLanguage = AppLanguage.JAPANESE
    var weatherUpdateInterval: WeatherUpdateInterval = WeatherUpdateInterval.DEFAULT
    var isKikikuruTestEnabled: Boolean = false
    var isNwsTestEnabled: Boolean = false
    var isGdacsTestEnabled: Boolean = false
    var isWmoTestEnabled: Boolean = false
    var isMeteoAlarmTestEnabled: Boolean = false
    var initialSection: String = SECTION_ALL

    const val SECTION_ALL = "all"
    const val SECTION_APPEARANCE = "appearance"
    const val SECTION_GENERAL = "general"
    const val SECTION_LANGUAGE = "language"
    const val SECTION_SOURCES = "sources"
    const val SECTION_DEBUG = "debug"

    fun clear() {
        weatherData = null
        language = AppLanguage.JAPANESE
        weatherUpdateInterval = WeatherUpdateInterval.DEFAULT
        isKikikuruTestEnabled = false
        isNwsTestEnabled = false
        isGdacsTestEnabled = false
        isWmoTestEnabled = false
        isMeteoAlarmTestEnabled = false
        initialSection = SECTION_ALL
    }
}
