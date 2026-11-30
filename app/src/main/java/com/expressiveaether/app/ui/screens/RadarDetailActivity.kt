package com.expressiveaether.app.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.radar.RadarDataHolder
import com.expressiveaether.app.ui.radar.RadarDetailScreen

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf

class RadarDetailActivity : ComponentActivity() {

    private val activeLayerIdState = mutableStateOf<String?>(null)
    private val cityNameState = mutableStateOf("")
    private val latitudeState = mutableStateOf(24.6337)
    private val longitudeState = mutableStateOf(87.8460)
    private val countryState = mutableStateOf<String?>(null)

    private fun isValidCoordinate(lat: Double, lon: Double): Boolean =
        lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

    private fun applyLocationFromIntent(intent: Intent, repo: WeatherRepository) {
        val intentCityJson = intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON)
        val decodedIntentCity: com.expressiveaether.app.data.City? = intentCityJson?.takeIf { it.isNotBlank() }?.let { raw ->
            try {
                com.expressiveaether.app.data.WeatherJsonSerializer.json.decodeFromString<com.expressiveaether.app.data.City>(raw)
            } catch (_: Exception) {
                null
            }
        }?.takeIf { isValidCoordinate(it.latitude, it.longitude) }
        val hasHolder = RadarDataHolder.city != null
        val fallbackCity = decodedIntentCity
            ?: (if (hasHolder) RadarDataHolder.city else null)
            ?: repo.resolveFallbackCurrentCity()
        val language = if (hasHolder) RadarDataHolder.language else repo.getLanguage()
        val defaultCurrentLocation = when (language) {
            com.expressiveaether.app.data.AppLanguage.JAPANESE -> "現在地"
            com.expressiveaether.app.data.AppLanguage.KOREAN -> "현재 위치"
            com.expressiveaether.app.data.AppLanguage.ENGLISH -> "Current Location"
            com.expressiveaether.app.data.AppLanguage.SIMPLIFIED_CHINESE -> "当前位置"
            com.expressiveaether.app.data.AppLanguage.TRADITIONAL_CHINESE -> "當前位置"
            com.expressiveaether.app.data.AppLanguage.SPANISH -> "Ubicación actual"
            com.expressiveaether.app.data.AppLanguage.FRENCH -> "Position actuelle"
            com.expressiveaether.app.data.AppLanguage.PORTUGUESE -> "Localização atual"
            com.expressiveaether.app.data.AppLanguage.RUSSIAN -> "Текущее местоположение"
            com.expressiveaether.app.data.AppLanguage.VIETNAMESE -> "Vị trí hiện tại"
        }

        val intentCityName = intent.getStringExtra("city_name")?.takeIf { it.isNotBlank() }
        cityNameState.value = intentCityName
            ?: decodedIntentCity?.name?.takeIf { it.isNotBlank() }
            ?: (if (hasHolder) RadarDataHolder.cityName.takeIf { it.isNotBlank() } else null)
            ?: fallbackCity.name.takeIf { it.isNotBlank() }
            ?: defaultCurrentLocation

        val intentHasCoords = intent.hasExtra("extra_lat") && intent.hasExtra("extra_lon")
        val intentLat = if (intentHasCoords) intent.getDoubleExtra("extra_lat", Double.NaN) else Double.NaN
        val intentLon = if (intentHasCoords) intent.getDoubleExtra("extra_lon", Double.NaN) else Double.NaN
        val (resolvedLat, resolvedLon) = when {
            isValidCoordinate(intentLat, intentLon) -> intentLat to intentLon
            decodedIntentCity != null -> decodedIntentCity.latitude to decodedIntentCity.longitude
            hasHolder && isValidCoordinate(RadarDataHolder.latitude, RadarDataHolder.longitude) ->
                RadarDataHolder.latitude to RadarDataHolder.longitude
            else -> fallbackCity.latitude to fallbackCity.longitude
        }
        latitudeState.value = resolvedLat
        longitudeState.value = resolvedLon

