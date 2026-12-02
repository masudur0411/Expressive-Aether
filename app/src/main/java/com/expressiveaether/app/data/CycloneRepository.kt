package com.expressiveaether.app.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

/**
 * Expressive Aether — Cyclone Watch for the North Indian Ocean
 * (Bay of Bengal + Arabian Sea), built on JTWC public-domain products.
 *
 * JTWC's own site (metoc.navy.mil) blocks many networks with HTTP 403, so
 * all products are read from NOAA's tgftp mirror, which carries the same
 * plain-text bulletins without any key or account:
 *
 *  - ABIO10  — Significant Tropical Weather Advisory for the Indian Ocean
 *              (daily). Only Section 1 (North Indian Ocean) is used.
 *  - WTIO21 / WTIO22 — North Indian Ocean products: either a Tropical
 *              Cyclone Formation Alert (TCFA) or a numbered WARNING.
 *
 * tgftp keeps the LAST file per header indefinitely, so a product can be
 * days or weeks old. Every product's issue time (DDHHMM in its header) is
 * therefore checked against a freshness window before it is believed:
 * WARNING ≤ 12h, TCFA ≤ 36h, ABIO10 ≤ 36h. Stale products are inactive.
 *
 * Parsing is regex-tolerant: when a structured field cannot be parsed the
 * repository falls back to carrying the cleaned raw text, and nothing in
 * here ever throws to the UI.
 */
object CycloneRepository {
    private const val TAG = "CycloneRepository"
    private const val BASE_URL = "https://tgftp.nws.noaa.gov/data/raw"
    private const val ABIO_URL = "$BASE_URL/ab/abio10.pgtw..txt"
    private const val WTIO21_URL = "$BASE_URL/wt/wtio21.pgtw..txt"
    private const val WTIO22_URL = "$BASE_URL/wt/wtio22.pgtw..txt"

    private const val WARNING_FRESH_MS = 12L * 60L * 60L * 1000L
    private const val TCFA_FRESH_MS = 36L * 60L * 60L * 1000L
    private const val ABIO_FRESH_MS = 36L * 60L * 60L * 1000L

    // 30-minute in-memory cache, same policy style as SachetAlertRepository
    @Volatile
    private var cachedState: CycloneState? = null
    @Volatile
    private var lastFetchTimeMillis: Long = 0L
    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private val fetchMutex = Mutex()

    suspend fun getState(forceFresh: Boolean = false): CycloneState =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cached = cachedState
            if (!forceFresh && cached != null && lastFetchTimeMillis > 0L &&
                (now - lastFetchTimeMillis) < CACHE_TTL_MS
            ) {
                return@withContext cached
            }

