package io.github.nemynew.expressiveweather.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.nemynew.expressiveweather.data.LocalAppLanguage
import io.github.nemynew.expressiveweather.data.LocalAppStrings
import io.github.nemynew.expressiveweather.data.MoonPhaseSimulator
import io.github.nemynew.expressiveweather.data.WeatherRepository
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.util.LocaleUtils

/**
 * アプリ情報専用の独立した Activity。
 * ネイティブな新画面として起動され、Android OS 標準の遷移アニメーションおよび
 * Android 14/15/16 の予測型戻る（Predictive Back）ジェスチャーアニメーションに完全対応する。
 */
class AppInfoActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        val weatherRepo = WeatherRepository(context = applicationContext)
        val initialThemeMode = weatherRepo.getThemeMode()
        val initialThemePreset = weatherRepo.getThemePreset()
        val initialAccentColorMode = weatherRepo.getAccentColorMode()
        val initialFrostedOpacity = weatherRepo.getFrostedGlassOpacity()
        val initialLang = weatherRepo.getLanguage()
        val initialWeather = SettingsDataHolder.weatherData
            ?: weatherRepo.getMemoryCachedWeatherOrNull(weatherRepo.getLastSelectedCity())

        val prefs = applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)

        val packageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
        } catch (_: Exception) {
            null
        }
        val versionName = packageInfo?.versionName ?: "0.2.0"
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo?.longVersionCode?.toString() ?: "1"
        } else {
            @Suppress("DEPRECATION")
            packageInfo?.versionCode?.toString() ?: "1"
        }
        val appIconBitmap: ImageBitmap? = try {
            val drawable = packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 144
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 144
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (_: Exception) {
            null
        }

        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val isDark = ThemeMode.resolveIsDark(
                themeMode = initialThemeMode,
                isDay = initialWeather?.isDay ?: true,
                isSystemDark = isSystemDark
            )
            var isDebugUnlocked by remember {
                mutableStateOf(prefs.getBoolean("debug_settings_unlocked", false))
            }

            ExpressiveWeatherTheme(
                darkTheme = isDark,
                weatherCondition = if (initialThemePreset == ThemePreset.WEATHER) {
                    initialWeather?.condition
                } else null,
                weatherAdaptiveColor = initialThemePreset == ThemePreset.WEATHER,
                themePreset = initialThemePreset,
                accentColorMode = initialAccentColorMode,
                frostedGlassOpacity = initialFrostedOpacity,
                language = initialLang
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides initialLang,
                    LocalAppStrings provides initialLang.strings
                ) {
                    AppInfoScreen(
                        versionName = versionName,
                        versionCode = versionCode,
                        appIconBitmap = appIconBitmap,
                        language = initialLang,
                        isDebugUnlocked = isDebugUnlocked,
                        onUnlockDebug = {
                            isDebugUnlocked = true
                            prefs.edit().putBoolean("debug_settings_unlocked", true).apply()
                        },
                        onLockDebug = {
                            isDebugUnlocked = false
                            MoonPhaseSimulator.clear(applicationContext)
                            prefs.edit().putBoolean("debug_settings_unlocked", false).apply()
                        },
                        onBack = { finish() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
