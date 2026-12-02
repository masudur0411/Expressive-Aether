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
import com.expressiveaether.app.data.CycloneRepository
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase

/**
 * Cyclone Watch detail page (North Indian Ocean, JTWC data via NOAA).
 * A standalone Activity like AlertDetailActivity, so it gets the native
 * page transition and predictive-back gesture.
 */
class CycloneDetailActivity : ComponentActivity() {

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
        val hasHolder = CycloneWatchDataHolder.city != null || CycloneWatchDataHolder.state != null
        val city = CycloneWatchDataHolder.city ?: WeatherRepository.decodeCityJsonOrDefault(
            intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON),
            repo
        )
        val language = if (hasHolder) CycloneWatchDataHolder.language else repo.getLanguage()
        val weatherAdaptiveThemeEnabled =
            if (hasHolder) CycloneWatchDataHolder.weatherAdaptiveThemeEnabled else repo.isWeatherAdaptiveThemeEnabled()
        val themePreset = if (hasHolder) CycloneWatchDataHolder.themePreset else repo.getThemePreset()
        val themeMode = if (hasHolder) CycloneWatchDataHolder.themeMode else repo.getThemeMode()
        val weather = CycloneWatchDataHolder.weatherData ?: repo.getMemoryCachedWeatherOrNull(city)
        val initialState = CycloneWatchDataHolder.state

        setContent {
            var cycloneState by remember { mutableStateOf(initialState) }
            var refreshTick by remember { mutableStateOf(0) }

            LaunchedEffect(refreshTick) {
                if (cycloneState == null || refreshTick > 0) {
                    cycloneState = CycloneRepository.getState(forceFresh = refreshTick > 0)
                }
            }

            CycloneDetailScreen(
                state = cycloneState,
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
            CycloneWatchDataHolder.clear()
        }
    }
}