        val intentCountry = intent.getStringExtra("country")?.takeIf { it.isNotBlank() }
        countryState.value = intentCountry
            ?: decodedIntentCity?.country?.takeIf { it.isNotBlank() }
            ?: (if (hasHolder) RadarDataHolder.country else null)
            ?: fallbackCity.country
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.expressiveaether.app.util.LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.expressiveaether.app.util.LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        activeLayerIdState.value = intent.getStringExtra("initial_layer_id")

        val repo = WeatherRepository(context = applicationContext)
        val hasHolder = RadarDataHolder.city != null
        applyLocationFromIntent(intent, repo)
        val fallbackCity = (if (hasHolder) RadarDataHolder.city else null)
            ?: WeatherRepository.decodeCityJsonOrDefault(
                intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON),
                repo
            )
        val language = if (hasHolder) RadarDataHolder.language else repo.getLanguage()
        val weatherAdaptiveThemeEnabled = if (hasHolder) RadarDataHolder.weatherAdaptiveThemeEnabled else repo.isWeatherAdaptiveThemeEnabled()
        val themePreset = if (hasHolder) RadarDataHolder.themePreset else repo.getThemePreset()
        val themeMode = if (hasHolder) RadarDataHolder.themeMode else repo.getThemeMode()
        val accentColorMode = repo.getAccentColorMode()
        val isDay = if (hasHolder) RadarDataHolder.isDay else (repo.getMemoryCachedWeatherOrNull(fallbackCity)?.isDay ?: true)
        val showZoomBadge = if (hasHolder) RadarDataHolder.isRadarDebugZoomEnabled else repo.getRadarDebugZoomEnabled()
        val showAllJapanLayers = if (hasHolder) RadarDataHolder.showAllJapanRadarLayers else repo.getShowAllJapanRadarLayers()
        val isWindRadarEnabled = repo.getWindRadarEnabled()
        val isAqiMapEnabled = repo.getAqiMapEnabled()
        val weatherCondition = if (hasHolder) RadarDataHolder.weatherCondition else repo.getMemoryCachedWeatherOrNull(fallbackCity)?.condition

        // Expressive Aether: the Google Maps based radar stays blank without a
        // Maps API key, and our builds ship without one. For the standard radar
        // open (no explicit layer requested), use the keyless OSM + RainViewer
        // radar instead. Explicit layers (Japan nowcast, wind, AQI) keep the
        // original screen.
        if (activeLayerIdState.value == null) {
            val aetherRadarIntent = android.content.Intent(this, AetherRadarActivity::class.java).apply {
                putExtra(AetherRadarActivity.EXTRA_LAT, latitudeState.value)
                putExtra(AetherRadarActivity.EXTRA_LON, longitudeState.value)
                putExtra(AetherRadarActivity.EXTRA_NAME, cityNameState.value)
            }
            startActivity(aetherRadarIntent)
            finish()
            return
        }

        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val isDark = ThemeMode.resolveIsDark(
                themeMode = themeMode,
                isDay = isDay,
                isSystemDark = isSystemDark
            )
            val currentLayerId by activeLayerIdState
            val currentLat by latitudeState
            val currentLon by longitudeState
            val currentCityName by cityNameState
            val currentCountry by countryState

            ExpressiveWeatherTheme(
                darkTheme = isDark,
                dynamicColor = (themePreset == ThemePreset.SYSTEM),
                weatherCondition = weatherCondition,
                weatherAdaptiveColor = weatherAdaptiveThemeEnabled,
                themePreset = themePreset,
                accentColorMode = accentColorMode,
                language = language
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RadarDetailScreen(
                        latitude = currentLat,
                        longitude = currentLon,
                        cityName = currentCityName,
                        country = currentCountry,
                        showZoomBadge = showZoomBadge,
                        showAllJapanLayers = showAllJapanLayers,
                        isWindRadarEnabled = isWindRadarEnabled,
                        isAqiMapEnabled = isAqiMapEnabled,
                        onBackClick = { finish() },
                        initialLayerId = currentLayerId,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val repo = WeatherRepository(context = applicationContext)
        applyLocationFromIntent(intent, repo)
        val newLayerId = intent.getStringExtra("initial_layer_id")
        if (!newLayerId.isNullOrBlank()) {
            activeLayerIdState.value = newLayerId
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            RadarDataHolder.clear()
        }
    }
}
