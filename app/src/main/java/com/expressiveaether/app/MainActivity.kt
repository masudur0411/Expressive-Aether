package com.expressiveaether.app

import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.RearDisplayPreferences
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.WeatherJsonSerializer
import com.expressiveaether.app.data.WeatherRepository
import com.expressiveaether.app.data.local.WeatherDatabase
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.ui.rear.RearDisplayController
import com.expressiveaether.app.ui.rear.RearDisplayScreen
import com.expressiveaether.app.ui.widget.WeatherWidgetUpdater
import com.expressiveaether.app.util.LocaleUtils
import kotlinx.coroutines.launch

data class WidgetLaunchRequest(
  val eventId: Long,
  val selectCurrentLocation: Boolean,
  val pinnedCity: City?
)

class MainActivity : ComponentActivity() {
  private val currentLanguageState = mutableStateOf(AppLanguage.JAPANESE)
  private val widgetLaunchState = mutableStateOf<WidgetLaunchRequest?>(null)
  private var nextWidgetEventId: Long = 1L

  override fun attachBaseContext(newBase: android.content.Context) {
    super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    LocaleUtils.applyLocaleToActivity(this)
    val appLang = LocaleUtils.getSavedLanguage(this)
    currentLanguageState.value = appLang

    // 全国の市区町村・気象庁コード辞書を起動時にロード
    com.expressiveaether.app.data.JmaMunicipalityResolver.init(applicationContext)
    // 通常天気および警報のバックグラウンド更新マネージャーを起動
    com.expressiveaether.app.data.WeatherBackgroundUpdateManager.init(applicationContext)
    com.expressiveaether.app.data.KikikuruBackgroundMonitor.getInstance(applicationContext)

    enableEdgeToEdge()
    RearDisplayPreferences.load(applicationContext)
    if (savedInstanceState == null) {
      handleWidgetIntent(intent)
    }
    setContent {
      val activeLanguage by currentLanguageState
      val widgetLaunch by widgetLaunchState
      val rearConfig by RearDisplayPreferences.configFlow.collectAsState()
      val config = LocalConfiguration.current
      val currentDisplayId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display?.displayId ?: Display.DEFAULT_DISPLAY
      } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay?.displayId ?: Display.DEFAULT_DISPLAY
      }
      val shouldShowCompactRearUi = rearConfig.autoCompactOnRearDisplay &&
        RearDisplayController.isCompactRearWindow(
          displayId = currentDisplayId,
          widthDp = config.screenWidthDp,
          heightDp = config.screenHeightDp
        )

