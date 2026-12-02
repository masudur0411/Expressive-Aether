package com.expressiveaether.app.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.expressiveaether.app.data.RadarFrame
import com.expressiveaether.app.data.RadarFrameTimeline
import com.expressiveaether.app.data.RainViewerRepository
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase

/**
 * Weather Radar page (RainViewer frames on MapLibre base maps).
 * A standalone Activity like CycloneDetailActivity, so it gets the native
 * page transition and predictive-back gesture. Frames are fetched fresh
 * from the surviving RainViewer data layer ([RainViewerRepository]) and
 * merged into one timeline by [RadarFrameTimeline].
 */
class RadarActivity : ComponentActivity() {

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
        val hasHolder = RadarDataHolder.city != null
        val city = RadarDataHolder.city ?: WeatherRepository.decodeCityJsonOrDefault(
            intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON),
            repo
        )
        val language = if (hasHolder) RadarDataHolder.language else repo.getLanguage()
        val weatherAdaptiveThemeEnabled =
            if (hasHolder) RadarDataHolder.weatherAdaptiveThemeEnabled else repo.isWeatherAdaptiveThemeEnabled()
        val themePreset = if (hasHolder) RadarDataHolder.themePreset else repo.getThemePreset()
        val themeMode = if (hasHolder) RadarDataHolder.themeMode else repo.getThemeMode()
        val weather = RadarDataHolder.weatherData ?: repo.getMemoryCachedWeatherOrNull(city)

        setContent {
            var frames by remember { mutableStateOf<List<RadarFrame>>(emptyList()) }
            var host by remember { mutableStateOf<String?>(null) }
            var isLoading by remember { mutableStateOf(true) }
            var loadFailed by remember { mutableStateOf(false) }
            var refreshTick by remember { mutableIntStateOf(0) }

            LaunchedEffect(refreshTick) {
                isLoading = true
                val result = RainViewerRepository.getInstance()
                    .getRadarData(forceRefresh = refreshTick > 0)
                result.onSuccess { response ->
                    val merged = RadarFrameTimeline.mergeFrames(response)
                    host = response.host
                    frames = merged
                    loadFailed = merged.isEmpty()
                }.onFailure {
                    loadFailed = true
                }
                isLoading = false
            }

            RadarScreen(
                city = city,
                weather = weather,
                language = language,
                weatherAdaptiveThemeEnabled = weatherAdaptiveThemeEnabled,
                themePreset = themePreset,
                themeMode = themeMode,
                frames = frames,
                host = host,
                isLoading = isLoading,
                loadFailed = loadFailed,
                onBack = { finish() },
                onRetry = { refreshTick++ },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            RadarDataHolder.clear()
        }
    }
}
