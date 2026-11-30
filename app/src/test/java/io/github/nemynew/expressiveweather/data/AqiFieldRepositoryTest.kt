package io.github.nemynew.expressiveweather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AqiFieldRepositoryTest {

    @Test
    fun computeUsAqi_pm25BreakpointsMatchEpaScale() {
        assertEquals(0f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 0f), 0.1f)
        assertEquals(50f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 9.0f), 0.5f)
        assertEquals(100f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 35.4f), 0.5f)
        assertEquals(150f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 55.4f), 0.5f)
        assertEquals(200f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 125.4f), 0.5f)
        assertEquals(300f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 225.4f), 0.5f)
        assertEquals(500f, AqiFieldRepository.computeUsAqi(pm25UgM3 = 500.4f), 0.5f)
    }

    @Test
    fun computeUsAqi_takesMaximumAcrossPollutantsAndIgnoresNaN() {
        val aqi = AqiFieldRepository.computeUsAqi(
            pm25UgM3 = 5.0f, // ~28
            pm10UgM3 = Float.NaN,
            ozoneUgM3 = 170.0f, // 85 ppb -> 150
            no2UgM3 = 20.0f,
            so2UgM3 = 10.0f,
            coUgM3 = 500.0f
        )
        assertEquals(150f, aqi, 1.0f)
    }

    @Test
    fun computeNowCastConcentration_weightsSteadyAndSpikingSeriesPerUsEpa() {
        // 安定した12時間系列: w ≈ 1.0 のため単純平均に一致
        val steady = floatArrayOf(20f, 20f, 20f, 20f, 20f, 20f)
        assertEquals(20f, AqiFieldRepository.computeNowCastConcentration(steady), 0.1f)

        // 急激に悪化した系列（最新=100, 過去=10）: w = 0.5 にクランプされ最新値が強く反映される
        val spike = floatArrayOf(100f, 10f, 10f, 10f, 10f, 10f)
        val spikeNowcast = AqiFieldRepository.computeNowCastConcentration(spike)
        assertTrue("Rapidly rising NowCast should weight recent peak strongly (got $spikeNowcast)", spikeNowcast > 50f)
        assertTrue("NowCast must remain below max value (got $spikeNowcast)", spikeNowcast < 100f)

        // NaN 混在時も有効値のみで算出可能
        val withNans = floatArrayOf(30f, Float.NaN, 10f, Float.NaN)
        val nanResult = AqiFieldRepository.computeNowCastConcentration(withNans)
        assertTrue("Valid NowCast expected with NaNs (got $nanResult)", !nanResult.isNaN() && nanResult in 10f..30f)

        // 有効値が1件のみの場合はその値へフォールバックし、全件NaNは NaN を返す
        assertEquals(15f, AqiFieldRepository.computeNowCastConcentration(floatArrayOf(15f, Float.NaN)), 0.01f)
        assertTrue(AqiFieldRepository.computeNowCastConcentration(floatArrayOf(Float.NaN, Float.NaN)).isNaN())
    }

    @Test
    fun computeRollingMean_averagesValidValuesAndSkipsNaN() {
        assertEquals(40f, AqiFieldRepository.computeRollingMean(floatArrayOf(20f, Float.NaN, 60f, Float.NaN), 4), 0.01f)
        assertTrue(AqiFieldRepository.computeRollingMean(floatArrayOf(Float.NaN, Float.NaN), 2).isNaN())
    }

    @Test
    fun hrrrConusProjection_mapsUsCitiesInBoundsAndRejectsJapan() {
        val la = HrrrConusProjection.latLonToRowCol(34.0522, -118.2437)
        assertNotNull("Los Angeles must project inside HRRR CONUS", la)
        assertTrue(la!!.first in 0.0..HrrrConusProjection.FULL_ROWS.toDouble())
        assertTrue(la.second in 0.0..HrrrConusProjection.FULL_COLS.toDouble())

        val nyc = HrrrConusProjection.latLonToRowCol(40.7128, -74.0060)
        assertNotNull("New York City must project inside HRRR CONUS", nyc)
        assertTrue("NYC should be east (higher col) than LA", nyc!!.second > la.second)

        val tokyo = HrrrConusProjection.latLonToRowCol(35.6895, 139.6917)
        assertNull("Tokyo must be outside HRRR CONUS domain", tokyo)
    }

    @Test
    fun sampleMonotoneBicubic_neverOvershootsSharpStep() {
        // 4x4 グリッドで南半分=10, 北半分=200 の急峻な段差
        val arr = shortArrayOf(
            10, 10, 10, 10,
            10, 10, 10, 10,
            200, 200, 200, 200,
            200, 200, 200, 200
        )
        for (i in 0..20) {
            val fy = i * (3f / 20f)
            val sampled = sampleMonotoneBicubicShort(arr, 4, 4, fx = 1.5f, fy = fy)
            assertTrue("Monotone bicubic must never undershoot 10 or overshoot 200 (fy=$fy, got $sampled)", sampled in 10f..200f)
        }
    }

    @Test
    fun soramameBarnesAssimilation_convergesAtStationAndDecaysOffshoreAndOverForecast() {
        val now = 1764300000L
        val bounds = WindFieldBounds(south = 34.0, north = 37.0, west = 138.0, east = 142.0)
        // 背景 CAMS 場を一様 AQI = 30 に設定
        val bgValues = ShortArray(16) { 30 }
        val bgGrid = AqiFieldGrid(
            bounds = bounds,
            rows = 4,
            cols = 4,
            timestampsEpochSec = (0..10).map { now + it * 3600L },
            highResSlices = (0..10).associateWith { AqiFieldSlice(bgValues) },
            spatialModel = AqiSpatialModel.CAMS_GLOBAL,
            precisionMode = AqiPrecisionMode.CAMS_NOWCAST
        )
        // 東京千代田区 (35.694, 139.754) で実測 AQI = 120 を観測
        val tokyoStation = SoramameStation("13", "13101010", "千代田区", 35.694, 139.754)
        val obs = listOf(SoramameObservation(tokyoStation, observedEpochSec = now, usAqi = 120f))

        val slice0 = SoramameStationRepository.assimilateBarnesResidualGrid(
            backgroundGrid = bgGrid,
            targetHourIndex = 0,
            observations = obs,
            targetBounds = bounds,
            outRows = 64,
            outCols = 64
        )
        assertNotNull(slice0)
        val patch0 = LocalRefinedAqiPatch(bounds, 64, 64, 0, slice0!!, AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM)
        val grid0 = bgGrid.copy(refinedPatch = patch0, precisionMode = AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM)

        val atStation0 = grid0.sampleAqi(0, 35.694, 139.754)
        val farOffshore0 = grid0.sampleAqi(0, 34.2, 141.8) // 200km+ 沖合
        assertTrue("Station location should assimilate strongly toward 120 (got $atStation0)", atStation0 > 95f)
        assertEquals("Far offshore should smoothly return to background CAMS 30", 30f, farOffshore0, 1.5f)

        // +4h 予報では実測寄与が指数減衰する
        val slice4 = SoramameStationRepository.assimilateBarnesResidualGrid(
            backgroundGrid = bgGrid,
            targetHourIndex = 4,
            observations = obs,
            targetBounds = bounds,
            outRows = 64,
            outCols = 64
        )
        assertNotNull(slice4)
        val patch4 = LocalRefinedAqiPatch(bounds, 64, 64, 4, slice4!!, AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM)
        val atStation4 = bgGrid.copy(refinedPatch = patch4).sampleAqi(4, 35.694, 139.754)
        assertTrue("+4h assimilation should decay below +0h ($atStation4 < $atStation0)", atStation4 in 40f..(atStation0 - 15f))

        // +9h 以降は同化を打ち切る（null）
        val slice9 = SoramameStationRepository.assimilateBarnesResidualGrid(
            backgroundGrid = bgGrid,
            targetHourIndex = 9,
            observations = obs,
            targetBounds = bounds,
            outRows = 64,
            outCols = 64
        )
        assertNull("Lead time > 8h should not apply ground station residual", slice9)
    }

    @Test
    fun resolveSpatialWindow_selectsCamsEuropeInEuropeAndCamsGlobalInJapan() {
        val tokyoBounds = WindFieldBounds(south = 30.0, north = 42.0, west = 132.0, east = 146.0)
        val tokyoWindow = AqiFieldRepository.resolveSpatialWindow(tokyoBounds)
        assertEquals(AqiSpatialModel.CAMS_GLOBAL, tokyoWindow.model)
        assertTrue(tokyoWindow.rows in 2..AqiSpatialModel.CAMS_GLOBAL.fullRows)
        assertTrue(tokyoWindow.cols in 2..AqiSpatialModel.CAMS_GLOBAL.fullCols)

        val parisBounds = WindFieldBounds(south = 45.0, north = 52.0, west = -2.0, east = 8.0)
        val parisWindow = AqiFieldRepository.resolveSpatialWindow(parisBounds)
        assertEquals(AqiSpatialModel.CAMS_EUROPE, parisWindow.model)
        val parisResolvedBounds = parisWindow.toBounds()
        assertTrue(parisResolvedBounds.north > parisResolvedBounds.south)
        assertTrue(parisResolvedBounds.south <= 45.0)
        assertTrue(parisResolvedBounds.north >= 52.0)
    }

    @Test
    fun aqiToArgb_producesDistinctGradientColorsFromGoodToHazardous() {
        val good = AqiFieldRepository.aqiToArgb(10f, alpha = 255)
        val moderate = AqiFieldRepository.aqiToArgb(95f, alpha = 255)
        val hazardous = AqiFieldRepository.aqiToArgb(450f, alpha = 255)

        val goodG = (good shr 8) and 0xFF
        val goodR = (good shr 16) and 0xFF
        assertTrue("Good AQI should be green-dominant", goodG > goodR)

        val modR = (moderate shr 16) and 0xFF
        val modG = (moderate shr 8) and 0xFF
        assertTrue("Moderate AQI should be warm yellow/orange", modR > 180 && modG > 140)

        val hazR = (hazardous shr 16) and 0xFF
        val hazG = (hazardous shr 8) and 0xFF
        assertTrue("Hazardous AQI should be dark maroon", hazR > hazG * 3)
    }

    @Test
    fun aqiFieldGrid_samplesHighResSliceAndFloatGridSmoothly() {
        val now = 1764300000L
        val bounds = WindFieldBounds(south = 30.0, north = 40.0, west = 130.0, east = 140.0)
        val floatGrid = AqiFieldGrid(
            bounds = bounds,
            rows = 2,
            cols = 2,
            timestampsEpochSec = listOf(now, now + 3600L),
            aqiPerHour = listOf(
                floatArrayOf(20f, 60f, 100f, 140f),
                floatArrayOf(30f, 70f, 110f, 150f)
            )
        )
        assertEquals(2, floatGrid.frameCount)
        assertEquals(20f, floatGrid.sampleAqi(0, 30.0, 130.0), 1.0f)
        assertEquals(140f, floatGrid.sampleAqi(0, 40.0, 140.0), 1.0f)
        val midFloat = floatGrid.sampleAqi(0, 35.0, 135.0)
        assertTrue("Center sample should lie between corners (got $midFloat)", midFloat in 60f..100f)

        val spatialGrid = AqiFieldGrid(
            bounds = bounds,
            rows = 2,
            cols = 2,
            timestampsEpochSec = listOf(now),
            highResSlices = mapOf(0 to AqiFieldSlice(shortArrayOf(15, 55, 95, 135))),
            spatialModel = AqiSpatialModel.CAMS_GLOBAL
        )
        assertTrue(spatialGrid.isHighResSpatial)
        assertEquals(15f, spatialGrid.sampleAqi(0, 30.0, 130.0), 1.0f)
        assertEquals(135f, spatialGrid.sampleAqi(0, 40.0, 140.0), 1.0f)
        val midSpatial = spatialGrid.sampleAqi(0, 35.0, 135.0)
        assertTrue("Spatial center sample should lie between corners (got $midSpatial)", midSpatial in 55f..95f)
    }

    @Test
    fun precisionMode_localizedTagReflectsActiveTier() {
        assertTrue(
            AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM
                .localizedTag(AqiSpatialModel.CAMS_GLOBAL, AppLanguage.JAPANESE)
                .contains("そらまめ")
        )
        assertTrue(
            AqiPrecisionMode.HRRR_SMOKE_3KM
                .localizedTag(AqiSpatialModel.CAMS_GLOBAL, AppLanguage.ENGLISH)
                .contains("HRRR-Smoke")
        )
        assertTrue(
            AqiPrecisionMode.CAMS_NOWCAST
                .localizedTag(AqiSpatialModel.CAMS_EUROPE, AppLanguage.JAPANESE)
                .contains("11km")
        )
    }
}
