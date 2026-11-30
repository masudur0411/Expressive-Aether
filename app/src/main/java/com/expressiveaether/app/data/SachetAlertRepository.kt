package com.expressiveaether.app.data

import android.util.Log
import com.expressiveaether.app.ui.components.WeatherWarningType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Expressive Aether — India disaster alerts via NDMA SACHET.
 *
 * SACHET is India's national disaster-alert dissemination system; its warnings
 * originate from IMD and state disaster management authorities and are issued
 * in the Common Alerting Protocol (CAP) ecosystem.
 *
 * Endpoint: https://sachet.ndma.gov.in/cap_public_website/FetchAllAlertDetails
 * Returns every currently active alert for India as JSON, including the alert
 * centroid ("lon,lat") and covered area (km^2), which we use to decide whether
 * an alert affects the selected city.
 */
object SachetAlertRepository {
    private const val TAG = "SachetAlertRepository"
    private const val ALERTS_URL = "https://sachet.ndma.gov.in/cap_public_website/FetchAllAlertDetails"
    private const val PORTAL_URL = "https://sachet.ndma.gov.in/"

    // 15-minute in-memory cache, same policy as the GDACS repository
    @Volatile
    private var cachedAlerts: List<SachetRawAlert> = emptyList()
    @Volatile
    private var lastFetchTimeMillis: Long = 0L
    private const val CACHE_TTL_MS = 15 * 60 * 1000L
    private val fetchMutex = Mutex()

    data class SachetRawAlert(
        val identifier: String,
        val severity: String,       // e.g. "WARNING", "WATCH", "ALERT"
        val severityColor: String,  // "red", "orange", "yellow"
        val disasterType: String,   // e.g. "Heavy Rain", "Cyclone", "Flood"
        val areaDescription: String,
        val warningMessage: String,
        val alertSource: String,    // issuing agency, e.g. "IMD", state SDMA
        val effectiveStart: String?,
        val effectiveEnd: String?,
        val centroidLat: Double,
        val centroidLon: Double,
        val areaCoveredKm2: Double
    )

    /** True when the city is in India, decided by its country label only.
     *  A blank label returns false: the old bounding-box fallback also covers
     *  Bangladesh, Nepal, Bhutan and eastern Pakistan, which would wrongly
     *  enable India-only alerts there. */
    fun isIndia(city: City): Boolean {
        val country = city.country.trim().lowercase(Locale.ROOT)
        if (country.isBlank()) return false
        return country.contains("india") || country.contains("भारत") ||
            country.contains("ভারত") || country.contains("インド") ||
            country.contains("inde") || country.contains("índia") ||
            country == "in" || country == "ind"
    }

    suspend fun fetchAlertsForCity(city: City, forceFresh: Boolean = false): List<GlobalAlertItem> =
        withContext(Dispatchers.IO) {
            if (!isIndia(city)) return@withContext emptyList()

            val allAlerts = getAllSachetAlerts(forceFresh)
            if (allAlerts.isEmpty()) return@withContext emptyList()

            val matchingItems = mutableListOf<GlobalAlertItem>()
            for (alert in allAlerts) {
                if (!isAlertAffectingCity(alert, city)) continue

                val (type, severity) = when (alert.severityColor.lowercase(Locale.ROOT)) {
                    "red" -> WeatherWarningType.SPECIAL_WARNING to AlertSeverity.EXTREME
                    "orange" -> WeatherWarningType.WARNING to AlertSeverity.SEVERE
                    "yellow" -> WeatherWarningType.ADVISORY to AlertSeverity.MODERATE
                    else -> when (alert.severity.uppercase(Locale.ROOT)) {
                        "WARNING" -> WeatherWarningType.WARNING to AlertSeverity.SEVERE
                        "WATCH" -> WeatherWarningType.ADVISORY to AlertSeverity.MODERATE
                        else -> WeatherWarningType.ADVISORY to AlertSeverity.MINOR
                    }
                }

                val headline = "${alert.disasterType} — ${alert.areaDescription}"
                matchingItems.add(
                    GlobalAlertItem(
                        id = "sachet-${alert.identifier}",
                        source = AlertSource.SACHET,
                        type = type,
                        severity = severity,
                        eventName = alert.disasterType,
                        headline = headline,
                        description = alert.warningMessage.ifBlank { headline },
                        instruction = null,
                        effectiveTime = alert.effectiveStart,
                        expiresTime = alert.effectiveEnd,
                        areaDesc = alert.areaDescription,
                        detailsUrl = PORTAL_URL,
                        eventTypeCode = eventTypeCodeFor(alert.disasterType)
                    )
                )
            }

            matchingItems.sortedWith(
                compareBy(
                    {
                        when (it.type) {
                            WeatherWarningType.SPECIAL_WARNING -> 0
                            WeatherWarningType.WARNING -> 1
                            WeatherWarningType.ADVISORY -> 2
                            else -> 3
                        }
                    },
                    { it.severity.ordinal }
                )
            )
        }

