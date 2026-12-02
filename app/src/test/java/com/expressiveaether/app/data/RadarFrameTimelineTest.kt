package com.expressiveaether.app.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadarFrameTimelineTest {

    private val json = Json { ignoreUnknownKeys = true }

    // Fixture shaped like the real GET https://api.rainviewer.com/public/weather-maps.json
    // response: past frames every 10 min, then nowcast frames; the boundary
    // timestamp 1796199600 appears in BOTH lists (as the real API does).
    // An extra unknown top-level key ("satellite") mirrors the real payload.
    private val weatherMapsJson = """
{
  "version": "2.0",
  "generated": 1796200060,
  "host": "https://tilecache.rainviewer.com",
  "radar": {
    "past": [
      { "time": 1796198400, "path": "/v2/radar/aaa111" },
      { "time": 1796199000, "path": "/v2/radar/bbb222" },
      { "time": 1796199600, "path": "/v2/radar/ccc333" }
    ],
    "nowcast": [
      { "time": 1796199600, "path": "/v2/radar/ccc333" },
      { "time": 1796200200, "path": "/v2/radar/ddd444" },
      { "time": 1796200800, "path": "/v2/radar/eee555" }
    ]
  },
  "satellite": { "infrared": [] }
}
""".trimIndent()

    private fun parse(fixture: String): RainViewerResponse =
        json.decodeFromString<RainViewerResponse>(fixture)

    @Test
    fun `merge combines past and nowcast in time order and flags forecasts`() {
        val merged = RadarFrameTimeline.mergeFrames(parse(weatherMapsJson))

        assertEquals(5, merged.size)
        assertEquals(
            listOf(1796198400L, 1796199000L, 1796199600L, 1796200200L, 1796200800L),
            merged.map { it.time }
        )
        assertFalse(merged[0].isForecast)
        assertFalse(merged[1].isForecast)
        assertFalse(merged[2].isForecast)
        assertTrue(merged[3].isForecast)
        assertTrue(merged[4].isForecast)
    }

    @Test
    fun `merge drops the duplicate boundary timestamp keeping the observed frame`() {
        val merged = RadarFrameTimeline.mergeFrames(parse(weatherMapsJson))

        val boundary = merged.filter { it.time == 1796199600L }
        assertEquals(1, boundary.size)
        assertFalse(boundary.single().isForecast)
        assertEquals("/v2/radar/ccc333", boundary.single().path)
    }

    @Test
    fun `merge sorts unsorted input`() {
        val past = listOf(
            RadarFrame(time = 300L, path = "/v2/radar/c"),
            RadarFrame(time = 100L, path = "/v2/radar/a")
        )
        val nowcast = listOf(
            RadarFrame(time = 200L, path = "/v2/radar/b")
        )
        val merged = RadarFrameTimeline.mergeFrames(past, nowcast)
        assertEquals(listOf(100L, 200L, 300L), merged.map { it.time })
        assertTrue(merged[1].isForecast)
    }

    @Test
    fun `merge of empty response is empty`() {
        val merged = RadarFrameTimeline.mergeFrames(RainViewerResponse())
        assertTrue(merged.isEmpty())
    }

    @Test
    fun `tileUrl builds the RainViewer template for a frame`() {
        val frame = RadarFrame(time = 1796199600L, path = "/v2/radar/ccc333")
        assertEquals(
            "https://tilecache.rainviewer.com/v2/radar/ccc333/256/{z}/{x}/{y}/2/1_1.png",
            RadarFrameTimeline.tileUrl("https://tilecache.rainviewer.com", frame)
        )
    }

    @Test
    fun `tileUrl tolerates a trailing slash on the host`() {
        val frame = RadarFrame(time = 1796199600L, path = "/v2/radar/ccc333")
        assertEquals(
            "https://tilecache.rainviewer.com/v2/radar/ccc333/256/{z}/{x}/{y}/2/1_1.png",
            RadarFrameTimeline.tileUrl("https://tilecache.rainviewer.com/", frame)
        )
    }
}
