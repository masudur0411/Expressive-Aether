package com.expressiveaether.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.expressiveaether.app.MainActivity
import com.expressiveaether.app.R
import kotlin.math.roundToInt

/**
 * User-configurable personal weather trigger thresholds (offline, evaluated locally
 * on every background/foreground weather refresh without any server).
 */
data class PersonalAlertConfig(
    val enabled: Boolean = false,
    val aqiThreshold: Int = DEFAULT_AQI_THRESHOLD,
    val uvThreshold: Int = DEFAULT_UV_THRESHOLD,
    val windGustKmhThreshold: Int = DEFAULT_WIND_GUST_KMH_THRESHOLD,
    val highTempCThreshold: Int = DEFAULT_HIGH_TEMP_C_THRESHOLD
) {
    companion object {
        const val DEFAULT_AQI_THRESHOLD = 150
        const val DEFAULT_UV_THRESHOLD = 7
        const val DEFAULT_WIND_GUST_KMH_THRESHOLD = 45
        const val DEFAULT_HIGH_TEMP_C_THRESHOLD = 40
    }
}

enum class PersonalAlertRuleType(val id: String, val notificationId: Int) {
    AQI("aqi", 9301),
    UV("uv", 9302),
    WIND_GUST("wind_gust", 9303),
    HIGH_TEMP("high_temp", 9304)
}

data class PersonalAlertMatch(
    val type: PersonalAlertRuleType,
    val title: String,
    val message: String
)

object PersonalAlertEvaluator {
    fun evaluate(
        weather: WeatherData,
        config: PersonalAlertConfig,
        unit: TemperatureUnit = TemperatureUnit.CELSIUS
    ): List<PersonalAlertMatch> {
        if (!config.enabled) return emptyList()
        val matches = mutableListOf<PersonalAlertMatch>()

        val aqi = weather.airQuality.aqi
        if (weather.airQuality.isAvailable && config.aqiThreshold > 0 && aqi > config.aqiThreshold) {
            matches += PersonalAlertMatch(
                type = PersonalAlertRuleType.AQI,
                title = "High Air Pollution Alert (AQI $aqi)",
                message = "AQI reached $aqi (your limit: ${config.aqiThreshold}). Consider wearing a mask outdoors."
            )
        }

        val currentUv = weather.uvIndex
        if (config.uvThreshold > 0 && currentUv >= config.uvThreshold) {
            matches += PersonalAlertMatch(
                type = PersonalAlertRuleType.UV,
                title = "High UV Alert (UV $currentUv)",
                message = "UV index is $currentUv (your limit: ${config.uvThreshold}). Use sun protection."
            )
        }

        val gustKmh = weather.windGustsKmH.roundToInt()
        if (config.windGustKmhThreshold > 0 && gustKmh >= config.windGustKmhThreshold) {
            matches += PersonalAlertMatch(
                type = PersonalAlertRuleType.WIND_GUST,
                title = "Strong Wind Gusts ($gustKmh km/h)",
                message = "Wind gusts reached $gustKmh km/h (your limit: ${config.windGustKmhThreshold} km/h)."
            )
        }

        if (config.highTempCThreshold > 0 && weather.currentTempC >= config.highTempCThreshold) {
            val displayTemp = unit.convert(weather.currentTempC)
            val displayLimit = unit.convert(config.highTempCThreshold)
            matches += PersonalAlertMatch(
                type = PersonalAlertRuleType.HIGH_TEMP,
                title = "Heat Alert ($displayTemp${unit.symbol})",
                message = "Temperature reached $displayTemp${unit.symbol} (your limit: $displayLimit${unit.symbol}). Stay hydrated."
            )
        }

        return matches
    }
}

object PersonalAlertNotifier {
    private const val TAG = "PersonalAlertNotifier"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val CHANNEL_ID = "personal_weather_triggers"
    private const val COOLDOWN_MS = 6L * 60L * 60L * 1000L

    private const val KEY_ENABLED = "personal_alerts_enabled"
    private const val KEY_AQI = "personal_alert_aqi_threshold"
    private const val KEY_UV = "personal_alert_uv_threshold"
    private const val KEY_WIND = "personal_alert_wind_gust_threshold"
    private const val KEY_TEMP = "personal_alert_high_temp_c_threshold"
    private const val KEY_LAST_PREFIX = "personal_alert_last_sent_"

    fun getConfig(context: Context): PersonalAlertConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PersonalAlertConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            aqiThreshold = prefs.getInt(KEY_AQI, PersonalAlertConfig.DEFAULT_AQI_THRESHOLD),
            uvThreshold = prefs.getInt(KEY_UV, PersonalAlertConfig.DEFAULT_UV_THRESHOLD),
            windGustKmhThreshold = prefs.getInt(KEY_WIND, PersonalAlertConfig.DEFAULT_WIND_GUST_KMH_THRESHOLD),
            highTempCThreshold = prefs.getInt(KEY_TEMP, PersonalAlertConfig.DEFAULT_HIGH_TEMP_C_THRESHOLD)
        )
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun updateThresholds(
        context: Context,
        aqiThreshold: Int,
        uvThreshold: Int,
        windGustKmhThreshold: Int,
        highTempCThreshold: Int
    ) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_AQI, aqiThreshold.coerceIn(50, 500))
            .putInt(KEY_UV, uvThreshold.coerceIn(1, 15))
            .putInt(KEY_WIND, windGustKmhThreshold.coerceIn(20, 150))
            .putInt(KEY_TEMP, highTempCThreshold.coerceIn(25, 55))
            .apply()
    }

    fun checkAndNotify(
        context: Context,
        city: City,
        weather: WeatherData,
        unit: TemperatureUnit = TemperatureUnit.CELSIUS
    ) {
        val appCtx = context.applicationContext
        val config = getConfig(appCtx)
        if (!config.enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val matches = PersonalAlertEvaluator.evaluate(weather, config, unit)
        if (matches.isEmpty()) return

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val nm = appCtx.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Personal Weather Triggers",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val cityLabel = city.nameEn.ifBlank { city.name }
        val openIntent = PendingIntent.getActivity(
            appCtx,
            9300,
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (match in matches) {
            val key = "$KEY_LAST_PREFIX${match.type.id}"
            val lastSent = prefs.getLong(key, 0L)
            if (now - lastSent < COOLDOWN_MS) continue

            val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_fluent_weather_sunny_high_24)
                .setContentTitle("$cityLabel • ${match.title}")
                .setContentText(match.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(match.message))
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()

            try {
                nm.notify(match.type.notificationId, notification)
                prefs.edit().putLong(key, now).apply()
            } catch (e: SecurityException) {
                Log.w(TAG, "Notification permission denied: ${e.message}")
            }
        }
    }
}
