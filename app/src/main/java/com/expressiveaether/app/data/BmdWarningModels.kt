package com.expressiveaether.app.data

/**
 * Expressive Aether — BMD warning bulletin models (Bangladesh).
 *
 * The Bangladesh Meteorological Department (BMD) is Bangladesh's official
 * weather authority. It has no public API: warnings are published as PDF
 * bulletins on bmd.gov.bd warning pages. Each bulletin's publication date
 * is carried in its file path (/file/YYYY/MM/DD/pdf/<id>.pdf), which is
 * what [BmdBulletin.dateEpochDay] is parsed from.
 */

/** One BMD warning bulletin that is still current. */
data class BmdBulletin(
    /** BMD warning-page slug, e.g. "Inland-Riverport-Warning". */
    val slug: String,
    /** Human-readable bulletin title, e.g. "Inland Riverport Warning". */
    val title: String,
    /** The BMD warning page the bulletin was found on. */
    val pageUrl: String,
    /** Direct URL of BMD's own PDF document. */
    val pdfUrl: String,
    /** Publication date as days since 1970-01-01 (from the PDF path). */
    val dateEpochDay: Long
)

/** The sealed BMD Warnings state surfaced to the UI. */
sealed interface BmdWarningState {
    /** BMD was reached, but no warning page carries a current bulletin. */
    data class Quiet(val checkedAtMillis: Long) : BmdWarningState

    /** One or more current bulletins, in display priority order. */
    data class BulletinsPresent(
        val bulletins: List<BmdBulletin>,
        /** The highest-priority bulletin (first of [bulletins]). */
        val top: BmdBulletin,
        val checkedAtMillis: Long
    ) : BmdWarningState

    /** No BMD page could be fetched at all. Never an error UI. */
    data object Unavailable : BmdWarningState
}
