package com.expressiveaether.app.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.expressiveaether.app.data.BmdWarningRepository
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase

/**
 * BMD Warnings detail page (Bangladesh Meteorological Department
 * bulletins). A standalone Activity like FloodDetailActivity, so it gets
 * the native page transition and predictive-back gesture.
 */
class BmdWarningDetailActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.expressiveaether.app.util.LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.expressiveaether.app.util.LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        val db = WeatherDatabase.getInstance(applicationContext)
        val repo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = applicationContext
        )
        val hasHolder = BmdWarningDataHolder.city != null || BmdWarningDataHolder.state != null
        val city = BmdWarningDataHolder.city ?: WeatherRepository.decodeCityJsonOrDefault(
            intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON),
            repo
        )
        val language = if (hasHolder) BmdWarningDataHolder.language else repo.getLanguage()
        val weatherAdaptiveThemeEnabled =
            if (hasHolder) BmdWarningDataHolder.weatherAdaptiveThemeEnabled else repo.isWeatherAdaptiveThemeEnabled()
        val themePreset = if (hasHolder) BmdWarningDataHolder.themePreset else repo.getThemePreset()
        val themeMode = if (hasHolder) BmdWarningDataHolder.themeMode else repo.getThemeMode()
        val weather = BmdWarningDataHolder.weatherData ?: repo.getMemoryCachedWeatherOrNull(city)
        val initialState = BmdWarningDataHolder.state

        setContent {
            var bmdState by remember { mutableStateOf(initialState) }
            var refreshTick by remember { mutableStateOf(0) }

            LaunchedEffect(refreshTick) {
                if (bmdState == null || refreshTick > 0) {
                    bmdState = BmdWarningRepository.fetchWarnings(
                        forceFresh = refreshTick > 0
                    )
                }
            }

            BmdWarningDetailScreen(
                state = bmdState,
                weather = weather,
                city = city,
                language = language,
                weatherAdaptiveThemeEnabled = weatherAdaptiveThemeEnabled,
                themePreset = themePreset,
                themeMode = themeMode,
                onBack = { finish() },
                onRetry = { refreshTick++ },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            BmdWarningDataHolder.clear()
        }
    }
}
