package com.expressiveaether.app.data

/**
 * Expressive Aether — Flood Watch models (Bangladesh).
 *
 * Data comes from the Flood Forecasting & Warning Centre (FFWC) of the
 * Bangladesh Water Development Board (BWDB), the official flood authority
 * of Bangladesh. FFWC publishes observed river water levels (metres above
 * mean sea level) and each station's danger level for 150+ gauging
 * stations across Bangladesh's river basins.
 */

/** How a station's latest level compares with its danger level. */
enum class FloodStatus {
    NORMAL,
    WARNING,
    ABOVE_DANGER
}

/** Direction of the water level over roughly the last 24 hours. */
enum class FloodTrend {
    RISING,
    FALLING,
    STEADY,
    UNKNOWN
}

/** One FFWC gauging station with its latest observation, seen from a city. */
data class FloodStation(
    val id: Int,
    val name: String,
    val river: String,
    val basin: String,
    val district: String,
    val lat: Double,
    val lon: Double,
    /** Danger level in metres (MSL) for this station. */
    val dangerLevelM: Double,
    /** Latest observed water level in metres (MSL). */
    val latestLevelM: Double,
    /** When the latest level was observed (epoch millis, Bangladesh time). */
    val latestObservedAtMillis: Long,
    val trend: FloodTrend,
    /** Distance from the selected city, in kilometres. */
    val distanceKm: Double
) {
    /** Level minus danger level: positive means the river is above danger. */
    val marginM: Double get() = latestLevelM - dangerLevelM

    val status: FloodStatus get() = FloodLevels.statusFor(latestLevelM, dangerLevelM)
}

/** Status and trend classification rules for FFWC water levels. */
object FloodLevels {
    /** A station is in WARNING when its level is within this many metres
     *  below the danger level (and not above it). */
    const val WARNING_BAND_M = 0.50

    /** Level changes within ±this many metres over ~24h count as STEADY. */
    const val TREND_DEADBAND_M = 0.05

    fun statusFor(levelM: Double, dangerLevelM: Double): FloodStatus = when {
        levelM >= dangerLevelM -> FloodStatus.ABOVE_DANGER
        dangerLevelM - levelM <= WARNING_BAND_M -> FloodStatus.WARNING
        else -> FloodStatus.NORMAL
    }

    fun trendFor(diffM: Double): FloodTrend = when {
        diffM > TREND_DEADBAND_M -> FloodTrend.RISING
        diffM < -TREND_DEADBAND_M -> FloodTrend.FALLING
        else -> FloodTrend.STEADY
    }
}

/**
 * Whether a state's stations are the ones within range of the city
 * ([NEARBY]) or the nearest reporting stations used as a [FALLBACK] when
 * no station within range is reporting — so a Bangladesh city always has
 * real river data to show, never a blank card.
 */
enum class FloodStationRange {
    NEARBY,
    FALLBACK
}

/** The sealed Flood Watch state surfaced to the UI. */
sealed interface FloodState {
    /** No station anywhere has observations right now. */
    data class NoStationsNearby(val checkedAtMillis: Long) : FloodState

    /** Every listed river is comfortably below its danger level. */
    data class AllNormal(
        val stations: List<FloodStation>,
        val nearest: FloodStation,
        val latestObservedAtMillis: Long,
        val checkedAtMillis: Long,
        val range: FloodStationRange = FloodStationRange.NEARBY
    ) : FloodState

    /** At least one listed river is within the warning band of its danger level. */
    data class WarningPresent(
        val stations: List<FloodStation>,
        /** The station closest to (or over) its danger level. */
        val worst: FloodStation,
        val latestObservedAtMillis: Long,
        val checkedAtMillis: Long,
        val range: FloodStationRange = FloodStationRange.NEARBY
    ) : FloodState

    /** At least one listed river is at or above its danger level. */
    data class AboveDangerPresent(
        val stations: List<FloodStation>,
        /** The station furthest over its danger level. */
        val worst: FloodStation,
        val latestObservedAtMillis: Long,
        val checkedAtMillis: Long,
        val range: FloodStationRange = FloodStationRange.NEARBY
    ) : FloodState

    /** FFWC data could not be fetched. Never an error UI. */
    data object Unavailable : FloodState
}
