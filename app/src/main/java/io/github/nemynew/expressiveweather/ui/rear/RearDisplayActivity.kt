package io.github.nemynew.expressiveweather.ui.rear

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.nemynew.expressiveweather.data.LocalAppLanguage
import io.github.nemynew.expressiveweather.data.LocalAppStrings
import io.github.nemynew.expressiveweather.data.RearDisplayPreferences
import io.github.nemynew.expressiveweather.data.WeatherRepository
import io.github.nemynew.expressiveweather.data.local.WeatherDatabase
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.util.LocaleUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 背面ディスプレイ専用 Activity（Xiaomi 18 Pro Max / 17 Pro 妙享背屏・MIX Flip・
 * Galaxy Z Flip・Pixel Fold・外部プレゼンテーションディスプレイ対応）。
 *
 * - Manifest にて `miui.rear.policy = 1`・`showWhenLocked = true`・`resizeableActivity = true` を宣言
 * - フルスクリーン没入表示＆カットアウト領域描画対応
 * - 15分ごとの自動リフレッシュ＆即時キャッシュ表示
 */
class RearDisplayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TARGET_DISPLAY_ID = "extra_target_display_id"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()

        val db = WeatherDatabase.getInstance(applicationContext)
        val repo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = applicationContext
        )
        val initialConfig = RearDisplayPreferences.load(applicationContext)
        if (initialConfig.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val city = repo.getLastSelectedCity()
        val initialWeather = repo.getMemoryCachedWeatherOrNull(city)
        val language = repo.getLanguage()
        val tempUnit = repo.getTemperatureUnit()
        val windUnit = repo.getWindSpeedUnit()

        setContent {
            val scope = rememberCoroutineScope()
            val config by RearDisplayPreferences.configFlow.collectAsState()
            val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
            val isFrostedGlassEnabled = remember(settingsVersion) { repo.getFrostedGlassEnabled() }
            val frostedGlassOpacity = remember(settingsVersion) { repo.getFrostedGlassOpacity() }
            val themeMode = remember(settingsVersion) { repo.getThemeMode() }
            val themePreset = remember(settingsVersion) { repo.getThemePreset() }
            val accentColorMode = remember(settingsVersion) { repo.getAccentColorMode() }
            var weatherData by remember { mutableStateOf(initialWeather) }
            val isSystemDark = isSystemInDarkTheme()
            val isDark = ThemeMode.resolveIsDark(
                themeMode = themeMode,
                isDay = weatherData?.isDay ?: true,
                isSystemDark = isSystemDark
            )

            LaunchedEffect(config.keepScreenOn) {
                if (config.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(city) {
                if (weatherData == null) {
                    weatherData = repo.getCachedWeatherOrNull(city)
                }
                while (true) {
                    try {
                        weatherData = repo.getWeatherData(city)
                    } catch (_: Exception) {
                        // Keep cached weather on offline error
                    }
                    delay(15 * 60 * 1000L)
                }
            }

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
                    RearDisplayScreen(
                        weather = weatherData,
                        language = language,
                        temperatureUnit = tempUnit,
                        windSpeedUnit = windUnit,
                        config = config,
                        isFrostedGlassEnabled = isFrostedGlassEnabled,
                        themePreset = themePreset,
                        onRefresh = {
                            scope.launch {
                                try {
                                    weatherData = repo.getWeatherData(city)
                                } catch (_: Exception) {
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
