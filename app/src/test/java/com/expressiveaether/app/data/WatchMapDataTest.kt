package com.expressiveaether.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchMapDataTest {

    private val storm = CycloneStorm(
        designator = "05B",
        name = "MOCHA",
        warningNumber = 12,
        issuedAtMillis = 0L,
        position = CyclonePosition(15.2, 88.5),
        maxWindKt = 90,
        gustKt = 110,
        movementText = "320 degrees at 7 kt",
        forecasts = listOf(
            CycloneForecastPoint(24, 86_400_000L, CyclonePosition(16.8, 87.9), 95, 115),
            CycloneForecastPoint(48, 172_800_000L, CyclonePosition(18.9, 87.1), 80, 100)
        ),
        rawText = null
    )

    private val formationAlert = CycloneFormationAlert(
        investId = "92B",
        issuedAtMillis = 0L,
        center = CyclonePosition(11.6, 85.8),
        windMinKt = 28,
        windMaxKt = 33,
        formationFrom = CyclonePosition(11.6, 87.0),
        formationTo = CyclonePosition(13.7, 84.8),
        movementText = "Moving north-northwestward at 7 kt",
        developmentPotential = "HIGH",
        summaryText = "Formation alert remarks."
    )

    private fun station(
        id: Int,
        name: String,
        lat: Double,
        lon: Double,
        danger: Double,
        level: Double
    ) = FloodStation(
        id = id,
        name = name,
        river = "Jamuna",
        basin = "Brahmaputra",
        district = "Sirajganj",
        lat = lat,
        lon = lon,
        dangerLevelM = danger,
        latestLevelM = level,
        latestObservedAtMillis = 0L,
        trend = FloodTrend.STEADY,
        distanceKm = 12.0
    )

    private val dhaka = City(
        id = "dhaka",
        name = "ঢাকা",
        nameEn = "Dhaka",
        country = "Bangladesh",
        latitude = 23.8103,
        longitude = 90.4125
    )

    // ---- Cyclone overlay ----

    @Test
    fun cycloneOverlay_currentHighlighted_forecastsDashed() {
        val overlay = WatchMapData.cycloneOverlay(storm)
        assertNotNull(overlay)
        overlay!!
        assertEquals(3, overlay.points.size)

        val now = overlay.points[0]
        assertEquals(WatchMapPointRole.HIGHLIGHT, now.role)
        assertEquals("Now", now.label)
        assertEquals(WatchMapData.COLOR_CYCLONE_CURRENT, now.colorHex)
        assertEquals(15.2, now.lat, 0.0001)
        assertEquals(88.5, now.lon, 0.0001)

        assertEquals("+24h", overlay.points[1].label)
        assertEquals("+48h", overlay.points[2].label)
        assertEquals(WatchMapData.COLOR_CYCLONE_FORECAST, overlay.points[1].colorHex)
        assertEquals(WatchMapPointRole.NORMAL, overlay.points[1].role)

        // One dashed forecast line starting at the current position.
        assertEquals(1, overlay.lines.size)
        val line = overlay.lines[0]
        assertTrue(line.dashed)
        assertEquals(WatchMapData.COLOR_CYCLONE_FORECAST, line.colorHex)
        assertEquals(3, line.coords.size)
        assertEquals(15.2 to 88.5, line.coords[0])
        assertEquals(18.9 to 87.1, line.coords[2])
    }

    @Test
    fun cycloneOverlay_noCoordinates_returnsNull() {
        val empty = storm.copy(position = null, forecasts = emptyList())
        assertNull(WatchMapData.cycloneOverlay(empty))
    }

    @Test
    fun cycloneOverlay_forecastsOnly_stillMaps() {
        val noPosition = storm.copy(position = null)
        val overlay = WatchMapData.cycloneOverlay(noPosition)
        assertNotNull(overlay)
        overlay!!
        assertEquals(2, overlay.points.size)
        assertEquals(1, overlay.lines.size)
        assertEquals(2, overlay.lines[0].coords.size)
    }

    // ---- Formation alert overlay ----

    @Test
    fun formationOverlay_centerAndSolidFormationLine() {
        val overlay = WatchMapData.formationOverlay(formationAlert)
        assertNotNull(overlay)
        overlay!!
        assertEquals(3, overlay.points.size)
        val center = overlay.points[0]
        assertEquals(WatchMapPointRole.HIGHLIGHT, center.role)
        assertEquals("Invest 92B", center.label)
        assertEquals(WatchMapData.COLOR_TCFA, center.colorHex)

        assertEquals(1, overlay.lines.size)
        assertFalse(overlay.lines[0].dashed)
        assertEquals(
            listOf(11.6 to 87.0, 13.7 to 84.8),
            overlay.lines[0].coords
        )
    }

    @Test
    fun formationOverlay_noCoordinates_returnsNull() {
        val empty = formationAlert.copy(center = null, formationFrom = null, formationTo = null)
        assertNull(WatchMapData.formationOverlay(empty))
    }

    // ---- Flood overlay ----

    @Test
    fun floodOverlay_cityPointAndStatusColours() {
        val stations = listOf(
            station(1, "Normal St", 24.0, 90.0, danger = 10.0, level = 5.0),
            station(2, "Warning St", 24.1, 90.1, danger = 10.0, level = 9.7),
            station(3, "Danger St", 24.2, 90.2, danger = 10.0, level = 10.4)
        )
        val overlay = WatchMapData.floodOverlay(stations, dhaka)
        assertEquals(4, overlay.points.size)
        assertTrue(overlay.lines.isEmpty())

        val cityPoint = overlay.points[0]
        assertEquals(WatchMapPointRole.CITY, cityPoint.role)
        assertEquals(WatchMapData.COLOR_CITY, cityPoint.colorHex)
        assertEquals("Dhaka", cityPoint.label)
        assertEquals(23.8103, cityPoint.lat, 0.0001)
        assertEquals(90.4125, cityPoint.lon, 0.0001)

        assertEquals(WatchMapData.COLOR_FLOOD_NORMAL, overlay.points[1].colorHex)
        assertEquals("Normal St", overlay.points[1].label)
        assertEquals(WatchMapData.COLOR_FLOOD_WARNING, overlay.points[2].colorHex)
        assertEquals(WatchMapData.COLOR_FLOOD_ABOVE_DANGER, overlay.points[3].colorHex)
    }

    @Test
    fun floodStatusColor_matchesStatuses() {
        assertEquals(WatchMapData.COLOR_FLOOD_NORMAL, WatchMapData.floodStatusColor(FloodStatus.NORMAL))
        assertEquals(WatchMapData.COLOR_FLOOD_WARNING, WatchMapData.floodStatusColor(FloodStatus.WARNING))
        assertEquals(
            WatchMapData.COLOR_FLOOD_ABOVE_DANGER,
            WatchMapData.floodStatusColor(FloodStatus.ABOVE_DANGER)
        )
    }

    // ---- GeoJSON ----

    @Test
    fun pointsGeoJson_structureAndPropertyValues() {
        val overlay = WatchMapData.cycloneOverlay(storm)!!
        val root = JSONObject(WatchMapData.pointsGeoJson(overlay.points))
        assertEquals("FeatureCollection", root.getString("type"))
        val features = root.getJSONArray("features")
        assertEquals(3, features.length())

        val first = features.getJSONObject(0)
        assertEquals("Feature", first.getString("type"))
        val geometry = first.getJSONObject("geometry")
        assertEquals("Point", geometry.getString("type"))
        val coords = geometry.getJSONArray("coordinates")
        // GeoJSON order is [lon, lat].
        assertEquals(88.5, coords.getDouble(0), 0.0001)
        assertEquals(15.2, coords.getDouble(1), 0.0001)

        val props = first.getJSONObject("properties")
        assertEquals("Now", props.getString("name"))
        assertEquals(WatchMapData.COLOR_CYCLONE_CURRENT, props.getString("color"))
        assertEquals("HIGHLIGHT", props.getString("role"))
        assertEquals(10.0, props.getDouble("radius"), 0.0001)

        val forecastProps = features.getJSONObject(1).getJSONObject("properties")
        assertEquals("+24h", forecastProps.getString("name"))
        assertEquals(6.0, forecastProps.getDouble("radius"), 0.0001)
    }

    @Test
    fun linesGeoJson_splitsSolidAndDashed() {
        val overlay = WatchMapData.cycloneOverlay(storm)!!
        val dashedRoot = JSONObject(WatchMapData.linesGeoJson(overlay.lines, dashed = true))
        val dashedFeatures = dashedRoot.getJSONArray("features")
        assertEquals(1, dashedFeatures.length())
        val line = dashedFeatures.getJSONObject(0)
        val geometry = line.getJSONObject("geometry")
        assertEquals("LineString", geometry.getString("type"))
        val coords = geometry.getJSONArray("coordinates")
        assertEquals(3, coords.length())
        // GeoJSON order is [lon, lat].
        assertEquals(88.5, coords.getJSONArray(0).getDouble(0), 0.0001)
        assertEquals(15.2, coords.getJSONArray(0).getDouble(1), 0.0001)
        assertEquals(
            WatchMapData.COLOR_CYCLONE_FORECAST,
            line.getJSONObject("properties").getString("color")
        )

        val solidRoot = JSONObject(WatchMapData.linesGeoJson(overlay.lines, dashed = false))
        assertEquals(0, solidRoot.getJSONArray("features").length())

        val formation = WatchMapData.formationOverlay(formationAlert)!!
        val solidFormation = JSONObject(WatchMapData.linesGeoJson(formation.lines, dashed = false))
        assertEquals(1, solidFormation.getJSONArray("features").length())
        val dashedFormation = JSONObject(WatchMapData.linesGeoJson(formation.lines, dashed = true))
        assertEquals(0, dashedFormation.getJSONArray("features").length())
    }

    // ---- Bounds ----

    @Test
    fun boundsFor_coversAllPointsWithPadding() {
        val points = listOf(
            WatchMapPoint(10.0, 80.0, "a", "#000000"),
            WatchMapPoint(20.0, 90.0, "b", "#000000")
        )
        val bounds = WatchMapData.boundsFor(points)
        assertNotNull(bounds)
        bounds!!
        assertTrue(bounds.south < 10.0)
        assertTrue(bounds.north > 20.0)
        assertTrue(bounds.west < 80.0)
        assertTrue(bounds.east > 90.0)
        // 25% padding on a 10-degree span = 2.5 degrees each side.
        assertEquals(7.5, bounds.south, 0.0001)
        assertEquals(22.5, bounds.north, 0.0001)
        assertEquals(77.5, bounds.west, 0.0001)
        assertEquals(92.5, bounds.east, 0.0001)
    }

    @Test
    fun boundsFor_singlePoint_getsMinimumSpan() {
        val bounds = WatchMapData.boundsFor(
            listOf(WatchMapPoint(23.8, 90.4, "Dhaka", "#000000"))
        )
        assertNotNull(bounds)
        bounds!!
        assertTrue(bounds.south < 23.8 && bounds.north > 23.8)
        assertTrue(bounds.west < 90.4 && bounds.east > 90.4)
        assertTrue(bounds.north - bounds.south >= 0.30)
        assertTrue(bounds.east - bounds.west >= 0.30)
    }

    @Test
    fun boundsFor_empty_returnsNull() {
        assertNull(WatchMapData.boundsFor(emptyList()))
    }
}
