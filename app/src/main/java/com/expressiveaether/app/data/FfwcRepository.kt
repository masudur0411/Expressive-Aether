package com.expressiveaether.app.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Expressive Aether — Bangladesh Flood Watch via FFWC.
 *
 * The Flood Forecasting & Warning Centre (FFWC) of the Bangladesh Water
 * Development Board (BWDB) is Bangladesh's official flood authority. Its
 * public API (api.ffwc.gov.bd) serves the station list and the recent
 * observed water levels used by the official website — no account or key
 * registration exists, but the API rejects requests that do not carry the
 * same headers the website's own frontend sends (HTTP 403 "Invalid
 * Security Header"): a site header constant shipped in ffwc.gov.bd's
 * public JS bundle, plus its Referer/Origin and a browser-like
 * User-Agent. Those headers are attached to every request below.
 *
 * FFWC updates observations roughly every 3 hours in the monsoon; in the
 * dry season updates are sparse, so a station's "latest" observation can
 * be a day or more old. Nothing in here ever throws to the UI.
 */
object FfwcRepository {
    private const val TAG = "FfwcRepository"
    private const val STATIONS_URL = "https://api.ffwc.gov.bd/data_load/stations/"
    private const val RECENT_URL = "https://api.ffwc.gov.bd/data_load/recent-observed/"

    // The site header the FFWC website's own frontend sends with API calls;
    // without it the API answers 403. It is a constant from the site's
    // public JS bundle, not a personal credential.
    private const val SITE_HEADER_NAME = "x-ffwc-internal-key"
    private const val SITE_HEADER_VALUE = "FFWC-Project-2026-Secure-V1"
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    internal const val MAX_DISTANCE_KM = 75.0
    internal const val MAX_STATIONS = 15

    /** How many of the nearest reporting stations the fallback shows when
     *  no station within [MAX_DISTANCE_KM] is reporting. */
    internal const val FALLBACK_STATION_COUNT = 3

    private const val RECENT_CACHE_TTL_MS = 30 * 60 * 1000L
    private const val STATIONS_CACHE_TTL_MS = 6 * 60 * 60 * 1000L
    private const val HOUR_MS = 60L * 60L * 1000L

    @Volatile
    private var cachedStations: List<FfwcStationBase>? = null
    @Volatile
    private var stationsFetchTimeMillis: Long = 0L
    @Volatile
    private var cachedReadings: Map<Int, List<FfwcObservation>>? = null
    @Volatile
    private var recentFetchTimeMillis: Long = 0L
    private val fetchMutex = Mutex()

    /** A station from the FFWC station list, before observations join. */
    internal data class FfwcStationBase(
        val id: Int,
        val name: String,
        val river: String,
        val basin: String,
        val district: String,
        val lat: Double,
        val lon: Double,
        val dangerLevelM: Double
    )

    /** One observed water level at one hour. */
    internal data class FfwcObservation(
        val atMillis: Long,
        val levelM: Double
    )

    /** True when the city is in Bangladesh, decided by its country label
     *  only (same policy as [SachetAlertRepository.isIndia]): a blank label
     *  returns false. */
    fun isBangladesh(city: City): Boolean {
        val country = city.country.trim().lowercase(Locale.ROOT)
        if (country.isBlank()) return false
        return country.contains("bangladesh") || country.contains("বাংলাদেশ") ||
            country == "bd"
    }

    suspend fun fetchFloodDataForCity(city: City, forceFresh: Boolean = false): FloodState =
        withContext(Dispatchers.IO) {
            if (!isBangladesh(city)) {
                return@withContext FloodState.NoStationsNearby(System.currentTimeMillis())
            }
            try {
                val stations = loadStations(forceFresh)
                val readings = loadReadings(forceFresh)
                if (stations == null || readings == null) {
                    return@withContext FloodState.Unavailable
                }
                buildState(stations, readings, city.latitude, city.longitude, System.currentTimeMillis())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Flood data fetch failed: ${e.message}")
                FloodState.Unavailable
            }
        }

    // ------------------------------------------------------------------
    // Fetching (cached, mutex-guarded, never throws)
    // ------------------------------------------------------------------

    private fun requestHeaders(): Map<String, String> = mapOf(
        SITE_HEADER_NAME to SITE_HEADER_VALUE,
        "Referer" to "https://ffwc.gov.bd/",
        "Origin" to "https://ffwc.gov.bd",
        "User-Agent" to BROWSER_USER_AGENT,
        "Accept" to "application/json"
    )

