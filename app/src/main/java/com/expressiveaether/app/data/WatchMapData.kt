package com.expressiveaether.app.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

/**
 * Expressive Aether — pure data layer for the Cyclone/Flood detail maps.
 *
 * Converts Cyclone Watch and Flood Watch models into a small, MapLibre-free
 * overlay description (points + polylines) plus GeoJSON strings and camera
 * bounds, so all of it is unit-testable on the JVM. The Compose/MapLibre
 * rendering lives in ui/components/WatchMap.kt.
 *
 * Colours are hex strings chosen to stay readable on both the street style
 * and satellite imagery.
 */

/** Visual role of a map point; drives its circle radius. */
enum class WatchMapPointRole {
    NORMAL,
    HIGHLIGHT,
    CITY
}

/** One labelled point on a watch map. */
data class WatchMapPoint(
    val lat: Double,
    val lon: Double,
    val label: String,
    val colorHex: String,
    val role: WatchMapPointRole = WatchMapPointRole.NORMAL
) {
    /** Circle radius in dp-like units, by role. */
    val radius: Double
        get() = when (role) {
            WatchMapPointRole.NORMAL -> 6.0
            WatchMapPointRole.HIGHLIGHT -> 10.0
            WatchMapPointRole.CITY -> 9.0
        }
}

/** One polyline on a watch map; [coords] are (lat, lon) pairs in order. */
data class WatchMapLine(
    val coords: List<Pair<Double, Double>>,
    val colorHex: String,
    val dashed: Boolean
)

/** Everything a watch map draws for one dataset. */
data class WatchMapOverlay(
    val points: List<WatchMapPoint>,
    val lines: List<WatchMapLine>
)

/** Lat/lon bounds (degrees) for fitting the camera around a set of points. */
data class WatchMapBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double
)

object WatchMapData {

    // Palette — readable on street tiles and satellite imagery alike.
    const val COLOR_CYCLONE_CURRENT = "#D32F2F"
    const val COLOR_CYCLONE_FORECAST = "#5E35B1"
    const val COLOR_TCFA = "#E65100"
    const val COLOR_FLOOD_NORMAL = "#2E7D32"
    const val COLOR_FLOOD_WARNING = "#FB8C00"
    const val COLOR_FLOOD_ABOVE_DANGER = "#C62828"
    const val COLOR_CITY = "#1565C0"

    /** Map colour for an FFWC station status. */
    fun floodStatusColor(status: FloodStatus): String = when (status) {
        FloodStatus.NORMAL -> COLOR_FLOOD_NORMAL
        FloodStatus.WARNING -> COLOR_FLOOD_WARNING
        FloodStatus.ABOVE_DANGER -> COLOR_FLOOD_ABOVE_DANGER
    }

    /**
     * Overlay for an active storm: the current position as a highlighted
     * point, each forecast fix as a point, and the forecast path as a dashed
     * line starting at the current position. JTWC warnings carry a single
     * observed fix, so there is no observed polyline to draw. Returns null
     * when the storm has no coordinates at all.
     */
    fun cycloneOverlay(storm: CycloneStorm): WatchMapOverlay? {
        val points = mutableListOf<WatchMapPoint>()
        val lines = mutableListOf<WatchMapLine>()

        storm.position?.let { pos ->
            points += WatchMapPoint(
                lat = pos.lat,
                lon = pos.lon,
                label = "Now",
                colorHex = COLOR_CYCLONE_CURRENT,
                role = WatchMapPointRole.HIGHLIGHT
            )
        }
        storm.forecasts.forEach { fix ->
            points += WatchMapPoint(
                lat = fix.position.lat,
                lon = fix.position.lon,
                label = "+${fix.hoursAhead}h",
                colorHex = COLOR_CYCLONE_FORECAST
            )
        }

        val track = mutableListOf<Pair<Double, Double>>()
        storm.position?.let { track += it.lat to it.lon }
        storm.forecasts.forEach { track += it.position.lat to it.position.lon }
        if (track.size >= 2) {
            lines += WatchMapLine(
                coords = track,
                colorHex = COLOR_CYCLONE_FORECAST,
                dashed = true
            )
        }

        if (points.isEmpty()) return null
        return WatchMapOverlay(points = points, lines = lines)
    }

