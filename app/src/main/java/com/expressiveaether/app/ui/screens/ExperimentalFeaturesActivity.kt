package com.expressiveaether.app.ui.screens

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.expressiveaether.app.data.LocalAppLanguage
import com.expressiveaether.app.data.LocalAppStrings
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.util.LocaleUtils

/**
 * 試験的機能一覧専用の独立した Activity。
 * ネイティブな新画面として起動され、Android OS 標準の遷移アニメーションおよび
 * Android 14/15/16 の予測型戻る（Predictive Back）ジェスチャーアニメーションに完全対応する。
 */
class ExperimentalFeaturesActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        val repo = WeatherRepository(context = applicationContext)
        val initialWeather = SettingsDataHolder.weatherData
            ?: repo.getMemoryCachedWeatherOrNull(repo.getLastSelectedCity())

        setContent {
            val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
            val language = remember(settingsVersion) { repo.getLanguage() }
            val themePreset = remember(settingsVersion) { repo.getThemePreset() }
            val themeMode = remember(settingsVersion) { repo.getThemeMode() }
            val accentColorMode = remember(settingsVersion) { repo.getAccentColorMode() }
            val frostedGlassOpacity = remember(settingsVersion) { repo.getFrostedGlassOpacity() }
            val isWindRadarEnabled = remember(settingsVersion) { repo.getWindRadarEnabled() }
            val isAmbientSoundEnabled = remember(settingsVersion) { repo.isAmbientSoundEnabled() }
            val isAqiMapEnabled = remember(settingsVersion) { repo.getAqiMapEnabled() }
            val isAiWeatherSummaryEnabled = remember(settingsVersion) { repo.getAiWeatherSummaryEnabled() }

            val isSystemDark = isSystemInDarkTheme()
            val isDark = ThemeMode.resolveIsDark(
                themeMode = themeMode,
                isDay = initialWeather?.isDay ?: true,
                isSystemDark = isSystemDark
            )

            ExpressiveWeatherTheme(
                darkTheme = isDark,
                dynamicColor = (themePreset == ThemePreset.SYSTEM),
                weatherCondition = if (themePreset == ThemePreset.WEATHER) {
                    initialWeather?.condition
                } else null,
                weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
                themePreset = themePreset,
                accentColorMode = accentColorMode,
                frostedGlassOpacity = frostedGlassOpacity,
                language = language
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides language,
                    LocalAppStrings provides language.strings
                ) {
                    ExperimentalFeaturesScreen(
                        weather = initialWeather,
                        language = language,
                        isWindRadarEnabled = isWindRadarEnabled,
                        isAmbientSoundEnabled = isAmbientSoundEnabled,
                        isAqiMapEnabled = isAqiMapEnabled,
                        isAiWeatherSummaryEnabled = isAiWeatherSummaryEnabled,
                        onToggleWindRadar = { repo.setWindRadarEnabled(it) },
                        onToggleAmbientSound = { enabled ->
                            repo.setAmbientSoundEnabled(enabled)
                            com.expressiveaether.app.data.AmbientSoundManager.setEnabled(
                                this@ExperimentalFeaturesActivity, enabled
                            )
                        },
                        onToggleAqiMap = { repo.setAqiMapEnabled(it) },
                        onToggleAiWeatherSummary = { repo.setAiWeatherSummaryEnabled(it) },
                        onBack = { finish() },
                        embeddedInPane = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
