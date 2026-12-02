package com.expressiveaether.app.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Expressive Aether — Bangladesh weather warnings via BMD bulletins.
 *
 * The Bangladesh Meteorological Department (BMD), Government of
 * Bangladesh, is the official weather authority for Bangladesh. It offers
 * no public API — its warnings are published as PDF bulletins embedded in
 * the warning pages of bmd.gov.bd (which redirects to
 * server6.bmd.gov.bd; the app HTTP stack follows the redirect).
 *
 * Each warning page carries at most one current bulletin: a PDF whose URL
 * contains its publication date (/file/YYYY/MM/DD/pdf/<id>.pdf). Pages
 * only "light up" when BMD publishes — between events they keep whatever
 * old file was last posted (or none), so a bulletin is only treated as
 * current when its date is at most [MAX_BULLETIN_AGE_DAYS] days old in
 * Bangladesh time. The bulletins themselves are displayed unmodified in
 * the detail screen. Nothing in here ever throws to the UI.
 */
object BmdWarningRepository {
    private const val TAG = "BmdWarningRepository"
    private const val BASE_URL = "https://bmd.gov.bd"
    private const val FALLBACK_HOST = "https://server6.bmd.gov.bd"

    /** Bulletins older than this (in Asia/Dhaka days) are stale leftovers. */
    internal const val MAX_BULLETIN_AGE_DAYS = 3L

    private const val CACHE_TTL_MS = 30 * 60 * 1000L

    /** One BMD warning page: its slug and the title shown in the app. */
    internal data class BmdPage(val slug: String, val title: String)

    /**
     * The warning pages, in display priority order: the special bulletin
     * and the port signals first (they carry cyclone-class warnings),
     * then the marine and riverport warnings, then the rest.
     */
    internal val PAGES: List<BmdPage> = listOf(
        BmdPage("Special-Weather-Bulletin", "Special Weather Bulletin"),
        BmdPage("Signals", "Port Signals"),
        BmdPage("Marine-Warning", "Marine Warning"),
        BmdPage("Inland-Riverport-Warning", "Inland Riverport Warning"),
        BmdPage("Heavy-Rainfall-Warning", "Heavy Rainfall Warning"),
        BmdPage("Fog-Warning", "Fog Warning"),
        BmdPage("Heat-Wave-Warning", "Heat Wave Warning"),
        BmdPage("Kalbaishakhi-Warning", "Kalbaishakhi (Nor'wester) Warning"),
        BmdPage("Lightning-Warning", "Lightning Warning"),
        BmdPage("Landslide-Warning", "Landslide Warning")
    )

    fun pageUrl(slug: String): String = "$BASE_URL/p/$slug"

    @Volatile
    private var cachedState: BmdWarningState? = null
    @Volatile
    private var cacheTimeMillis: Long = 0L
    private val fetchMutex = Mutex()

    /** The fetch result for one warning page (null html = fetch failed). */
    internal data class BmdPageResult(val page: BmdPage, val html: String?)

