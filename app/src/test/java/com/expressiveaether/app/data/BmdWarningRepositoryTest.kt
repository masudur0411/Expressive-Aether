package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BmdWarningRepositoryTest {

    // "Now" for the state tests: 2026-12-02 12:00 in Asia/Dhaka
    // (2026-12-02 06:00 UTC) — the day the fixtures were captured.
    private val nowMillis = 1_796_191_200_000L

    // Trimmed from the real Inland Riverport Warning page captured
    // 2026-12-02: the current bulletin sits in the document frame's src
    // (and a download href) — /file/2026/12/02/pdf/213098.pdf. Every page
    // also references the shared site image 206117.jpeg, which must never
    // be mistaken for a bulletin.
    private val inlandHtml = """
<html><body>
<img src="/file/2026/07/01/jpeg/206117.jpeg">
<div class="fwrap "><div id="docFrame" view="" class="myIframe iframeWait" src="https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf" dataurl="https://docs.google.com/viewer?url=https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf&embedded=true"></div>
<a href="https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf">Download</a></div>
</body></html>
""".trimIndent()

    // Trimmed from the real Signals page captured 2026-12-02: its last
    // bulletin is a leftover from 2020 and must be rejected as stale.
    private val signalsHtml = """
<html><body>
<img src="/file/2026/07/01/jpeg/206117.jpeg">
<embed src="https://server6.bmd.gov.bd/file/2020/06/11/pdf/97517.pdf">
<a href="https://server6.bmd.gov.bd/file/2020/06/11/pdf/97517.pdf">Download</a>
</body></html>
""".trimIndent()

    // Trimmed from the real Marine Warning page captured 2026-12-02: its
    // last bulletin is a leftover from 2024 and must be rejected as stale.
    private val marineHtml = """
<html><body>
<img src="/file/2026/07/01/jpeg/206117.jpeg">
<embed src="https://server6.bmd.gov.bd/file/2024/08/09/pdf/171219.pdf">
<a href="https://server6.bmd.gov.bd/file/2024/08/09/pdf/171219.pdf">Download</a>
</body></html>
""".trimIndent()

    // Trimmed from the real Fog Warning page captured 2026-12-02: no
    // bulletin at all — only the shared image and Google Drive links.
    private val fogHtml = """
<html><body>
<img src="/file/2026/07/01/jpeg/206117.jpeg">
<a href="https://drive.google.com/file/d/12b7p2GctW-ZYqnEhKyrVy0PIM4dpC2cC/view?usp=sharing">Drive</a>
</body></html>
""".trimIndent()

    private fun page(slug: String) = BmdWarningRepository.PAGES.first { it.slug == slug }

    private fun result(slug: String, html: String?) =
        BmdWarningRepository.BmdPageResult(page(slug), html)

    private fun htmlWithPdf(datePath: String, id: Int) =
        """<embed src="https://server6.bmd.gov.bd/file/$datePath/pdf/$id.pdf">"""

    @Test
    fun `extractPdfUrls finds the embedded bulletin and ignores images and drive links`() {
        assertEquals(
            listOf("https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf"),
            BmdWarningRepository.extractPdfUrls(inlandHtml)
        )
        assertEquals(
            listOf("https://server6.bmd.gov.bd/file/2020/06/11/pdf/97517.pdf"),
            BmdWarningRepository.extractPdfUrls(signalsHtml)
        )
        assertTrue(BmdWarningRepository.extractPdfUrls(fogHtml).isEmpty())
    }

    @Test
    fun `extractPdfUrls prefers src over href when they differ`() {
        val html = """
<embed src="https://server6.bmd.gov.bd/file/2026/12/01/pdf/111.pdf">
<a href="https://server6.bmd.gov.bd/file/2026/12/02/pdf/222.pdf">Download</a>
""".trimIndent()
        assertEquals(
            listOf("https://server6.bmd.gov.bd/file/2026/12/01/pdf/111.pdf"),
            BmdWarningRepository.extractPdfUrls(html)
        )
        // With no src match, href is the fallback.
        val hrefOnly = """<a href="/file/2026/12/02/pdf/333.pdf">Download</a>"""
        assertEquals(
            listOf("https://server6.bmd.gov.bd/file/2026/12/02/pdf/333.pdf"),
            BmdWarningRepository.extractPdfUrls(hrefOnly)
        )
    }

    @Test
    fun `bulletin dates parse from the file path`() {
        assertEquals(
            20789L,
            BmdWarningRepository.parseBulletinDateEpochDay(
                "https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf"
            )
        )
        assertEquals(
            18424L,
            BmdWarningRepository.parseBulletinDateEpochDay(
                "https://server6.bmd.gov.bd/file/2020/06/11/pdf/97517.pdf"
            )
        )
        // Images and impossible dates are not bulletins.
        assertEquals(
            null,
            BmdWarningRepository.parseBulletinDateEpochDay(
                "https://server6.bmd.gov.bd/file/2026/07/01/jpeg/206117.jpeg"
            )
        )
        assertEquals(
            null,
            BmdWarningRepository.parseBulletinDateEpochDay(
                "https://server6.bmd.gov.bd/file/2026/13/40/pdf/1.pdf"
            )
        )
        // "Today" for the fixed now is 2026-12-02 in Dhaka time.
        assertEquals(20789L, BmdWarningRepository.todayEpochDayInDhaka(nowMillis))
    }

    @Test
    fun `freshness window is three days`() {
        val today = 20789L // 2026-12-02
        assertTrue(BmdWarningRepository.isFresh(today, today))
        assertTrue(BmdWarningRepository.isFresh(today - 3, today)) // 2026-11-29 still current
        assertTrue(!BmdWarningRepository.isFresh(today - 4, today)) // 2026-11-28 is stale
        assertTrue(!BmdWarningRepository.isFresh(18424L, today)) // the 2020 Signals leftover
    }

    @Test
    fun `buildState keeps todays riverport bulletin`() {
        val state = BmdWarningRepository.buildState(
            listOf(result("Inland-Riverport-Warning", inlandHtml)),
            nowMillis
        )
        assertTrue(state is BmdWarningState.BulletinsPresent)
        state as BmdWarningState.BulletinsPresent
        assertEquals(1, state.bulletins.size)
        assertEquals("Inland-Riverport-Warning", state.top.slug)
        assertEquals("Inland Riverport Warning", state.top.title)
        assertEquals(
            "https://server6.bmd.gov.bd/file/2026/12/02/pdf/213098.pdf",
            state.top.pdfUrl
        )
        assertEquals("https://bmd.gov.bd/p/Inland-Riverport-Warning", state.top.pageUrl)
        assertEquals(20789L, state.top.dateEpochDay)
        assertEquals(nowMillis, state.checkedAtMillis)
    }

    @Test
    fun `buildState rejects the stale 2020 and 2024 leftovers and stays quiet`() {
        val state = BmdWarningRepository.buildState(
            listOf(
                result("Signals", signalsHtml),
                result("Marine-Warning", marineHtml),
                result("Fog-Warning", fogHtml)
            ),
            nowMillis
        )
        assertTrue(state is BmdWarningState.Quiet)
        state as BmdWarningState.Quiet
        assertEquals(nowMillis, state.checkedAtMillis)
    }

    @Test
    fun `buildState is unavailable only when every page failed`() {
        val allFailed = BmdWarningRepository.buildState(
            listOf(result("Signals", null), result("Marine-Warning", null)),
            nowMillis
        )
        assertTrue(allFailed is BmdWarningState.Unavailable)

        // One page answering (even with no bulletin) is enough for Quiet.
        val oneAnswered = BmdWarningRepository.buildState(
            listOf(result("Signals", null), result("Fog-Warning", fogHtml)),
            nowMillis
        )
        assertTrue(oneAnswered is BmdWarningState.Quiet)
    }

    @Test
    fun `buildState orders bulletins by priority and picks the newest per page`() {
        val freshMarine = htmlWithPdf("2026/12/01", 900)
        val freshSpecial = htmlWithPdf("2026/11/30", 901)
        // A page carrying two PDFs keeps only the newer one.
        val inlandTwo = """
<embed src="https://server6.bmd.gov.bd/file/2026/11/29/pdf/902.pdf">
<embed src="https://server6.bmd.gov.bd/file/2026/12/02/pdf/903.pdf">
""".trimIndent()
        val state = BmdWarningRepository.buildState(
            listOf(
                result("Inland-Riverport-Warning", inlandTwo),
                result("Marine-Warning", freshMarine),
                result("Special-Weather-Bulletin", freshSpecial)
            ),
            nowMillis
        )
        assertTrue(state is BmdWarningState.BulletinsPresent)
        state as BmdWarningState.BulletinsPresent
        // Priority order: Special Weather Bulletin, Marine, Inland —
        // regardless of the order results were supplied in.
        assertEquals(
            listOf("Special-Weather-Bulletin", "Marine-Warning", "Inland-Riverport-Warning"),
            state.bulletins.map { it.slug }
        )
        assertEquals("Special-Weather-Bulletin", state.top.slug)
        val inland = state.bulletins.first { it.slug == "Inland-Riverport-Warning" }
        assertEquals(
            "https://server6.bmd.gov.bd/file/2026/12/02/pdf/903.pdf",
            inland.pdfUrl
        )
    }
}
