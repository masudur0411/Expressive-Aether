package com.expressiveaether.app.ui.screens

import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.BmdWarningState
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset

/**
 * BMD Warnings detail screen (BmdWarningDetailActivity) data holder.
 * Mirrors the FloodWatchDataHolder pattern: the home card hands over the
 * already-loaded [BmdWarningState] plus the theme context, so the detail
 * screen opens instantly without a refetch.
 */
object BmdWarningDataHolder {
    var state: BmdWarningState? = null
    var weatherData: WeatherData? = null
    var city: City? = null
    var language: AppLanguage = AppLanguage.JAPANESE
    var weatherAdaptiveThemeEnabled: Boolean = true
    var themePreset: ThemePreset = ThemePreset.WEATHER
    var themeMode: ThemeMode = ThemeMode.WEATHER

    fun set(
        state: BmdWarningState?,
        weather: WeatherData?,
        city: City?,
        language: AppLanguage,
        weatherAdaptiveThemeEnabled: Boolean = true,
        themePreset: ThemePreset = ThemePreset.WEATHER,
        themeMode: ThemeMode = ThemeMode.WEATHER
    ) {
        this.state = state
        this.weatherData = weather
        this.city = city
        this.language = language
        this.weatherAdaptiveThemeEnabled = weatherAdaptiveThemeEnabled
        this.themePreset = themePreset
        this.themeMode = themeMode
    }

    fun clear() {
        state = null
        weatherData = null
        city = null
        language = AppLanguage.JAPANESE
        weatherAdaptiveThemeEnabled = true
        themePreset = ThemePreset.WEATHER
        themeMode = ThemeMode.WEATHER
    }
}