      ExpressiveWeatherTheme(language = activeLanguage) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          if (shouldShowCompactRearUi) {
            val scope = rememberCoroutineScope()
            val repo = remember {
              val db = WeatherDatabase.getInstance(applicationContext)
              WeatherRepository(
                weatherDao = db.weatherDao(),
                savedCityDao = db.savedCityDao(),
                context = applicationContext
              )
            }
            val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
            val isFrostedGlassEnabled = remember(settingsVersion) { repo.getFrostedGlassEnabled() }
            val frostedGlassOpacity = remember(settingsVersion) { repo.getFrostedGlassOpacity() }
            val themeMode = remember(settingsVersion) { repo.getThemeMode() }
            val themePreset = remember(settingsVersion) { repo.getThemePreset() }
            val accentColorMode = remember(settingsVersion) { repo.getAccentColorMode() }
            var rearWeather by remember {
              mutableStateOf<WeatherData?>(repo.getMemoryCachedWeatherOrNull(repo.getLastSelectedCity()))
            }
            val isSystemDark = isSystemInDarkTheme()
            val isDark = com.expressiveaether.app.theme.ThemeMode.resolveIsDark(
              themeMode = themeMode,
              isDay = rearWeather?.isDay ?: true,
              isSystemDark = isSystemDark
            )
            val refreshRearWeather: () -> Unit = {
              scope.launch {
                val city = repo.getLastSelectedCity()
                if (rearWeather == null) {
                  rearWeather = repo.getCachedWeatherOrNull(city)
                }
                try {
                  rearWeather = repo.getWeatherData(city)
                } catch (_: Exception) {
                }
              }
            }
            LaunchedEffect(Unit) { refreshRearWeather() }
            ExpressiveWeatherTheme(
              darkTheme = isDark,
              weatherCondition = rearWeather?.condition,
              weatherAdaptiveColor = themePreset == com.expressiveaether.app.theme.ThemePreset.WEATHER,
              themePreset = themePreset,
              accentColorMode = accentColorMode,
              frostedGlassOpacity = frostedGlassOpacity,
              language = activeLanguage
            ) {
              RearDisplayScreen(
                weather = rearWeather,
                language = activeLanguage,
                temperatureUnit = repo.getTemperatureUnit(),
                windSpeedUnit = repo.getWindSpeedUnit(),
                config = rearConfig,
                isFrostedGlassEnabled = isFrostedGlassEnabled,
                themePreset = themePreset,
                onRefresh = refreshRearWeather,
                modifier = Modifier.fillMaxSize()
              )
            }
          } else {
            MainNavigation(
              widgetLaunchRequest = widgetLaunch,
              onWidgetLaunchHandled = { handledId ->
                if (widgetLaunchState.value?.eventId == handledId) {
                  widgetLaunchState.value = null
                }
              }
            )
          }
        }
      }
    }

    if (savedInstanceState == null && BuildConfig.DEBUG) {
      handleTestIntent(intent)
    }
  }

  override fun onResume() {
    super.onResume()
    val savedLang = LocaleUtils.getSavedLanguage(this)
    if (currentLanguageState.value != savedLang) {
      currentLanguageState.value = savedLang
      LocaleUtils.applyLocaleToActivity(this)
    }
    com.expressiveaether.app.data.WeatherBackgroundUpdateManager.getInstance(applicationContext).onAppForegrounded()
    com.expressiveaether.app.data.KikikuruBackgroundMonitor.getInstance(applicationContext).onAppForegrounded()
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleWidgetIntent(intent)
    if (BuildConfig.DEBUG) {
      handleTestIntent(intent)
    }
  }

  private fun handleWidgetIntent(intent: android.content.Intent?) {
    if (intent == null) return
    val hasWidgetSelectCurrent = intent.hasExtra(WeatherWidgetUpdater.EXTRA_WIDGET_SELECT_CURRENT)
    val cityJson = intent.getStringExtra(WeatherRepository.EXTRA_CITY_JSON)
    if (!hasWidgetSelectCurrent && cityJson.isNullOrBlank()) return

    val selectCurrent = intent.getBooleanExtra(WeatherWidgetUpdater.EXTRA_WIDGET_SELECT_CURRENT, false)
    val pinnedCity = if (!selectCurrent && !cityJson.isNullOrBlank()) {
      try {
        WeatherJsonSerializer.json.decodeFromString<City>(cityJson).takeIf { city ->
          city.latitude.isFinite() &&
            city.longitude.isFinite() &&
            city.latitude in -90.0..90.0 &&
            city.longitude in -180.0..180.0
        }
      } catch (_: Exception) {
        null
      }
    } else null

    if (selectCurrent || pinnedCity != null) {
      widgetLaunchState.value = WidgetLaunchRequest(
        eventId = nextWidgetEventId++,
        selectCurrentLocation = selectCurrent,
        pinnedCity = pinnedCity
      )
    }
  }

  private fun handleTestIntent(intent: android.content.Intent?) {
    if (!BuildConfig.DEBUG || intent == null) return
    if (intent.getBooleanExtra("trigger_test_alert", false)) {
      val levelInt = intent.getIntExtra("alert_level", 4)
      val level = com.expressiveaether.app.data.AlertLevel.fromLevel(levelInt)
      com.expressiveaether.app.data.KikikuruNotificationManager.sendTestNotification(this, level)
    }
    if (intent.getBooleanExtra("open_radar", false)) {
      startActivity(android.content.Intent(this, com.expressiveaether.app.ui.screens.RadarDetailActivity::class.java))
    }
    if (intent.getBooleanExtra("open_settings", false)) {
      val section = intent.getStringExtra("settings_section") ?: com.expressiveaether.app.ui.screens.SettingsDataHolder.SECTION_ALL
      val settingsIntent = android.content.Intent(this, com.expressiveaether.app.ui.screens.SettingsActivity::class.java).apply {
        putExtra("initial_section", section)
      }
      startActivity(settingsIntent)
    }
    if (intent.getBooleanExtra("open_setup", false)) {
      startActivity(android.content.Intent(this, com.expressiveaether.app.ui.screens.SetupActivity::class.java))
    }
    if (intent.getBooleanExtra("open_rear_settings", false)) {
      startActivity(android.content.Intent(this, com.expressiveaether.app.ui.rear.RearDisplaySettingsActivity::class.java))
    }
    if (intent.hasExtra("test_rain_status")) {
      val statusName = intent.getStringExtra("test_rain_status")
      val status = if (statusName.isNullOrBlank() || statusName == "CLEAR" || statusName == "null") {
        null
      } else {
        com.expressiveaether.app.data.RainStatus.entries.firstOrNull { it.name == statusName }
      }
      val mock = if (status != null) com.expressiveaether.app.data.PrecipitationAnalyzer.createMock(status) else null
      com.expressiveaether.app.ui.main.MainScreenViewModel.staticNowcastOverride.value = mock
      if (mock != null && (mock.status == com.expressiveaether.app.data.RainStatus.RAIN_APPROACHING || mock.status == com.expressiveaether.app.data.RainStatus.RAINING)) {
        com.expressiveaether.app.data.PrecipitationLiveNotificationManager.sendTestNotification(this, mock.status)
      } else {
        com.expressiveaether.app.data.PrecipitationLiveNotificationManager.cancel(this)
      }
    }
    if (intent.hasExtra("test_nws_alert")) {
      val enabled = intent.getBooleanExtra("test_nws_alert", false)
      val alerts = if (enabled) com.expressiveaether.app.data.NwsAlertRepository.createSampleAlerts() else null
      com.expressiveaether.app.ui.main.MainScreenViewModel.staticGlobalAlertsOverride.value = alerts
    }
    if (intent.hasExtra("test_gdacs_alert")) {
      val enabled = intent.getBooleanExtra("test_gdacs_alert", false)
      val alerts = if (enabled) com.expressiveaether.app.data.GdacsAlertRepository.createSampleAlerts() else null
      com.expressiveaether.app.ui.main.MainScreenViewModel.staticGlobalAlertsOverride.value = alerts
    }
  }
}
