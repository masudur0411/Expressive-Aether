package com.expressiveaether.app.ui.dream

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.expressiveaether.app.data.DreamPreferences
import com.expressiveaether.app.data.LocalAppLanguage
import com.expressiveaether.app.data.LocalAppStrings
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.screens.SettingsDataHolder
import com.expressiveaether.app.util.LocaleUtils

/**
 * Android DayDream（スクリーンセーバー）設定画面の独立 Activity。
 * OS の「設定 → ディスプレイ → スクリーンセーバー → ⚙️」およびアプリ内「外観設定」の両方から起動可能。
 */
class DreamSettingsActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        val db = WeatherDatabase.getInstance(applicationContext)
        val weatherRepo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = applicationContext
        )
        val initialLang = weatherRepo.getLanguage()
        val initialTempUnit = weatherRepo.getTemperatureUnit()
        val initialWindUnit = weatherRepo.getWindSpeedUnit()
        val lastCity = weatherRepo.getLastSelectedCity()
        val initialWeather = SettingsDataHolder.weatherData
            ?: weatherRepo.getMemoryCachedWeatherOrNull(lastCity)

        DreamPreferences.load(applicationContext)

        setContent {
            val config by DreamPreferences.configFlow.collectAsState()
            val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
            val isFrostedGlassEnabled = remember(settingsVersion) { weatherRepo.getFrostedGlassEnabled() }
            val frostedGlassOpacity = remember(settingsVersion) { weatherRepo.getFrostedGlassOpacity() }
            val themeMode = remember(settingsVersion) { weatherRepo.getThemeMode() }
            val themePreset = remember(settingsVersion) { weatherRepo.getThemePreset() }
            val accentColorMode = remember(settingsVersion) { weatherRepo.getAccentColorMode() }
            val bentoCardOrder = remember(settingsVersion) { weatherRepo.getBentoCardOrder() }
            val hiddenBentoCards = remember(settingsVersion) { weatherRepo.getHiddenBentoCards() }

            var weatherData by remember { mutableStateOf<WeatherData?>(initialWeather) }
            LaunchedEffect(lastCity) {
                if (weatherData == null) {
                    weatherData = weatherRepo.getCachedWeatherOrNull(lastCity)
                }
            }

            val isDark = ThemeMode.resolveIsDark(
                themeMode = themeMode,
                isDay = weatherData?.isDay ?: true,
                isSystemDark = isSystemInDarkTheme()
            )

            ExpressiveWeatherTheme(
                darkTheme = isDark,
                weatherCondition = if (themePreset == ThemePreset.WEATHER) weatherData?.condition else null,
                weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
                themePreset = themePreset,
                accentColorMode = accentColorMode,
                frostedGlassOpacity = frostedGlassOpacity,
                language = initialLang
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides initialLang,
                    LocalAppStrings provides initialLang.strings
                ) {
                    DreamSettingsScreen(
                        weather = weatherData,
                        language = initialLang,
                        temperatureUnit = initialTempUnit,
                        windSpeedUnit = initialWindUnit,
                        config = config,
                        isFrostedGlassEnabled = isFrostedGlassEnabled,
                        themeMode = themeMode,
                        themePreset = themePreset,
                        accentColorMode = accentColorMode,
                        frostedGlassOpacity = frostedGlassOpacity,
                        bentoCardOrder = bentoCardOrder,
                        hiddenBentoCards = hiddenBentoCards,
                        onBack = { finish() },
                        onOpenOsDreamSettings = {
                            try {
                                startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
                            } catch (_: Exception) {
                                try {
                                    startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))
                                } catch (_: Exception) {
                                }
                            }
                        },
                        onUpdateConfig = { transform ->
                            DreamPreferences.update(applicationContext, transform)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