            fetchMutex.withLock {
                val innerNow = System.currentTimeMillis()
                val innerCached = cachedState
                if (!forceFresh && innerCached != null && lastFetchTimeMillis > 0L &&
                    (innerNow - lastFetchTimeMillis) < CACHE_TTL_MS
                ) {
                    return@withLock innerCached
                }

                val state = try {
                    fetchState(innerNow)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Cyclone state fetch failed: ${e.message}")
                    CycloneState.Unavailable
                }
                cachedState = state
                lastFetchTimeMillis = System.currentTimeMillis()
                state
            }
        }

    private suspend fun fetchState(nowMillis: Long): CycloneState {
        val headers = mapOf("Accept" to "text/plain, */*")
        val abioText = AppHttpClient.getTextOrNull(ABIO_URL, headers = headers, timeoutMs = 10_000L)
        val wtio21Text = AppHttpClient.getTextOrNull(WTIO21_URL, headers = headers, timeoutMs = 10_000L)
        val wtio22Text = AppHttpClient.getTextOrNull(WTIO22_URL, headers = headers, timeoutMs = 10_000L)

        if (abioText == null && wtio21Text == null && wtio22Text == null) {
            return CycloneState.Unavailable
        }

        val wtioTexts = listOfNotNull(wtio21Text, wtio22Text)

        // 1) A fresh numbered warning wins over everything else.
        val storms = wtioTexts.mapNotNull { parseWarning(it, nowMillis) }
        val storm = storms.maxByOrNull { it.issuedAtMillis }
        val abio = abioText?.let { parseAbio(it, nowMillis) }
        if (storm != null) {
            return CycloneState.Active(
                storm = storm,
                advisoryText = abio?.summaryText
            )
        }

        // 2) Then a fresh formation alert.
        val alerts = wtioTexts.mapNotNull { parseFormationAlert(it, nowMillis) }
        val alert = alerts.maxByOrNull { it.issuedAtMillis }
        if (alert != null) {
            return CycloneState.FormationAlert(alert)
        }

        // 3) Then the daily advisory: content → Watch, fresh NONE → Quiet.
        if (abio != null && abio.fresh) {
            val summary = abio.summaryText
            return if (summary != null) {
                CycloneState.Watch(summaryText = summary, checkedAtMillis = nowMillis)
            } else {
                CycloneState.Quiet(checkedAtMillis = nowMillis)
            }
        }

        // Products arrived but none are fresh enough to trust.
        return CycloneState.Unavailable
    }

    // ------------------------------------------------------------------
    // Parsing (internal so unit tests can drive it with fixed clocks)
    // ------------------------------------------------------------------

    internal data class AbioResult(
        val fresh: Boolean,
        /** Cleaned Section-1 summary, or null when both summaries are NONE. */
        val summaryText: String?
    )

    private val headerTimeRegex = Regex("""^(?:ABIO10|WTIO\d{2})\s+PGTW\s+(\d{2})(\d{2})(\d{2})""", RegexOption.MULTILINE)
    private val positionRegex = Regex("""(\d{1,2}(?:\.\d+)?)\s*([NS])\s+(\d{1,3}(?:\.\d+)?)\s*([EW])""")
    private val maxWindsRegex = Regex("""MAX SUSTAINED WINDS\s*-\s*(\d+)\s*KT,\s*GUSTS\s*(\d+)\s*KT""")

    /**
     * Resolves a JTWC DDHHMM issue time to epoch millis: the most recent
     * occurrence of that day/time (UTC) that is not in the future. When the
     * parsed day is greater than today's UTC day (month rollover), the
     * candidate steps back a month until it is no longer in the future.
     */
    internal fun resolveIssueTimeMillis(day: Int, hour: Int, minute: Int, nowMillis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = nowMillis
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        var candidate = cal.timeInMillis
        var guard = 0
        while (candidate > nowMillis + 30L * 60L * 1000L && guard < 14) {
            cal.add(Calendar.MONTH, -1)
            candidate = cal.timeInMillis
            guard++
        }
        return candidate
    }

    private fun headerIssueMillis(text: String, nowMillis: Long): Long? {
        val match = headerTimeRegex.find(text) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val hour = match.groupValues[2].toIntOrNull() ?: return null
        val minute = match.groupValues[3].toIntOrNull() ?: return null
        return resolveIssueTimeMillis(day, hour, minute, nowMillis)
    }

    private fun isFresh(issuedAtMillis: Long, nowMillis: Long, windowMs: Long): Boolean {
        val age = nowMillis - issuedAtMillis
        return age >= -30L * 60L * 1000L && age <= windowMs
    }

    private fun parsePosition(match: MatchResult, latGroup: Int): CyclonePosition? {
        val latAbs = match.groupValues[latGroup].toDoubleOrNull() ?: return null
        val latHem = match.groupValues[latGroup + 1]
        val lonAbs = match.groupValues[latGroup + 2].toDoubleOrNull() ?: return null
        val lonHem = match.groupValues[latGroup + 3]
        val lat = if (latHem == "S") -latAbs else latAbs
        val lon = if (lonHem == "W") -lonAbs else lonAbs
        if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) return null
        return CyclonePosition(lat, lon)
    }

    /** Unwraps JTWC's hard-wrapped lines into flowing text. */
    internal fun cleanText(raw: String): String {
        return raw.lines()
            .joinToString(" ") { it.trim() }
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('/')
            .trim()
    }

    /**
     * Parses a numbered JTWC warning. Returns null when the product is not
     * a warning, is stale (>12h), or its subject cannot be recognized; the
     * structured fields are filled best-effort and [CycloneStorm.rawText]
     * carries the cleaned body when position/winds are missing.
     */
    internal fun parseWarning(text: String, nowMillis: Long): CycloneStorm? {
        val issuedAt = headerIssueMillis(text, nowMillis) ?: return null
        if (!isFresh(issuedAt, nowMillis, WARNING_FRESH_MS)) return null

        val subj = Regex(
            """SUBJ/TROPICAL CYCLONE\s+(\d{2}[A-Z])(?:\s*\(([^)]*)\))?\s*WARNING NR\s*(\d+)"""
        ).find(text) ?: return null
        val designator = subj.groupValues[1]
        val name = subj.groupValues[2].trim().ifBlank { null }
        val warningNumber = subj.groupValues[3].toIntOrNull()

        // Current position: the NEAR fix right after "WARNING POSITION:".
        var position: CyclonePosition? = null
        val posBlockStart = text.indexOf("WARNING POSITION:")
        if (posBlockStart >= 0) {
            val nearMatch = Regex("""---\s*NEAR\s+""" + positionRegex.pattern)
                .find(text, posBlockStart)
            if (nearMatch != null) position = parsePosition(nearMatch, 1)
        }

        // Current winds: first MAX SUSTAINED WINDS before the FORECASTS section.
        val forecastsStart = text.indexOf("FORECASTS:")
        val currentSection = if (forecastsStart >= 0) text.substring(0, forecastsStart) else text
        val windSearchFrom = if (posBlockStart >= 0) minOf(posBlockStart, currentSection.length) else 0
        val windsMatch = maxWindsRegex.find(currentSection, windSearchFrom)
            ?: maxWindsRegex.find(currentSection)
        val maxWindKt = windsMatch?.groupValues?.get(1)?.toIntOrNull()
        val gustKt = windsMatch?.groupValues?.get(2)?.toIntOrNull()

        // Movement: prefer the explicit MOVEMENT line.
        val movementText = Regex("""MOVEMENT PAST 6 HOURS\s*-\s*([0-9]{3})\s*DEGREES AT\s*(\d+)\s*KT""")
            .find(text)?.let { "${it.groupValues[1]} degrees at ${it.groupValues[2]} kt" }
            ?: Regex("""PRESENT MOVEMENT[^.]*?(\d{3})\s*DEGREES AT\s*(\d+)\s*KT""")
                .find(text)?.let { "${it.groupValues[1]} degrees at ${it.groupValues[2]} kt" }

        // Forecast fixes.
        val forecasts = mutableListOf<CycloneForecastPoint>()
        if (forecastsStart >= 0) {
            val section = text.substring(forecastsStart)
            val fixRegex = Regex(
                """(\d+)\s*HRS,\s*VALID AT:\s*(\d{2})(\d{2})(\d{2})\s*Z\s*---\s*NEAR\s+""" + positionRegex.pattern
            )
            val matches = fixRegex.findAll(section).toList()
            for ((index, m) in matches.withIndex()) {
                val fixPos = parsePosition(m, 5) ?: continue
                val hoursAhead = m.groupValues[1].toIntOrNull() ?: continue
                val fDay = m.groupValues[2].toIntOrNull() ?: continue
                val fHour = m.groupValues[3].toIntOrNull() ?: continue
                val fMin = m.groupValues[4].toIntOrNull() ?: continue
                var validAt = resolveIssueTimeMillis(fDay, fHour, fMin, nowMillis)
                var guard = 0
                while (validAt < issuedAt - 60L * 60L * 1000L && guard < 14) {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                    cal.timeInMillis = validAt
                    cal.add(Calendar.MONTH, 1)
                    validAt = cal.timeInMillis
                    guard++
                }
                val windowEnd = matches.getOrNull(index + 1)?.range?.first ?: section.length
                val windMatch = maxWindsRegex.find(section, m.range.last + 1)
                    ?.takeIf { it.range.first < windowEnd }
                forecasts.add(
                    CycloneForecastPoint(
                        hoursAhead = hoursAhead,
                        validAtMillis = validAt,
                        position = fixPos,
                        maxWindKt = windMatch?.groupValues?.get(1)?.toIntOrNull(),
                        gustKt = windMatch?.groupValues?.get(2)?.toIntOrNull()
                    )
                )
            }
        }

        val rawText = if (position == null || maxWindKt == null) {
            val rmks = text.substringAfter("RMKS/", text)
            cleanText(rmks).take(4000).ifBlank { null }
        } else {
            null
        }

        return CycloneStorm(
            designator = designator,
            name = name,
            warningNumber = warningNumber,
            issuedAtMillis = issuedAt,
            position = position,
            maxWindKt = maxWindKt,
            gustKt = gustKt,
            movementText = movementText,
            forecasts = forecasts,
            rawText = rawText
        )
    }

    /**
     * Parses a Tropical Cyclone Formation Alert. Returns null when the
     * product is not a TCFA or is stale (>36h).
     */
    internal fun parseFormationAlert(text: String, nowMillis: Long): CycloneFormationAlert? {
        if (!text.contains("FORMATION ALERT")) return null
        val issuedAt = headerIssueMillis(text, nowMillis) ?: return null
        if (!isFresh(issuedAt, nowMillis, TCFA_FRESH_MS)) return null

        val investId = Regex("""SUBJ/TROPICAL CYCLONE FORMATION ALERT\s*\(\s*(?:INVEST\s*)?(\d{2}[A-Z])\s*\)""")
            .find(text)?.groupValues?.get(1)
            ?: Regex("""INVEST\s+(\d{2}[A-Z])""").find(text)?.groupValues?.get(1)

        val formationMatch = Regex("""FROM\s+""" + positionRegex.pattern + """\s+TO\s+""" + positionRegex.pattern)
            .find(text)
        val formationFrom = formationMatch?.let { parsePosition(it, 1) }
        val formationTo = formationMatch?.let { parsePosition(it, 5) }

        val windMatch = Regex("""WINDS IN THE AREA ARE ESTIMATED TO BE\s+(\d+)\s+TO\s+(\d+)\s+KNOTS""").find(text)
            ?: Regex("""MAXIMUM SUSTAINED SURFACE WINDS ARE ESTIMATED AT\s+(\d+)\s+TO\s+(\d+)\s+KNOTS""").find(text)
        val windMinKt = windMatch?.groupValues?.get(1)?.toIntOrNull()
        val windMaxKt = windMatch?.groupValues?.get(2)?.toIntOrNull()

        val center = Regex("""LOCATED\s+NEAR\s+""" + positionRegex.pattern).find(text)
            ?.let { parsePosition(it, 1) }
            ?: Regex("""IS NOW LOCATED NEAR\s+""" + positionRegex.pattern).find(text)
                ?.let { parsePosition(it, 1) }

        val movementText = Regex("""SYSTEM IS MOVING\s+([A-Z][A-Z\- ]*?)\s+AT\s+(\d+)\s+KNOTS""")
            .find(text)?.let {
                val direction = it.groupValues[1].trim().lowercase()
                    .replaceFirstChar { c -> c.uppercase() }
                "Moving $direction at ${it.groupValues[2]} kt"
            }

        val developmentPotential = Regex(
            """POTENTIAL FOR THE DEVELOPMENT OF A SIGNIFICANT TROPICAL CYCLONE\s+WITHIN THE NEXT 24 HOURS IS\s+(?:UPGRADED TO\s+)?(HIGH|MEDIUM|LOW)"""
        ).find(text.replace(Regex("""\s+"""), " "))?.groupValues?.get(1)

        val remarksRaw = text.substringAfter("2. REMARKS:", "")
            .substringBefore("3. THIS ALERT")
        val summaryText = cleanText(remarksRaw.ifBlank { text.substringAfter("RMKS/", text) })
            .take(4000)

        return CycloneFormationAlert(
            investId = investId,
            issuedAtMillis = issuedAt,
            center = center,
            windMinKt = windMinKt,
            windMaxKt = windMaxKt,
            formationFrom = formationFrom,
            formationTo = formationTo,
            movementText = movementText,
            developmentPotential = developmentPotential,
            summaryText = summaryText
        )
    }

    /**
     * Parses ABIO10 Section 1 (North Indian Ocean only; the South Indian
     * Ocean section is out of scope and ignored).
     */
    internal fun parseAbio(text: String, nowMillis: Long): AbioResult? {
        val issuedAt = headerIssueMillis(text, nowMillis) ?: return null
        val fresh = isFresh(issuedAt, nowMillis, ABIO_FRESH_MS)

        val sectionStart = text.indexOf("1. NORTH INDIAN OCEAN AREA")
        if (sectionStart < 0) return AbioResult(fresh = fresh, summaryText = null)
        val sectionEnd = text.indexOf("2. SOUTH INDIAN OCEAN AREA", sectionStart)
        val section = if (sectionEnd > sectionStart) {
            text.substring(sectionStart, sectionEnd)
        } else {
            text.substring(sectionStart)
        }

        fun summaryAfter(label: String, nextLabel: String): String? {
            val start = section.indexOf(label)
            if (start < 0) return null
            val contentStart = start + label.length
            val end = section.indexOf(nextLabel, contentStart)
            val raw = if (end > contentStart) section.substring(contentStart, end) else section.substring(contentStart)
            val cleaned = cleanText(raw)
            if (cleaned.isBlank() || cleaned.equals("NONE.", ignoreCase = true) ||
                cleaned.startsWith("NONE.", ignoreCase = true) && cleaned.length <= 6
            ) {
                return null
            }
            return cleaned
        }

        val cycloneSummary = summaryAfter("A. TROPICAL CYCLONE SUMMARY:", "B. TROPICAL DISTURBANCE SUMMARY:")
        val disturbanceSummary = summaryAfter("B. TROPICAL DISTURBANCE SUMMARY:", "C. SUBTROPICAL")

        val parts = mutableListOf<String>()
        if (cycloneSummary != null) parts.add("Tropical cyclone summary: $cycloneSummary")
        if (disturbanceSummary != null) parts.add("Disturbance summary: $disturbanceSummary")
        val combined = if (parts.isEmpty()) null else parts.joinToString("\n\n").take(4000)
        return AbioResult(fresh = fresh, summaryText = combined)
    }
}
