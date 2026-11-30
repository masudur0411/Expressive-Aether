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
import com.expressiveaether.app.MainActivity
import com.expressiveaether.app.R

/**
 * Expressive Aether: background SACHET (IMD/NDMA) alert watcher.
 *
 * Called from the existing WorkManager background weather update, so it
 * runs even while the app is closed. When a NEW orange/red alert appears
 * for the current city, it posts a notification. Already-notified alert
 * ids are remembered (and pruned once an alert expires) so the same
 * alert never buzzes twice.
 */
object SachetAlertNotifier {
    private const val TAG = "SachetAlertNotifier"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_ENABLED = "sachet_alerts_enabled"
    private const val KEY_NOTIFIED_IDS = "sachet_notified_ids"
    private const val CHANNEL_ID = "sachet_alerts_channel"
    private const val MAX_NOTIFICATIONS_PER_CHECK = 3

    suspend fun checkAndNotify(context: Context, city: City) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return
        if (!SachetAlertRepository.isIndia(city)) return

        val alerts = SachetAlertRepository.fetchAlertsForCity(city, forceFresh = true)
        val severe = alerts.filter {
            it.severity == AlertSeverity.SEVERE || it.severity == AlertSeverity.EXTREME
        }

        val activeIds = alerts.map { it.id }.toSet()
        val previouslyNotified = prefs.getStringSet(KEY_NOTIFIED_IDS, emptySet()) ?: emptySet()
        // Keep only ids that are still active, so an expired alert that is
        // re-issued later with the same identifier can notify again.
        val stillRelevant = previouslyNotified.intersect(activeIds)
        val fresh = severe.filter { it.id !in stillRelevant }

        if (fresh.isNotEmpty()) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                fresh.take(MAX_NOTIFICATIONS_PER_CHECK).forEach { alert ->
                    postNotification(context, alert)
                }
                Log.d(TAG, "Posted ${fresh.size.coerceAtMost(MAX_NOTIFICATIONS_PER_CHECK)} new SACHET alert notification(s) for ${city.name}")
            } else {
                Log.d(TAG, "Notifications disabled; skipping SACHET alert notification")
            }
        }

        prefs.edit()
            .putStringSet(KEY_NOTIFIED_IDS, stillRelevant + fresh.map { it.id })
            .apply()
    }

    private fun postNotification(context: Context, alert: GlobalAlertItem) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "India Weather Alerts (IMD / NDMA)",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val openIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fluent_weather_rain_24)
            .setContentTitle(alert.headline)
            .setContentText(alert.description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.description))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(alert.id.hashCode(), notification)
    }
}
