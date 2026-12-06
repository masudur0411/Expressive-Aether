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
import com.expressiveaether.app.R
import com.expressiveaether.app.ui.screens.CycloneDetailActivity
import com.expressiveaether.app.ui.screens.FloodDetailActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Expressive Aether: background Cyclone Watch + Flood Watch alert watcher.
 *
 * Called from the WorkManager background weather update right after the
 * SACHET notifier step, following the same dedupe pattern: identities of
 * already-notified events live in pref StringSets and are pruned to the
 * currently-active identities, so the same cyclone / formation alert /
 * station-status never buzzes twice, while a station that falls back to
 * NORMAL (or a storm that dissipates) clears its entry and can notify
 * again if it rises later. Both watchers are on by default — these are
 * rare, high-value alerts.
 */
object WatchAlertNotifier {
    private const val TAG = "WatchAlertNotifier"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_CYCLONE_NOTIFIED_IDS = "cyclone_notified_ids"
    private const val KEY_FLOOD_NOTIFIED_IDS = "flood_notified_ids"
    private const val CYCLONE_CHANNEL_ID = "cyclone_watch_channel"
    private const val FLOOD_CHANNEL_ID = "flood_watch_channel"
    private const val MAX_NOTIFICATIONS_PER_CHECK = 3

    suspend fun checkAndNotify(context: Context, city: City) {
        checkCyclone(context, city)
        checkFlood(context, city)
    }

    // ---- Cyclone ----

    private suspend fun checkCyclone(context: Context, city: City) {
        val state = CycloneRepository.getState(forceFresh = true)
        val identity = cycloneIdentityFor(state) ?: run {
            // Quiet / Watch / Unavailable: nothing to notify. Only prune on
            // a definitive Quiet so a fetch failure never clears history.
            if (state is CycloneState.Quiet) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().putStringSet(KEY_CYCLONE_NOTIFIED_IDS, emptySet()).apply()
            }
            return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previouslyNotified = prefs.getStringSet(KEY_CYCLONE_NOTIFIED_IDS, emptySet()) ?: emptySet()
        val stillRelevant = pruneNotified(previouslyNotified, setOf(identity))
        val isFresh = identity !in stillRelevant

        if (isFresh) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                when (state) {
                    is CycloneState.Active -> postCycloneStormNotification(context, city, state.storm)
                    is CycloneState.FormationAlert -> postCycloneFormationNotification(context, city, state.alert)
                    else -> Unit
                }
                Log.d(TAG, "Posted cyclone watch notification ($identity)")
            } else {
                Log.d(TAG, "Notifications disabled; skipping cyclone watch notification")
            }
        }

        prefs.edit()
            .putStringSet(KEY_CYCLONE_NOTIFIED_IDS, if (isFresh) stillRelevant + identity else stillRelevant)
            .apply()
    }

    private fun postCycloneStormNotification(context: Context, city: City, storm: CycloneStorm) {
        val windText = storm.maxWindKt?.let { kt -> "Max winds $kt kt (${knotsToKmh(kt)} km/h)" }
        val text = listOfNotNull(storm.category, windText, storm.position?.let { "near ${it.format()}" })
            .joinToString(" · ")
        postWatchNotification(
            context = context,
            channelId = CYCLONE_CHANNEL_ID,
            channelName = "Cyclone Watch",
            notificationId = ("cyclone:" + storm.designator).hashCode(),
            title = "🌀 Cyclone Watch — ${storm.displayName}",
            text = text,
            target = Intent(context, CycloneDetailActivity::class.java).apply {
                putExtra(WeatherRepository.EXTRA_CITY_JSON, WeatherRepository.encodeCityJson(city))
            }
        )
    }

    private fun postCycloneFormationNotification(context: Context, city: City, alert: CycloneFormationAlert) {
        val title = "🌀 Cyclone Watch — Formation Alert" +
            (alert.investId?.let { " ($it)" } ?: "")
        val potential = alert.developmentPotential?.let { "$it formation potential in the next 24 hours" }
        val text = potential ?: alert.summaryText
        postWatchNotification(
            context = context,
            channelId = CYCLONE_CHANNEL_ID,
            channelName = "Cyclone Watch",
            notificationId = ("cyclone:tcfa:" + (alert.investId ?: "nio")).hashCode(),
            title = title,
            text = text,
            target = Intent(context, CycloneDetailActivity::class.java).apply {
                putExtra(WeatherRepository.EXTRA_CITY_JSON, WeatherRepository.encodeCityJson(city))
            }
        )
    }

    // ---- Flood ----

    private suspend fun checkFlood(context: Context, city: City) {
        if (!FfwcRepository.isBangladesh(city)) return
        val state = FfwcRepository.fetchFloodDataForCity(city, forceFresh = true)
        if (state is FloodState.Unavailable) {
            // No data: never notify, and keep the notified history intact
            // so a returning feed does not re-buzz the same stations.
            return
        }

        val current = floodIdentitiesFor(state)
        val activeIds = current.keys
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previouslyNotified = prefs.getStringSet(KEY_FLOOD_NOTIFIED_IDS, emptySet()) ?: emptySet()
        val stillRelevant = pruneNotified(previouslyNotified, activeIds)
        val fresh = current.filterKeys { it !in stillRelevant }

        if (fresh.isNotEmpty()) {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                fresh.values.take(MAX_NOTIFICATIONS_PER_CHECK).forEach { station ->
                    postFloodNotification(context, city, station)
                }
                Log.d(TAG, "Posted ${fresh.size.coerceAtMost(MAX_NOTIFICATIONS_PER_CHECK)} flood watch notification(s)")
            } else {
                Log.d(TAG, "Notifications disabled; skipping flood watch notification")
            }
        }

        prefs.edit()
            .putStringSet(KEY_FLOOD_NOTIFIED_IDS, stillRelevant + fresh.keys)
            .apply()
    }

    private fun postFloodNotification(context: Context, city: City, station: FloodStation) {
        val margin = station.marginM
        val marginText = if (margin >= 0) {
            String.format(Locale.US, "%.2f m above danger level", margin)
        } else {
            String.format(Locale.US, "%.2f m below danger level (warning)", -margin)
        }
        val levelText = String.format(Locale.US, "%.2f m", station.latestLevelM)
        val text = "${station.river}: $levelText — $marginText"
        postWatchNotification(
            context = context,
            channelId = FLOOD_CHANNEL_ID,
            channelName = "Flood Watch",
            notificationId = ("flood:" + station.id).hashCode(),
            title = "🌊 Flood Watch — ${station.name}",
            text = text,
            target = Intent(context, FloodDetailActivity::class.java).apply {
                putExtra(WeatherRepository.EXTRA_CITY_JSON, WeatherRepository.encodeCityJson(city))
            }
        )
    }

    // ---- Shared ----

    private fun postWatchNotification(
        context: Context,
        channelId: String,
        channelName: String,
        notificationId: Int,
        title: String,
        text: String,
        target: Intent
    ) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            )
        }
        target.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            target,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_fluent_weather_rain_24)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(notificationId, notification)
    }
}