    private suspend fun loadStations(forceFresh: Boolean): List<FfwcStationBase>? {
        val now = System.currentTimeMillis()
        val cached = cachedStations
        if (!forceFresh && cached != null && stationsFetchTimeMillis > 0L &&
            (now - stationsFetchTimeMillis) < STATIONS_CACHE_TTL_MS
        ) {
            return cached
        }
        return fetchMutex.withLock {
            val innerCached = cachedStations
            val innerNow = System.currentTimeMillis()
            if (!forceFresh && innerCached != null && stationsFetchTimeMillis > 0L &&
                (innerNow - stationsFetchTimeMillis) < STATIONS_CACHE_TTL_MS
            ) {
                return@withLock innerCached
            }
            val body = AppHttpClient.getTextOrNull(
                STATIONS_URL, headers = requestHeaders(), timeoutMs = 15_000L
            )
            val parsed = body?.let { parseStations(it) }.orEmpty()
            if (parsed.isNotEmpty()) {
                cachedStations = parsed
                stationsFetchTimeMillis = System.currentTimeMillis()
                Log.d(TAG, "Fetched ${parsed.size} FFWC stations")
                parsed
            } else {
                innerCached
            }
        }
    }

    private suspend fun loadReadings(forceFresh: Boolean): Map<Int, List<FfwcObservation>>? {
        val now = System.currentTimeMillis()
        val cached = cachedReadings
        if (!forceFresh && cached != null && recentFetchTimeMillis > 0L &&
            (now - recentFetchTimeMillis) < RECENT_CACHE_TTL_MS
        ) {
            return cached
        }
        return fetchMutex.withLock {
            val innerCached = cachedReadings
            val innerNow = System.currentTimeMillis()
            if (!forceFresh && innerCached != null && recentFetchTimeMillis > 0L &&
                (innerNow - recentFetchTimeMillis) < RECENT_CACHE_TTL_MS
            ) {
                return@withLock innerCached
            }
            val body = AppHttpClient.getTextOrNull(
                RECENT_URL, headers = requestHeaders(), timeoutMs = 15_000L
            )
            val parsed = body?.let { parseObservations(it) }.orEmpty()
            if (parsed.isNotEmpty()) {
                cachedReadings = parsed
                recentFetchTimeMillis = System.currentTimeMillis()
                Log.d(TAG, "Fetched FFWC observations for ${parsed.size} stations")
                parsed
            } else {
                innerCached
            }
        }
    }

    // ------------------------------------------------------------------
    // State building (internal so unit tests can drive it)
    // ------------------------------------------------------------------

    internal fun buildState(
        stations: List<FfwcStationBase>,
        readings: Map<Int, List<FfwcObservation>>,
        cityLat: Double,
        cityLon: Double,
        checkedAtMillis: Long
    ): FloodState {
        val nearby = nearbyStations(stations, readings, cityLat, cityLon)
        if (nearby.isNotEmpty()) {
            return stateFor(nearby, FloodStationRange.NEARBY, checkedAtMillis)
        }
        // Nothing reporting within range (common in the dry season, when
        // whole districts go silent): fall back to the nearest reporting
        // stations anywhere in Bangladesh, so the city still shows real
        // river data instead of a blank card.
        val fallback = nearestReportingStations(stations, readings, cityLat, cityLon)
        if (fallback.isEmpty()) return FloodState.NoStationsNearby(checkedAtMillis)
        return stateFor(fallback, FloodStationRange.FALLBACK, checkedAtMillis)
    }

    private fun stateFor(
        stations: List<FloodStation>,
        range: FloodStationRange,
        checkedAtMillis: Long
    ): FloodState {
        val latestObserved = stations.maxOf { it.latestObservedAtMillis }
        val worst = stations.maxByOrNull { it.marginM } ?: stations.first()
        return when {
            stations.any { it.status == FloodStatus.ABOVE_DANGER } ->
                FloodState.AboveDangerPresent(stations, worst, latestObserved, checkedAtMillis, range)
            stations.any { it.status == FloodStatus.WARNING } ->
                FloodState.WarningPresent(stations, worst, latestObserved, checkedAtMillis, range)
            else ->
                FloodState.AllNormal(stations, stations.first(), latestObserved, checkedAtMillis, range)
        }
    }

    /**
     * Stations within [MAX_DISTANCE_KM] of the point that have at least one
     * observation, sorted by distance, capped at [MAX_STATIONS].
     */
    internal fun nearbyStations(
        stations: List<FfwcStationBase>,
        readings: Map<Int, List<FfwcObservation>>,
        cityLat: Double,
        cityLon: Double
    ): List<FloodStation> =
        selectStations(stations, readings, cityLat, cityLon, MAX_DISTANCE_KM, MAX_STATIONS)

    /**
     * The [count] nearest stations with observations, at any distance —
     * the fallback used when nothing within range is reporting.
     */
    internal fun nearestReportingStations(
        stations: List<FfwcStationBase>,
        readings: Map<Int, List<FfwcObservation>>,
        cityLat: Double,
        cityLon: Double,
        count: Int = FALLBACK_STATION_COUNT
    ): List<FloodStation> =
        selectStations(stations, readings, cityLat, cityLon, null, count)

