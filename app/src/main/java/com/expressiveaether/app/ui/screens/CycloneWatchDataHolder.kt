package com.expressiveaether.app.ui.screens

import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.CycloneState
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset

/**
 * Cyclone Watch detail screen (CycloneDetailActivity) data holder.
 * Mirrors the AlertDetailDataHolder / WindDetailDataHolder pattern: the
 * home card hands over the already-loaded [CycloneState] plus the theme
 * context, so the detail screen opens instantly without a refetch.
 */
object CycloneWatchDataHolder {
    var state: CycloneState? = null
    var weatherData: WeatherData? = null
    var city: City? = null
    var language: AppLanguage = AppLanguage.JAPANESE
    var weatherAdaptiveThemeEnabled: Boolean = true
    var themePreset: ThemePreset = ThemePreset.WEATHER
    var themeMode: ThemeMode = ThemeMode.WEATHER

    fun set(
        state: CycloneState?,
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