/** Dedupe helper shared by both watchers: keep only still-active ids. */
internal fun pruneNotified(previous: Set<String>, activeIds: Set<String>): Set<String> =
    previous.intersect(activeIds)

/**
 * The dedupe identity of the currently-notifiable cyclone event, or null
 * when there is nothing to notify (Quiet / Watch / Unavailable). A storm
 * is identified by its JTWC designator + name (one buzz per system); a
 * formation alert by invest id + issue time (each TCFA is a new product).
 */
internal fun cycloneIdentityFor(state: CycloneState): String? = when (state) {
    is CycloneState.Active -> "active:${state.storm.designator}:${state.storm.name.orEmpty()}"
    is CycloneState.FormationAlert ->
        "tcfa:${state.alert.investId ?: "unknown"}:${state.alert.issuedAtMillis}"
    else -> null
}

/**
 * Dedupe identities of every listed station currently at WARNING or
 * ABOVE_DANGER, keyed to the station for notification building. The
 * identity carries the station's status and the date (Asia/Dhaka) of its
 * latest observation, so an escalation re-notifies, a steady warning
 * re-notifies at most once per observation day, and a return to NORMAL
 * drops the identity (clearing the way for a future rise).
 */
internal fun floodIdentitiesFor(state: FloodState): Map<String, FloodStation> {
    val stations = when (state) {
        is FloodState.WarningPresent -> state.stations
        is FloodState.AboveDangerPresent -> state.stations
        else -> return emptyMap()
    }
    return stations
        .filter { it.status != FloodStatus.NORMAL }
        .associateBy { floodIdentity(it) }
}

internal fun floodIdentity(station: FloodStation): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Asia/Dhaka")
    }.format(Date(station.latestObservedAtMillis))
    return "${station.id}:${station.status.name}:$date"
}