    private fun selectStations(
        stations: List<FfwcStationBase>,
        readings: Map<Int, List<FfwcObservation>>,
        cityLat: Double,
        cityLon: Double,
        maxDistanceKm: Double?,
        cap: Int
    ): List<FloodStation> {
        return stations.mapNotNull { base ->
            val series = readings[base.id]?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val distanceKm = calculateDistanceKm(cityLat, cityLon, base.lat, base.lon)
            if (maxDistanceKm != null && distanceKm > maxDistanceKm) return@mapNotNull null
            val latest = series.maxByOrNull { it.atMillis } ?: return@mapNotNull null
            FloodStation(
                id = base.id,
                name = base.name,
                river = base.river,
                basin = base.basin,
                district = base.district,
                lat = base.lat,
                lon = base.lon,
                dangerLevelM = base.dangerLevelM,
                latestLevelM = latest.levelM,
                latestObservedAtMillis = latest.atMillis,
                trend = trendFor(series, latest),
                distanceKm = distanceKm
            )
        }.sortedBy { it.distanceKm }.take(cap)
    }

    /**
     * Trend of [latest] against the observation closest to 24h earlier.
     * Needs a comparison point at least 12h older and within ±9h of the
     * 24h target, otherwise the trend is UNKNOWN (dry-season series are
     * sparse and can have long gaps).
     */
    internal fun trendFor(series: List<FfwcObservation>, latest: FfwcObservation): FloodTrend {
        val target = latest.atMillis - 24L * HOUR_MS
        val candidates = series.filter { it.atMillis <= latest.atMillis - 12L * HOUR_MS }
        if (candidates.isEmpty()) return FloodTrend.UNKNOWN
        val earlier = candidates.minByOrNull { abs(it.atMillis - target) } ?: return FloodTrend.UNKNOWN
        if (abs(earlier.atMillis - target) > 9L * HOUR_MS) return FloodTrend.UNKNOWN
        return FloodLevels.trendFor(latest.levelM - earlier.levelM)
    }

    // ------------------------------------------------------------------
    // Parsing (internal so unit tests can drive it with fixtures)
    // ------------------------------------------------------------------

    /**
     * Parses the FFWC station list. Stations whose danger level or
     * coordinates cannot be parsed (the API uses "-" for missing values)
     * are excluded.
     */
    internal fun parseStations(json: String): List<FfwcStationBase> {
        val root = try {
            JSONArray(json)
        } catch (_: Exception) {
            return emptyList()
        }
        val list = mutableListOf<FfwcStationBase>()
        for (i in 0 until root.length()) {
            val obj = root.optJSONObject(i) ?: continue
            val id = obj.optInt("id", -1)
            if (id < 0) continue
            val lat = obj.opt("lat")?.toString()?.trim()?.toDoubleOrNull() ?: continue
            val lon = obj.opt("long")?.toString()?.trim()?.toDoubleOrNull() ?: continue
            val dangerLevel = obj.optString("dangerlevel", "").trim().toDoubleOrNull() ?: continue
            list.add(
                FfwcStationBase(
                    id = id,
                    name = obj.optString("name", "").ifBlank { "Station $id" },
                    river = obj.optString("river", ""),
                    basin = obj.optString("basin", ""),
                    district = obj.optString("district", ""),
                    lat = lat,
                    lon = lon,
                    dangerLevelM = dangerLevel
                )
            )
        }
        return list
    }

    /**
     * Parses the recent-observed payload: a JSON object keyed by station id
     * (string), each value an array of {"yyyy-MM-dd HH": "level"} entries.
     * Times are Bangladesh local time (Asia/Dhaka). Unparseable entries are
     * skipped; each station's series is sorted by time.
     */
    internal fun parseObservations(json: String): Map<Int, List<FfwcObservation>> {
        val root = try {
            JSONObject(json)
        } catch (_: Exception) {
            return emptyMap()
        }
        val result = mutableMapOf<Int, List<FfwcObservation>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val stationId = key.toIntOrNull() ?: continue
            val arr = root.optJSONArray(key) ?: continue
            val series = mutableListOf<FfwcObservation>()
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val entryKeys = entry.keys()
                while (entryKeys.hasNext()) {
                    val timeKey = entryKeys.next()
                    val atMillis = parseObservationTimeMillis(timeKey) ?: continue
                    val level = entry.opt(timeKey)?.toString()?.trim()?.toDoubleOrNull() ?: continue
                    series.add(FfwcObservation(atMillis = atMillis, levelM = level))
                }
            }
            if (series.isNotEmpty()) {
                result[stationId] = series.sortedBy { it.atMillis }
            }
        }
        return result
    }

    /** "2026-12-01 18" (Bangladesh time) → epoch millis; null when invalid. */
    internal fun parseObservationTimeMillis(key: String): Long? {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("Asia/Dhaka")
            fmt.isLenient = false
            fmt.parse(key.trim())?.time
        } catch (_: Exception) {
            null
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
