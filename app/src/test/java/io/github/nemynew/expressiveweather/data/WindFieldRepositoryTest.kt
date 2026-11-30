package io.github.nemynew.expressiveweather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindFieldRepositoryTest {

    @Test
    fun meteorologicalToVector_mapsCardinalDirectionsCorrectly() {
        // 0° = North wind (blowing FROM North -> southward: u=0, v=-speed)
        val (uN, vN) = WindFieldRepository.meteorologicalToVector(10.0, 0.0)
        assertEquals(0f, uN, 0.001f)
        assertEquals(-10f, vN, 0.001f)

        // 90° = East wind (blowing FROM East -> westward: u=-speed, v=0)
        val (uE, vE) = WindFieldRepository.meteorologicalToVector(10.0, 90.0)
        assertEquals(-10f, uE, 0.001f)
        assertEquals(0f, vE, 0.001f)

        // 180° = South wind (blowing FROM South -> northward: u=0, v=+speed)
        val (uS, vS) = WindFieldRepository.meteorologicalToVector(10.0, 180.0)
        assertEquals(0f, uS, 0.001f)
        assertEquals(10f, vS, 0.001f)

        // 270° = West wind (blowing FROM West -> eastward: u=+speed, v=0)
        val (uW, vW) = WindFieldRepository.meteorologicalToVector(10.0, 270.0)
        assertEquals(10f, uW, 0.001f)
        assertEquals(0f, vW, 0.001f)
    }

    @Test
    fun vectorToMeteorologicalDegrees_roundTripsAngles() {
        val testAngles = listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)
        for (angle in testAngles) {
            val (u, v) = WindFieldRepository.meteorologicalToVector(8.5, angle)
            val recovered = WindFieldRepository.vectorToMeteorologicalDegrees(u, v)
            val diff = Math.abs(((recovered - angle + 540.0) % 360.0) - 180.0)
            assertTrue("Expected $angle but got $recovered", diff < 0.2)
        }
    }

    @Test
    fun sampleVector_bilinearlyInterpolatesGrid() {
        val bounds = WindFieldBounds(south = 30.0, north = 40.0, west = 130.0, east = 140.0)
        // 2x2 grid:
        // (south, west)=0 -> u=0, v=0, speed=0
        // (south, east)=1 -> u=10, v=0, speed=10
        // (north, west)=2 -> u=0, v=10, speed=10
        // (north, east)=3 -> u=10, v=10, speed=14.14
        val grid = WindFieldGrid(
            bounds = bounds,
            rows = 2,
            cols = 2,
            timestampsEpochSec = listOf(1_700_000_000L),
            uPerHour = listOf(floatArrayOf(0f, 10f, 0f, 10f)),
            vPerHour = listOf(floatArrayOf(0f, 0f, 10f, 10f)),
            speedPerHour = listOf(floatArrayOf(0f, 10f, 10f, 14.1421f))
        )

        val (uSW, vSW, sSW) = grid.sampleVector(0, 30.0, 130.0)
        assertEquals(0f, uSW, 0.001f)
        assertEquals(0f, vSW, 0.001f)
        assertEquals(0f, sSW, 0.001f)

        val (uMid, vMid, sMid) = grid.sampleVector(0, 35.0, 135.0)
        assertEquals(5f, uMid, 0.01f)
        assertEquals(5f, vMid, 0.01f)
        assertTrue("Expected positive interpolated speed, got $sMid", sMid > 7f)
    }

    @Test
    fun windSpeedToArgb_producesDistinctColorsAcrossRamp() {
        val calm = WindFieldRepository.windSpeedToArgb(0.5f, alpha = 255)
        val light = WindFieldRepository.windSpeedToArgb(3.5f, alpha = 255)
        val moderate = WindFieldRepository.windSpeedToArgb(8.0f, alpha = 255)
        val strong = WindFieldRepository.windSpeedToArgb(14.0f, alpha = 255)
        val storm = WindFieldRepository.windSpeedToArgb(26.0f, alpha = 255)
        val violent = WindFieldRepository.windSpeedToArgb(35.0f, alpha = 255)

        assertEquals(0xFF, (calm ushr 24) and 0xFF)
        assertEquals(0xFF, (violent ushr 24) and 0xFF)
        assertNotEquals(calm, light)
        assertNotEquals(light, moderate)
        assertNotEquals(moderate, strong)
        assertNotEquals(strong, storm)
        assertNotEquals(storm, violent)
    }

    @Test
    fun expandViewportBounds_snapsToStableWorldLatticeAcrossZooms() {
        val zoomedIn = WindFieldBounds(south = 35.3, north = 36.1, west = 139.2, east = 140.2)
        val zoomedOut = WindFieldBounds(south = 32.0, north = 39.4, west = 136.0, east = 143.4)
        val expandedIn = WindFieldRepository.expandViewportBounds(zoomedIn)
        val expandedOut = WindFieldRepository.expandViewportBounds(zoomedOut)

        assertTrue(expandedIn.contains(zoomedIn))
        assertTrue(expandedOut.contains(zoomedOut))
        // 同じ地域でのズームイン／アウトでは同一の世界固定グリッド境界にスナップされ、色がブレない
        assertEquals(expandedIn, expandedOut)
        assertEquals(24.0, expandedIn.latSpan, 0.001)
        assertEquals(24.0, expandedIn.lonSpan, 0.001)

        val polar = WindFieldBounds(south = -88.0, north = 88.0, west = -179.0, east = 179.0)
        val clamped = WindFieldRepository.expandViewportBounds(polar)
        assertTrue(clamped.south >= -78.0)
        assertTrue(clamped.north <= 80.0)
    }

    @Test
    fun datelineBounds_computesSpanAndCoverageCorrectly() {
        val pacific = WindFieldBounds(south = 20.0, north = 50.0, west = 160.0, east = -140.0)
        assertEquals(60.0, pacific.lonSpan, 0.001)
        assertEquals(-170.0, pacific.centerLon, 0.001)
        assertEquals(20.0, pacific.lonOffsetFromWest(180.0), 0.001)
        assertEquals(40.0, pacific.lonOffsetFromWest(-160.0), 0.001)

        val japan = WindFieldBounds(south = 30.0, north = 45.0, west = 128.0, east = 148.0)
        val northAmerica = WindFieldBounds(south = 35.0, north = 55.0, west = -135.0, east = -110.0)
        assertTrue(japan.coversMostOf(WindFieldBounds(south = 33.0, north = 40.0, west = 132.0, east = 142.0)))
        assertTrue(!japan.coversMostOf(northAmerica))
    }

    @Test
    fun selectSpatialWindow_picksBestHighResModelPerRegion() {
        // Japan -> JMA MSM 5km
        val tokyoVp = WindFieldBounds(south = 31.0, north = 40.0, west = 134.0, east = 144.0)
        val jpWin = WindFieldRepository.selectSpatialWindow(tokyoVp)
        assertEquals(WindSpatialModel.JMA_MSM, jpWin.model)
        assertEquals(505, jpWin.rows)
        assertEquals(481, jpWin.cols)

        // Europe -> DWD ICON-EU 7km (chunk-aligned sub-grid containing viewport)
        val londonVp = WindFieldBounds(south = 47.0, north = 56.0, west = -6.0, east = 6.0)
        val euWin = WindFieldRepository.selectSpatialWindow(londonVp)
        assertEquals(WindSpatialModel.DWD_ICON_EU, euWin.model)
        assertTrue(euWin.toBounds().contains(londonVp))
        assertTrue(euWin.rows >= 64 && euWin.cols >= 64)

        // US -> NOAA GFS 13km (chunk-aligned sub-grid containing viewport)
        val nycVp = WindFieldBounds(south = 35.0, north = 46.0, west = -82.0, east = -66.0)
        val usWin = WindFieldRepository.selectSpatialWindow(nycVp)
        assertEquals(WindSpatialModel.NCEP_GFS_13KM, usWin.model)
        assertTrue(usWin.toBounds().contains(nycVp))
        assertTrue(usWin.rows >= 64 && usWin.cols >= 64)

        // Australia -> NOAA GFS 13km
        val sydneyVp = WindFieldBounds(south = -40.0, north = -28.0, west = 144.0, east = 158.0)
        val auWin = WindFieldRepository.selectSpatialWindow(sydneyVp)
        assertEquals(WindSpatialModel.NCEP_GFS_13KM, auWin.model)
        assertTrue(auWin.toBounds().contains(sydneyVp))

        // Antimeridian / ultra-wide global view -> ECMWF IFS 25km full globe
        val pacificVp = WindFieldBounds(south = 10.0, north = 55.0, west = 150.0, east = -120.0)
        val pacWin = WindFieldRepository.selectSpatialWindow(pacificVp)
        assertEquals(WindSpatialModel.ECMWF_IFS_25KM, pacWin.model)
        assertEquals(721, pacWin.rows)
        assertEquals(1440, pacWin.cols)
    }

    @Test
    fun verifyLiveGlobalSpatialModelsIfEnabled() {
        if (System.getenv("VERIFY_LIVE_OM") != "true") return

        fun fetchOmSliceForTest(window: SpatialSliceWindow): Pair<WindFieldGrid, Long> {
            val latestBody = java.net.URL(window.model.latestUrl).openStream().bufferedReader().use { it.readText() }
            val refMatch = Regex("\"reference_time\"\\s*:\\s*\"([^\"]+)\"").find(latestBody)!!
            val ref = refMatch.groupValues[1]
            val refPath = "${ref.substring(0, 4)}/${ref.substring(5, 7)}/${ref.substring(8, 10)}/${ref.substring(11, 13)}${ref.substring(14, 16)}Z"
            val vts = Regex("\"(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}Z)\"").findAll(latestBody).map { it.groupValues[1] }.toList()
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val nowFloor = ((System.currentTimeMillis() / 1000L) / 3600L) * 3600L
            val parsed = vts.map { vt -> ((fmt.parse(vt)?.time ?: 0L) / 1000L) to vt }
            val chosen = parsed.lastOrNull { it.first <= nowFloor } ?: parsed.first()
            val vt = chosen.second
            val omUrl = "${window.model.baseUrl}/$refPath/${vt.substring(0, 13)}${vt.substring(14, 16)}.om"

            fun rangeGet(range: String): Pair<Long?, ByteArray> {
                val c = (java.net.URL(omUrl).openConnection() as java.net.HttpURLConnection).apply {
                    setRequestProperty("Range", range)
                    setRequestProperty("Accept-Encoding", "identity")
                }
                val cr = c.getHeaderField("Content-Range")
                val b = c.inputStream.use { it.readBytes() }
                c.disconnect()
                val tot = cr?.substringAfterLast('/')?.trim()?.toLongOrNull()
                return tot to b
            }

            val (tot, tail) = rangeGet("bytes=-${window.model.tailFetchBytes}")
            val totalLen = tot ?: tail.size.toLong()
            val tailBase = totalLen - tail.size
            val meta = OmSpatialFileDecoder.parseTailMetaForWind(tail, totalLen)
                ?: error("parseTailMetaForWind failed for ${window.model.id} (tail=${tail.size}, total=$totalLen)")
            val (lutBytes, lutBase) = if (meta.lutRangeStart >= tailBase && meta.lutRangeEndExclusive <= totalLen) {
                tail to tailBase
            } else {
                rangeGet("bytes=${meta.lutRangeStart}-${meta.lutRangeEndExclusive - 1}").second to meta.lutRangeStart
            }
            val plan = OmSpatialFileDecoder.buildSubGridPlan(
                meta, lutBytes, lutBase,
                window.rowStart, window.rowEndExclusive, window.colStart, window.colEndExclusive
            ) ?: error("buildSubGridPlan failed for ${window.model.id}")
            val uSpan = plan.uRangeEndExclusive - plan.uRangeStart
            val vSpan = plan.vRangeEndExclusive - plan.vRangeStart
            val (_, uBytes) = rangeGet("bytes=${plan.uRangeStart}-${plan.uRangeEndExclusive - 1}")
            val (_, vBytes) = rangeGet("bytes=${plan.vRangeStart}-${plan.vRangeEndExclusive - 1}")
            val (uArr, vArr) = OmSpatialFileDecoder.decodeSubGridWindDeciMs(
                plan, uBytes, plan.uRangeStart, vBytes, plan.vRangeStart
            ) ?: error("decodeSubGridWindDeciMs failed for ${window.model.id}")
            println("LIVE_OM_SIZE [${window.model.id}] vt=$vt grid=${window.rows}x${window.cols} uKB=${uSpan / 1024} vKB=${vSpan / 1024}")
            val grid = WindFieldGrid(
                bounds = window.toBounds(),
                rows = window.rows,
                cols = window.cols,
                timestampsEpochSec = listOf(chosen.first),
                uPerHour = emptyList(),
                vPerHour = emptyList(),
                speedPerHour = emptyList(),
                highResSlices = mapOf(0 to WindFieldSlice(uArr, vArr)),
                isHighResJmaMsm = window.model == WindSpatialModel.JMA_MSM,
                spatialModel = window.model,
                spatialWindow = window
            )
            return grid to (uSpan + vSpan)
        }

        val (tokyoJp, _) = fetchOmSliceForTest(SpatialSliceWindow(WindSpatialModel.JMA_MSM, 0, 505, 0, 481))
        val (tokyoGfs, _) = fetchOmSliceForTest(
            WindFieldRepository.computeChunkAlignedWindow(WindSpatialModel.NCEP_GFS_13KM, WindFieldBounds(31.0, 40.0, 134.0, 144.0), 0.5, 6.0)
        )
        val (globalEcmwf, _) = fetchOmSliceForTest(SpatialSliceWindow(WindSpatialModel.ECMWF_IFS_25KM, 0, 721, 0, 1440))
        val (londonEu, _) = fetchOmSliceForTest(
            WindFieldRepository.computeChunkAlignedWindow(WindSpatialModel.DWD_ICON_EU, WindFieldBounds(48.0, 55.0, -5.0, 5.0), 0.45, 4.0)
        )
        val (londonGfs, _) = fetchOmSliceForTest(
            WindFieldRepository.computeChunkAlignedWindow(WindSpatialModel.NCEP_GFS_13KM, WindFieldBounds(48.0, 55.0, -5.0, 5.0), 0.5, 6.0)
        )
        val (nycGfs, _) = fetchOmSliceForTest(
            WindFieldRepository.computeChunkAlignedWindow(WindSpatialModel.NCEP_GFS_13KM, WindFieldBounds(36.0, 45.0, -80.0, -68.0), 0.5, 6.0)
        )
        val (sydneyGfs, _) = fetchOmSliceForTest(
            WindFieldRepository.computeChunkAlignedWindow(WindSpatialModel.NCEP_GFS_13KM, WindFieldBounds(-38.0, -29.0, 146.0, 156.0), 0.5, 6.0)
        )

        fun fmt(tag: String, g: WindFieldGrid, lat: Double, lon: Double) {
            val (u, v, spd) = g.sampleVector(0, lat, lon)
            val dir = WindFieldRepository.vectorToMeteorologicalDegrees(u, v)
            println("LIVE_OM [$tag] u=${"%.2f".format(u)} v=${"%.2f".format(v)} spd=${"%.2f".format(spd)} dir=${"%.0f".format(dir)}")
        }
        fmt("Tokyo JMA_MSM", tokyoJp, 35.69, 139.69)
        fmt("Tokyo GFS_13KM", tokyoGfs, 35.69, 139.69)
        fmt("Tokyo ECMWF_25KM", globalEcmwf, 35.69, 139.69)
        fmt("SeaOfJapan JMA_MSM", tokyoJp, 38.0, 135.0)
        fmt("SeaOfJapan GFS_13KM", tokyoGfs, 38.0, 135.0)
        fmt("SeaOfJapan ECMWF_25KM", globalEcmwf, 38.0, 135.0)
        fmt("London ICON_EU", londonEu, 51.51, -0.13)
        fmt("London GFS_13KM", londonGfs, 51.51, -0.13)
        fmt("London ECMWF_25KM", globalEcmwf, 51.51, -0.13)
        fmt("NYC GFS_13KM", nycGfs, 40.71, -74.01)
        fmt("NYC ECMWF_25KM", globalEcmwf, 40.71, -74.01)
        fmt("Sydney GFS_13KM", sydneyGfs, -33.87, 151.21)
        fmt("Sydney ECMWF_25KM", globalEcmwf, -33.87, 151.21)
    }
}