    suspend fun fetchWarnings(forceFresh: Boolean = false): BmdWarningState =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cached = cachedState
            if (!forceFresh && cached != null && cacheTimeMillis > 0L &&
                (now - cacheTimeMillis) < CACHE_TTL_MS
            ) {
                return@withContext cached
            }
            try {
                fetchMutex.withLock {
                    val innerCached = cachedState
                    val innerNow = System.currentTimeMillis()
                    if (!forceFresh && innerCached != null && cacheTimeMillis > 0L &&
                        (innerNow - cacheTimeMillis) < CACHE_TTL_MS
                    ) {
                        return@withLock innerCached
                    }
                    val results = coroutineScope {
                        PAGES.map { page ->
                            async {
                                BmdPageResult(
                                    page,
                                    AppHttpClient.getTextOrNull(
                                        pageUrl(page.slug), timeoutMs = 15_000L
                                    )
                                )
                            }
                        }.awaitAll()
                    }
                    val state = buildState(results, System.currentTimeMillis())
                    if (state !is BmdWarningState.Unavailable) {
                        cachedState = state
                        cacheTimeMillis = System.currentTimeMillis()
                    }
                    state
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "BMD warnings fetch failed: ${e.message}")
                cachedState ?: BmdWarningState.Unavailable
            }
        }

    /** Downloads a bulletin's PDF bytes (for in-app rendering). */
    suspend fun fetchPdfBytes(pdfUrl: String): ByteArray? =
        AppHttpClient.getBytesOrNull(
            pdfUrl, timeoutMs = 20_000L, maxBytes = 15L * 1024L * 1024L
        )

    // ------------------------------------------------------------------
    // State building (internal so unit tests can drive it)
    // ------------------------------------------------------------------

    internal fun buildState(results: List<BmdPageResult>, nowMillis: Long): BmdWarningState {
        if (results.all { it.html == null }) return BmdWarningState.Unavailable
        val today = todayEpochDayInDhaka(nowMillis)
        val priorityIndex = PAGES.mapIndexed { index, page -> page.slug to index }.toMap()
        val bulletins = results.mapNotNull { result ->
            val html = result.html ?: return@mapNotNull null
            val dated = extractPdfUrls(html).mapNotNull { url ->
                parseBulletinDateEpochDay(url)?.let { url to it }
            }
            val newest = dated.maxByOrNull { it.second } ?: return@mapNotNull null
            if (!isFresh(newest.second, today)) return@mapNotNull null
            BmdBulletin(
                slug = result.page.slug,
                title = result.page.title,
                pageUrl = pageUrl(result.page.slug),
                pdfUrl = newest.first,
                dateEpochDay = newest.second
            )
        }.sortedBy { priorityIndex[it.slug] ?: Int.MAX_VALUE }
        return if (bulletins.isEmpty()) {
            BmdWarningState.Quiet(nowMillis)
        } else {
            BmdWarningState.BulletinsPresent(bulletins, bulletins.first(), nowMillis)
        }
    }

    /** A bulletin is current when it is at most [MAX_BULLETIN_AGE_DAYS]
     *  days old (future-dated files, which BMD does not produce, count
     *  as current rather than being hidden). */
    internal fun isFresh(dateEpochDay: Long, todayEpochDay: Long): Boolean =
        dateEpochDay >= todayEpochDay - MAX_BULLETIN_AGE_DAYS

    // ------------------------------------------------------------------
    // HTML / URL parsing (internal so unit tests can drive it)
    // ------------------------------------------------------------------

    private val PDF_PATH_REGEX =
        Regex("""/file/(\d{4})/(\d{2})/(\d{2})/pdf/(\d+)\.pdf""")
    private val SRC_ATTR_REGEX =
        Regex("""src\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val HREF_ATTR_REGEX =
        Regex("""href\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)

    /**
     * Extracts bulletin PDF URLs from a BMD warning page. The current
     * bulletin is embedded via a `src` attribute (the page's document
     * frame), so src matches win; href matches are the fallback. Only
     * .pdf files under /file/YYYY/MM/DD/pdf/ count — the site-wide images
     * and external links on every page never match.
     */
    internal fun extractPdfUrls(html: String): List<String> {
        fun from(attrRegex: Regex): List<String> =
            attrRegex.findAll(html)
                .mapNotNull { normalizePdfUrl(it.groupValues[1]) }
                .distinct()
                .toList()
        val fromSrc = from(SRC_ATTR_REGEX)
        if (fromSrc.isNotEmpty()) return fromSrc
        return from(HREF_ATTR_REGEX)
    }

    /** Rebuilds an absolute PDF URL from any attribute value containing a
     *  bulletin path (handles relative values and viewer-wrapped ones). */
    internal fun normalizePdfUrl(raw: String): String? {
        val match = PDF_PATH_REGEX.find(raw) ?: return null
        val host = if (raw.startsWith("http://") || raw.startsWith("https://")) {
            val afterScheme = raw.substringAfter("://")
            "https://" + afterScheme.substringBefore("/")
        } else {
            FALLBACK_HOST
        }
        return host + match.value
    }

    /** Parses the publication date out of a bulletin PDF URL. */
    internal fun parseBulletinDateEpochDay(pdfUrl: String): Long? {
        val match = PDF_PATH_REGEX.find(pdfUrl) ?: return null
        return epochDayOfCivil(
            match.groupValues[1].toIntOrNull() ?: return null,
            match.groupValues[2].toIntOrNull() ?: return null,
            match.groupValues[3].toIntOrNull() ?: return null
        )
    }

    /** Days since 1970-01-01 for a civil date; null for impossible dates. */
    internal fun epochDayOfCivil(year: Int, month: Int, day: Int): Long? {
        val text = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            fmt.isLenient = false
            val date = fmt.parse(text) ?: return null
            if (fmt.format(date) != text) null else date.time / 86_400_000L
        } catch (_: Exception) {
            null
        }
    }

    /** Today's date in Bangladesh (Asia/Dhaka), as an epoch day. */
    internal fun todayEpochDayInDhaka(nowMillis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka"))
        cal.timeInMillis = nowMillis
        return epochDayOfCivil(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        ) ?: (nowMillis / 86_400_000L)
    }
}
