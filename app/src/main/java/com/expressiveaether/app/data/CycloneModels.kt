package com.expressiveaether.app.data

import java.util.Locale

/**
 * Expressive Aether — Cyclone Watch models (North Indian Ocean).
 *
 * Data comes from the Joint Typhoon Warning Center (JTWC, U.S. Navy)
 * plain-text products mirrored by NOAA's tgftp server. JTWC winds are
 * 1-minute sustained, while IMD (RSMC New Delhi) uses 3-minute sustained
 * winds, so JTWC values can differ slightly from the official IMD figures.
 */

/** A lat/lon fix parsed from a JTWC product. */
data class CyclonePosition(
    val lat: Double,
    val lon: Double
) {
    /** "15.2°N, 88.5°E" style label. */
    fun format(): String {
        val latLabel = String.format(Locale.US, "%.1f°%s", kotlin.math.abs(lat), if (lat >= 0) "N" else "S")
        val lonLabel = String.format(Locale.US, "%.1f°%s", kotlin.math.abs(lon), if (lon >= 0) "E" else "W")
        return "$latLabel, $lonLabel"
    }
}

/** One forecast fix from a JTWC numbered warning's FORECASTS section. */
data class CycloneForecastPoint(
    val hoursAhead: Int,
    val validAtMillis: Long,
    val position: CyclonePosition,
    val maxWindKt: Int?,
    val gustKt: Int?
)

/** A tropical cyclone under a fresh JTWC numbered warning. */
data class CycloneStorm(
    /** JTWC designator, e.g. "05B" (Bay of Bengal) or "06A" (Arabian Sea). */
    val designator: String,
    /** IMD-assigned name when JTWC carries one, e.g. "MOCHA"; null when unnamed. */
    val name: String?,
    val warningNumber: Int?,
    val issuedAtMillis: Long,
    val position: CyclonePosition?,
    val maxWindKt: Int?,
    val gustKt: Int?,
    /** Cleaned movement line, e.g. "320 degrees at 7 kt". */
    val movementText: String?,
    val forecasts: List<CycloneForecastPoint>,
    /** Fallback body text when structured fields could not be parsed. */
    val rawText: String?
) {
    val category: String get() = CycloneCategory.fromWindKt(maxWindKt)

    val displayName: String
        get() = if (!name.isNullOrBlank()) "$name ($designator)" else designator
}

/** A JTWC Tropical Cyclone Formation Alert (TCFA) for an invest area. */
data class CycloneFormationAlert(
    /** Invest identifier, e.g. "92B"; null when it could not be parsed. */
    val investId: String?,
    val issuedAtMillis: Long,
    val center: CyclonePosition?,
    val windMinKt: Int?,
    val windMaxKt: Int?,
    val formationFrom: CyclonePosition?,
    val formationTo: CyclonePosition?,
    /** Cleaned movement line, e.g. "Moving north-northwestward at 7 kt". */
    val movementText: String?,
    /** HIGH / MEDIUM / LOW development potential for the next 24 hours. */
    val developmentPotential: String?,
    /** Cleaned remarks text from the alert. */
    val summaryText: String
)

/** The sealed Cyclone Watch state surfaced to the UI. */
sealed interface CycloneState {
    /** A fresh numbered JTWC warning is in effect. */
    data class Active(
        val storm: CycloneStorm,
        /** ABIO10 Section-1 summary text when it also carries content. */
        val advisoryText: String?
    ) : CycloneState

    /** A fresh formation alert is in effect (no numbered warning yet). */
    data class FormationAlert(val alert: CycloneFormationAlert) : CycloneState

    /** No warning/TCFA, but the daily advisory describes a system in the NIO. */
    data class Watch(
        val summaryText: String,
        val checkedAtMillis: Long
    ) : CycloneState

    /** Everything was checked fresh and the North Indian Ocean is quiet. */
    data class Quiet(val checkedAtMillis: Long) : CycloneState

    /** Products could not be fetched (or were all stale). Never an error UI. */
    data object Unavailable : CycloneState
}

/**
 * IMD (RSMC New Delhi) category names by maximum sustained wind.
 * JTWC winds are 1-minute sustained, so a JTWC figure can map one step
 * higher than IMD's own 3-minute-based category for the same system.
 */
object CycloneCategory {
    fun fromWindKt(maxWindKt: Int?): String = when {
        maxWindKt == null -> "Tropical Cyclone"
        maxWindKt < 17 -> "Low Pressure Area"
        maxWindKt <= 27 -> "Depression"
        maxWindKt <= 33 -> "Deep Depression"
        maxWindKt <= 47 -> "Cyclonic Storm"
        maxWindKt <= 63 -> "Severe Cyclonic Storm"
        maxWindKt <= 89 -> "Very Severe Cyclonic Storm"
        maxWindKt <= 119 -> "Extremely Severe Cyclonic Storm"
        else -> "Super Cyclonic Storm"
    }
}

/** Knots to km/h, rounded (1 kt = 1.852 km/h). */
fun knotsToKmh(kt: Int): Int = Math.round(kt * 1.852).toInt()