    /**
     * Overlay for a formation alert: the circulation center as a highlighted
     * point, and the formation area as a solid line between its endpoints
     * (with endpoint dots). Returns null when the alert has no coordinates.
     */
    fun formationOverlay(alert: CycloneFormationAlert): WatchMapOverlay? {
        val points = mutableListOf<WatchMapPoint>()
        val lines = mutableListOf<WatchMapLine>()

        alert.center?.let { center ->
            points += WatchMapPoint(
                lat = center.lat,
                lon = center.lon,
                label = alert.investId?.let { "Invest $it" } ?: "Center",
                colorHex = COLOR_TCFA,
                role = WatchMapPointRole.HIGHLIGHT
            )
        }
        val from = alert.formationFrom
        val to = alert.formationTo
        if (from != null && to != null) {
            points += WatchMapPoint(from.lat, from.lon, "Formation area", COLOR_TCFA)
            points += WatchMapPoint(to.lat, to.lon, "Formation area", COLOR_TCFA)
            lines += WatchMapLine(
                coords = listOf(from.lat to from.lon, to.lat to to.lon),
                colorHex = COLOR_TCFA,
                dashed = false
            )
        }

        if (points.isEmpty()) return null
        return WatchMapOverlay(points = points, lines = lines)
    }

    /**
     * Overlay for the flood detail screen: the selected city as a distinct
     * point plus one point per station, coloured by status and labelled with
     * the station name.
     */
    fun floodOverlay(stations: List<FloodStation>, city: City): WatchMapOverlay {
        val points = mutableListOf<WatchMapPoint>()
        points += WatchMapPoint(
            lat = city.latitude,
            lon = city.longitude,
            label = city.nameEn.ifBlank { city.name },
            colorHex = COLOR_CITY,
            role = WatchMapPointRole.CITY
        )
        stations.forEach { station ->
            points += WatchMapPoint(
                lat = station.lat,
                lon = station.lon,
                label = station.name,
                colorHex = floodStatusColor(station.status)
            )
        }
        return WatchMapOverlay(points = points, lines = emptyList())
    }

    /** GeoJSON FeatureCollection of point features for [points]. */
    fun pointsGeoJson(points: List<WatchMapPoint>): String {
        val features = JSONArray()
        points.forEach { point ->
            val properties = JSONObject()
                .put("name", point.label)
                .put("color", point.colorHex)
                .put("role", point.role.name)
                .put("radius", point.radius)
            val geometry = JSONObject()
                .put("type", "Point")
                .put("coordinates", JSONArray().put(point.lon).put(point.lat))
            features.put(
                JSONObject()
                    .put("type", "Feature")
                    .put("properties", properties)
                    .put("geometry", geometry)
            )
        }
        return JSONObject()
            .put("type", "FeatureCollection")
            .put("features", features)
            .toString()
    }

    /**
     * GeoJSON FeatureCollection of LineString features for the lines whose
     * dashed flag equals [dashed] (the map keeps solid and dashed lines in
     * separate sources so each gets its own layer paint).
     */
    fun linesGeoJson(lines: List<WatchMapLine>, dashed: Boolean): String {
        val features = JSONArray()
        lines.filter { it.dashed == dashed && it.coords.size >= 2 }.forEach { line ->
            val coordinates = JSONArray()
            line.coords.forEach { (lat, lon) ->
                coordinates.put(JSONArray().put(lon).put(lat))
            }
            val properties = JSONObject()
                .put("color", line.colorHex)
                .put("dashed", line.dashed)
            val geometry = JSONObject()
                .put("type", "LineString")
                .put("coordinates", coordinates)
            features.put(
                JSONObject()
                    .put("type", "Feature")
                    .put("properties", properties)
                    .put("geometry", geometry)
            )
        }
        return JSONObject()
            .put("type", "FeatureCollection")
            .put("features", features)
            .toString()
    }

    /**
     * Bounds covering all [points], padded by 25% of the span on each side
     * (with a small absolute floor) and expanded to a minimum span so a
     * single point still frames a sensible neighbourhood. Null when empty.
     */
    fun boundsFor(points: List<WatchMapPoint>): WatchMapBounds? {
        if (points.isEmpty()) return null
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLon = Double.POSITIVE_INFINITY
        var maxLon = Double.NEGATIVE_INFINITY
        points.forEach { point ->
            minLat = min(minLat, point.lat)
            maxLat = max(maxLat, point.lat)
            minLon = min(minLon, point.lon)
            maxLon = max(maxLon, point.lon)
        }

        val minSpan = 0.30
        if (maxLat - minLat < minSpan) {
            val mid = (minLat + maxLat) / 2
            minLat = mid - minSpan / 2
            maxLat = mid + minSpan / 2
        }
        if (maxLon - minLon < minSpan) {
            val mid = (minLon + maxLon) / 2
            minLon = mid - minSpan / 2
            maxLon = mid + minSpan / 2
        }

        val padLat = max((maxLat - minLat) * 0.25, 0.05)
        val padLon = max((maxLon - minLon) * 0.25, 0.05)
        return WatchMapBounds(
            south = max(minLat - padLat, -85.0),
            west = max(minLon - padLon, -180.0),
            north = min(maxLat + padLat, 85.0),
            east = min(maxLon + padLon, 180.0)
        )
    }
}
