package io.github.nemynew.expressiveweather.ui.dream

import android.content.Context
import android.os.Build
import android.service.dreams.DreamService
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.nemynew.expressiveweather.data.City
import io.github.nemynew.expressiveweather.data.DreamDisplayStyle
import io.github.nemynew.expressiveweather.data.DreamPreferences
import io.github.nemynew.expressiveweather.data.LocalAppLanguage
import io.github.nemynew.expressiveweather.data.LocalAppStrings
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WeatherRepository
import io.github.nemynew.expressiveweather.data.local.WeatherDatabase
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.util.LocaleUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Android DayDream（スクリーンセーバー / 充電スタンド / Pixel Tablet ハブモード）サービス。
 *
 * - DreamService 上で Jetpack Compose・Haze・WeatherAtmosphereCanvas を安全に動かすため
 *   LifecycleOwner / SavedStateRegistryOwner / ViewModelStoreOwner を明示的に統合
 * - メイン画面と完全同一の空色・大気ぼかし・フロストガラス表現を提供
 * - 30分ごとの自動天気更新、複数都市ローテーション、夜間減光・OLED焼き付き防止に対応
 */
class WeatherDreamService :
    DreamService(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        val initialConfig = DreamPreferences.load(applicationContext)
        isInteractive = initialConfig.interactiveMode
        isFullscreen = true
        isScreenBright = initialConfig.style != DreamDisplayStyle.NIGHT_DIM

        window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                attributes = attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                attributes = attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            // ComposeView 描画前に ViewTree オーナー群を必ずアタッチ
            decorView.setViewTreeLifecycleOwner(this@WeatherDreamService)
            decorView.setViewTreeSavedStateRegistryOwner(this@WeatherDreamService)
            decorView.setViewTreeViewModelStoreOwner(this@WeatherDreamService)
        }
        hideSystemBarsImmersive()
        window?.decorView?.post { hideSystemBarsImmersive() }

        val db = WeatherDatabase.getInstance(applicationContext)
        val repo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = applicationContext
        )
        val initialCity = repo.getLastSelectedCity()
        val initialWeather = repo.getMemoryCachedWeatherOrNull(initialCity)
        val language = repo.getLanguage()
        val tempUnit = repo.getTemperatureUnit()
        val windUnit = repo.getWindSpeedUnit()

        val composeView = ComposeView(this).apply {
            setContent {
                val scope = rememberCoroutineScope()
                val config by DreamPreferences.configFlow.collectAsState()
                val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
                val isFrostedGlassEnabled = remember(settingsVersion) { repo.getFrostedGlassEnabled() }
                val frostedGlassOpacity = remember(settingsVersion) { repo.getFrostedGlassOpacity() }
                val themeMode = remember(settingsVersion) { repo.getThemeMode() }
                val themePreset = remember(settingsVersion) { repo.getThemePreset() }
                val accentColorMode = remember(settingsVersion) { repo.getAccentColorMode() }
                val bentoCardOrder = remember(settingsVersion) { repo.getBentoCardOrder() }
                val hiddenBentoCards = remember(settingsVersion) { repo.getHiddenBentoCards() }

                val savedCities by repo.getSavedCitiesStream().collectAsState(initial = emptyList())
                val cityQueue: List<City> = remember(savedCities, initialCity) {
                    val merged = buildList {
                        add(initialCity)
                        savedCities.forEach { c ->
                            if (none { it.id == c.id }) add(c)
                        }
                    }
                    merged
                }

                var currentCityIndex by remember { mutableIntStateOf(0) }
                val activeCity = cityQueue.getOrElse(currentCityIndex % cityQueue.size.coerceAtLeast(1)) { initialCity }
                var weatherData by remember { mutableStateOf<WeatherData?>(initialWeather) }

                // 夜間ディムモードの画面輝度制御
                LaunchedEffect(config.style, weatherData?.isDay) {
                    val isNight = weatherData?.isDay == false
                    isScreenBright = !(config.style == DreamDisplayStyle.NIGHT_DIM && isNight)
                }

                // 複数都市自動ローテーション（30秒ごと）
                LaunchedEffect(config.rotateSavedCities, cityQueue.size) {
                    if (!config.rotateSavedCities || cityQueue.size <= 1) return@LaunchedEffect
                    while (true) {
                        delay(30_000L)
                        currentCityIndex = (currentCityIndex + 1) % cityQueue.size
                    }
                }

                // 都市切替＆30分ごとの自動リフレッシュ
                LaunchedEffect(activeCity.id) {
                    val memCached = repo.getMemoryCachedWeatherOrNull(activeCity)
                    if (memCached != null) {
                        weatherData = memCached
                    } else {
                        val dbCached = repo.getCachedWeatherOrNull(activeCity)
                        if (dbCached != null) weatherData = dbCached
                    }
                    while (true) {
                        try {
                            weatherData = repo.getWeatherData(activeCity)
                        } catch (_: Exception) {
                            // オフライン時はキャッシュ維持
                        }
                        delay(30 * 60 * 1000L)
                    }
                }

                val isSystemDark = isSystemInDarkTheme()
                val isDark = ThemeMode.resolveIsDark(
                    themeMode = themeMode,
                    isDay = weatherData?.isDay ?: true,
                    isSystemDark = isSystemDark
                )

                ExpressiveWeatherTheme(
                    darkTheme = isDark,
                    weatherCondition = weatherData?.condition,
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
                        WeatherDreamScreen(
                            weather = weatherData,
                            language = language,
                            temperatureUnit = tempUnit,
                            windSpeedUnit = windUnit,
                            config = config,
                            isFrostedGlassEnabled = isFrostedGlassEnabled,
                            themePreset = themePreset,
                            bentoCardOrder = bentoCardOrder,
                            hiddenBentoCards = hiddenBentoCards,
                            isColorfulShapesEnabled = accentColorMode.isColorful,
                            canSwitchCity = cityQueue.size > 1,
                            onNextCity = {
                                if (cityQueue.size > 1) {
                                    currentCityIndex = (currentCityIndex + 1) % cityQueue.size
                                }
                            },
                            onRefresh = {
                                scope.launch {
                                    try {
                                        weatherData = repo.getWeatherData(activeCity)
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                            onExitDream = { finish() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        setContentView(composeView)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        hideSystemBarsImmersive()
        window?.decorView?.post { hideSystemBarsImmersive() }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    private fun hideSystemBarsImmersive() {
        val w = window ?: return
        try {
            WindowCompat.setDecorFitsSystemWindows(w, false)
            WindowCompat.getInsetsController(w, w.decorView).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        } catch (_: Exception) {
        }
    }

    override fun onDreamingStopped() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDetachedFromWindow()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }
}
