package com.expressiveaether.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.expressiveaether.app.MainActivity
import com.expressiveaether.app.R
import com.expressiveaether.app.data.local.WeatherDatabase
import kotlinx.coroutines.CancellationException
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Expressive Aether — Morning Briefing.
 *
 * A daily WorkManager chain: [MorningBriefingScheduler] enqueues a
 * one-time job for the next occurrence of the user-chosen time; the
 * worker posts the briefing and re-enqueues itself for the following
 * day, so the chain survives reboots (WorkManager persists pending
 * work) without any periodic-work drift. When the briefing cannot be
 * built (no data, notifications off), the day is skipped silently —
 * an empty or error notification is never posted.
 */

/** Milliseconds from [nowMillis] until the next local [timeMinutes]-of-day. */
internal fun computeBriefingDelayMillis(
    nowMillis: Long,
    timeMinutes: Int,
    zone: TimeZone = TimeZone.getDefault()
): Long {
    val clamped = timeMinutes.coerceIn(0, 1439)
    val target = Calendar.getInstance(zone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, clamped / 60)
        set(Calendar.MINUTE, clamped % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (target.timeInMillis <= nowMillis) {
        target.add(Calendar.DAY_OF_YEAR, 1)
    }
    return target.timeInMillis - nowMillis
}

/** Pure text assembly for the briefing notification (unit-testable). */
internal object MorningBriefingText {
    fun title(cityName: String): String = "🌤️ Morning Briefing — $cityName"

    fun bodyLines(
        conditionName: String,
        currentTemp: Int,
        feelsLike: Int,
        high: Int,
        low: Int,
        rainChancePct: Int,
        unitSymbol: String,
        alertHeadline: String?,
        savedCitySummary: String? = null
    ): List<String> {
        val lines = mutableListOf<String>()
        lines += "$conditionName, $currentTemp$unitSymbol (feels like $feelsLike$unitSymbol)"
        lines += "Today: H $high$unitSymbol / L $low$unitSymbol"
        lines += "Rain chance: $rainChancePct%"
        if (!alertHeadline.isNullOrBlank()) {
            lines += "⚠️ $alertHeadline"
        }
        if (!savedCitySummary.isNullOrBlank()) {
            lines += savedCitySummary
        }
        return lines
    }
}

object MorningBriefingScheduler {
    const val UNIQUE_WORK_NAME = "com.expressiveaether.app.work.MORNING_BRIEFING"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_ENABLED = "morning_briefing_enabled"
    private const val KEY_TIME_MINUTES = "morning_briefing_time_minutes"
    const val DEFAULT_TIME_MINUTES = 7 * 60

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun timeMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_TIME_MINUTES, DEFAULT_TIME_MINUTES).coerceIn(0, 1439)

    /** Re-aligns the daily chain with the current settings (or cancels it). */
    fun reschedule(context: Context) {
        if (isEnabled(context)) scheduleNext(context) else cancel(context)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun scheduleNext(context: Context) {
        val appCtx = context.applicationContext
        if (!isEnabled(appCtx)) {
            cancel(appCtx)
            return
        }
        val delay = computeBriefingDelayMillis(System.currentTimeMillis(), timeMinutes(appCtx))
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<MorningBriefingWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                BackgroundSchedulePolicy.WORKER_BACKOFF_INITIAL_SECONDS,
                TimeUnit.SECONDS
            )
            .build()
        WorkManager.getInstance(appCtx).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
        Log.d(TAG, "Morning briefing scheduled in ${delay / 1000}s")
    }

    private const val TAG = "MorningBriefing"
}

class MorningBriefingWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val appCtx = applicationContext
        try {
            if (MorningBriefingScheduler.isEnabled(appCtx)) {
                postBriefingIfPossible(appCtx)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Never let a failed briefing break the daily chain.
            Log.w(TAG, "Morning briefing failed, skipping today: ${e.message}")
        } finally {
            // Chain to tomorrow regardless of today's outcome.
            try {
                MorningBriefingScheduler.scheduleNext(appCtx)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to schedule next morning briefing: ${e.message}")
            }
        }
        return Result.success()
    }

    private suspend fun postBriefingIfPossible(context: Context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Log.d(TAG, "Notifications disabled; skipping morning briefing")
            return
        }
        val db = WeatherDatabase.getInstance(context)
        val repo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = context
        )
        val city = repo.resolveFallbackCurrentCityOrNull() ?: repo.defaultCity
        val weather = try {
            repo.refresh(city)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Morning briefing weather fetch failed: ${e.message}")
            return
        }

        val alertHeadline = if (SachetAlertRepository.isIndia(city)) {
            val alerts = SachetAlertRepository.fetchAlertsForCity(city)
            alerts.maxByOrNull { severityRank(it.severity) }?.headline
        } else {
            null
        }

        val unit = repo.getTemperatureUnit()
        val cityName = city.nameEn.ifBlank { city.name }
        val savedCitySummary = try {
            val primaryKey = com.expressiveaether.app.data.local.LocationKeyNormalizer.normalize(city.latitude, city.longitude)
            val otherCities = db.savedCityDao().getAllSavedCitiesOnce()
                .map { it.toCity() }
                .filter { com.expressiveaether.app.data.local.LocationKeyNormalizer.normalize(it.latitude, it.longitude) != primaryKey }
            val other = otherCities.firstOrNull()
            val otherWeather = other?.let { repo.getCachedWeatherOrNull(it) }
            if (other != null && otherWeather != null) {
                val otherName = other.nameEn.ifBlank { other.name }
                val otherTemp = unit.convert(otherWeather.currentTempC)
                val diff = otherTemp - unit.convert(weather.currentTempC)
                val diffText = when {
                    diff >= 3 -> " (+$diff${unit.symbol} warmer)"
                    diff <= -3 -> " ($diff${unit.symbol} cooler)"
                    else -> ""
                }
                "📍 $otherName: $otherTemp${unit.symbol} (${otherWeather.conditionName.ifBlank { otherWeather.condition.label }})$diffText"
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        val lines = MorningBriefingText.bodyLines(
            conditionName = weather.conditionName.ifBlank { weather.condition.label },
            currentTemp = unit.convert(weather.currentTempC),
            feelsLike = unit.convert(weather.feelsLikeC),
            high = unit.convert(weather.maxTempC),
            low = unit.convert(weather.minTempC),
            rainChancePct = weather.precipitationProbabilityMax.coerceIn(0, 100),
            unitSymbol = unit.symbol,
            alertHeadline = alertHeadline,
            savedCitySummary = savedCitySummary
        )
        val body = lines.joinToString("\n")

        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Morning Briefing",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val openIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fluent_weather_rain_24)
            .setContentTitle(MorningBriefingText.title(cityName))
            .setContentText(lines.firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
        Log.d(TAG, "Morning briefing posted for $cityName")
    }

    private fun severityRank(severity: AlertSeverity): Int = when (severity) {
        AlertSeverity.EXTREME -> 4
        AlertSeverity.SEVERE -> 3
        AlertSeverity.MODERATE -> 2
        AlertSeverity.MINOR -> 1
        AlertSeverity.UNKNOWN -> 0
    }

    companion object {
        private const val TAG = "MorningBriefing"
        private const val CHANNEL_ID = "morning_briefing_channel"
        private const val NOTIFICATION_ID = 9701
    }
}