    private suspend fun getAllSachetAlerts(forceFresh: Boolean): List<SachetRawAlert> {
        val now = System.currentTimeMillis()
        if (!forceFresh && lastFetchTimeMillis > 0L && (now - lastFetchTimeMillis) < CACHE_TTL_MS) {
            return cachedAlerts
        }

        return fetchMutex.withLock {
            val innerNow = System.currentTimeMillis()
            if (!forceFresh && lastFetchTimeMillis > 0L && (innerNow - lastFetchTimeMillis) < CACHE_TTL_MS) {
                return cachedAlerts
            }

            try {
                val body = AppHttpClient.getTextOrNull(
                    url = ALERTS_URL,
                    headers = mapOf(
                        "User-Agent" to "ExpressiveAether/1.0 (Android; +https://github.com/masudur0411/Expressive-Aether)",
                        "Accept" to "application/json"
                    ),
                    timeoutMs = 10_000L
                ) ?: return cachedAlerts

                val parsed = parseSachetJson(body)
                cachedAlerts = parsed
                lastFetchTimeMillis = System.currentTimeMillis()
                Log.d(TAG, "Successfully fetched ${parsed.size} active alerts from SACHET")
                parsed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to fetch SACHET alerts: ${e.message}")
                cachedAlerts
            }
        }
    }

    private fun parseSachetJson(jsonString: String): List<SachetRawAlert> {
        val root = JSONArray(jsonString)
        val list = mutableListOf<SachetRawAlert>()
        for (i in 0 until root.length()) {
            val obj = root.optJSONObject(i) ?: continue
            val centroidParts = obj.optString("centroid", "").split(",")
            val centroidLon = centroidParts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: Double.NaN
            val centroidLat = centroidParts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: Double.NaN
            list.add(
                SachetRawAlert(
                    identifier = obj.opt("identifier")?.toString()?.takeIf { it.isNotBlank() && it != "null" }
                        ?: obj.optString("alert_id_sdma_autoinc", "idx-$i"),
                    severity = obj.optString("severity", ""),
                    severityColor = obj.optString("severity_color", ""),
                    disasterType = obj.optString("disaster_type", "Weather Alert"),
                    areaDescription = obj.optString("area_description", ""),
                    warningMessage = obj.optString("warning_message", ""),
                    alertSource = obj.optString("alert_source", ""),
                    effectiveStart = obj.optString("effective_start_time", "").ifBlank { null },
                    effectiveEnd = obj.optString("effective_end_time", "").ifBlank { null },
                    centroidLat = centroidLat,
                    centroidLon = centroidLon,
                    areaCoveredKm2 = obj.optDouble("area_covered", 0.0)
                )
            )
        }
        return list
    }

    /** True when [phrase] appears in [text] as a whole word/phrase, not as a
     *  substring of a longer word — so "puri" does not match "purulia" and
     *  "kota" does not match "kottayam". Both inputs are already lowercased. */
    private fun containsWholePhrase(text: String, phrase: String): Boolean {
        if (phrase.isBlank() || text.isBlank()) return false
        val pattern = Regex("(?<![a-z])" + Regex.escape(phrase) + "(?![a-z])")
        return pattern.containsMatchIn(text)
    }

    /**
     * An alert affects the city when the alert's area text names the city, or
     * when the city lies within the alert's covered area (approximated as a
     * circle around the centroid, with a safety buffer).
     */
    private fun isAlertAffectingCity(alert: SachetRawAlert, city: City): Boolean {
        val areaLower = alert.areaDescription.lowercase(Locale.ROOT)
        val cityNames = listOf(city.nameEn, city.name)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length >= 3 }
        if (cityNames.any { containsWholePhrase(areaLower, it) }) return true

        if (alert.centroidLat.isFinite() && alert.centroidLon.isFinite() && alert.areaCoveredKm2 > 0.0) {
            val radiusKm = sqrt(alert.areaCoveredKm2 / Math.PI)
            val distanceKm = calculateDistanceKm(
                city.latitude, city.longitude, alert.centroidLat, alert.centroidLon
            )
            if (distanceKm <= radiusKm * 1.3 + 30.0) return true
        }
        return false
    }

    private fun eventTypeCodeFor(disasterType: String): String? {
        val t = disasterType.lowercase(Locale.ROOT)
        return when {
            t.contains("cyclone") || t.contains("typhoon") || t.contains("hurricane") -> "TC"
            t.contains("earthquake") -> "EQ"
            t.contains("flood") || t.contains("rain") || t.contains("thunderstorm") ||
                t.contains("lightning") || t.contains("squally") || t.contains("hail") -> "FL"
            t.contains("fire") -> "WF"
            t.contains("drought") -> "DR"
            t.contains("volcano") -> "VO"
            else -> null
        }
    }

    private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = (sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)).coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
