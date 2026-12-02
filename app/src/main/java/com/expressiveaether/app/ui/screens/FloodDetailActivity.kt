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
import com.expressiveaether.app.data.FfwcRepository
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase

/**
 * Flood Watch detail page (Bangladesh rivers, FFWC data).
 * A standalone Activity like CycloneDetailActivity, so it gets the native
 * page transition and predictive-back gesture.
 */
class FloodDetailActivity : ComponentActivity() {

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
        val hasHolder = FloodWatchDataHolder.city != null || FloodWatchDataHolder.state != null
        val city = FloodWatchDataHolder.city ?: WeatherRepository.decodeCityJsonOrDefault(
            intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON),
            repo
        )
        val language = if (hasHolder) FloodWatchDataHolder.language else repo.getLanguage()
        val weatherAdaptiveThemeEnabled =
            if (hasHolder) FloodWatchDataHolder.weatherAdaptiveThemeEnabled else repo.isWeatherAdaptiveThemeEnabled()
        val themePreset = if (hasHolder) FloodWatchDataHolder.themePreset else repo.getThemePreset()
        val themeMode = if (hasHolder) FloodWatchDataHolder.themeMode else repo.getThemeMode()
        val weather = FloodWatchDataHolder.weatherData ?: repo.getMemoryCachedWeatherOrNull(city)
        val initialState = FloodWatchDataHolder.state

        setContent {
            var floodState by remember { mutableStateOf(initialState) }
            var refreshTick by remember { mutableStateOf(0) }

            LaunchedEffect(refreshTick) {
                if (floodState == null || refreshTick > 0) {
                    floodState = FfwcRepository.fetchFloodDataForCity(
                        city, forceFresh = refreshTick > 0
                    )
                }
            }

            FloodDetailScreen(
                state = floodState,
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
            FloodWatchDataHolder.clear()
        }
    }
}
