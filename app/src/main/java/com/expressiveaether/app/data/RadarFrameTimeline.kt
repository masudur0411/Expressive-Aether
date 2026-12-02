package com.expressiveaether.app.data

/**
 * Pure helpers for the restored Weather Radar screen: turns a
 * [RainViewerResponse] (as fetched by [RainViewerRepository]) into the
 * single chronological frame list the animation plays, and builds the
 * tile URL template for one frame.
 *
 * Tile URL shape (RainViewer public API):
 *   {host}{path}/256/{z}/{x}/{y}/{color}/{options}.png
 * with colour scheme 2 ("Universal Blue") and options "1_1"
 * (smooth + snow) as the radar screen's fixed presentation.
 */
object RadarFrameTimeline {

    /** RainViewer colour scheme used by the radar screen (Universal Blue). */
    const val COLOR_SCHEME = 2

    /** RainViewer tile options: smooth (1) + show snow (1). */
    const val TILE_OPTIONS = "1_1"

    /** Tile size the radar source requests. */
    const val TILE_SIZE = 256

    /**
     * Merges past (observed) and nowcast (forecast) frames into one list
     * sorted by frame time. Nowcast frames are flagged [RadarFrame.isForecast].
     * If a timestamp appears in both lists the observed (past) frame wins;
     * remaining duplicates by timestamp are dropped.
     */
    fun mergeFrames(response: RainViewerResponse): List<RadarFrame> =
        mergeFrames(response.radar.past, response.radar.nowcast)

    fun mergeFrames(past: List<RadarFrame>, nowcast: List<RadarFrame>): List<RadarFrame> {
        val observed = past.map { it.copy(isForecast = false) }
        val forecast = nowcast.map { it.copy(isForecast = true) }
        return (observed + forecast)
            .distinctBy { it.time }
            .sortedBy { it.time }
    }

    /**
     * Tile URL template for [frame] on [host] (the `{z}/{x}/{y}` placeholders
     * are left for the map SDK to substitute per tile).
     */
    fun tileUrl(host: String, frame: RadarFrame, colorScheme: Int = COLOR_SCHEME): String {
        val base = host.trim().trimEnd('/')
        return "$base${frame.path}/$TILE_SIZE/{z}/{x}/{y}/$colorScheme/$TILE_OPTIONS.png"
    }
}
