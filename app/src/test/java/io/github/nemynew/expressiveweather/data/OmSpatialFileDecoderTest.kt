package io.github.nemynew.expressiveweather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.hypot

class OmSpatialFileDecoderTest {

    @Test
    fun parseTailForWind_rejectsInvalidOrTruncatedInput() {
        assertNull(OmSpatialFileDecoder.parseTailForWind(ByteArray(10), 10))
        assertNull(OmSpatialFileDecoder.parseTailForWind(ByteArray(64), 64))
    }

    @Test
    fun pforDecode16Zigzag_decodesConstantBlockCorrectly() {
        // Seed = 10 (single byte 0x0A), header = 0xC0 | 1 (constant 1-bit value = 0 -> zigzag delta 0)
        // Expected: [10, 10, 10, 10]
        val buf = byteArrayOf(10, (0xC0 or 1).toByte(), 0)
        val out = IntArray(4)
        assertTrue(OmSpatialFileDecoder.pforDecode16Zigzag(buf, 0, buf.size, 4, out))
        assertEquals(10, out[0])
        assertEquals(10, out[1])
        assertEquals(10, out[2])
        assertEquals(10, out[3])
    }

    @Test
    fun highResWindFieldGrid_samplesShortSlicesAccurately() {
        val u = shortArrayOf(10, 30, 10, 30) // 1.0, 3.0 m/s
        val v = shortArrayOf(0, 0, 40, 40)   // 0.0, 4.0 m/s
        val grid = WindFieldGrid(
            bounds = WindFieldBounds(south = 30.0, north = 40.0, west = 130.0, east = 140.0),
            rows = 2,
            cols = 2,
            timestampsEpochSec = listOf(1_700_000_000L),
            uPerHour = emptyList(),
            vPerHour = emptyList(),
            speedPerHour = emptyList(),
            highResSlices = mapOf(0 to WindFieldSlice(u, v)),
            isHighResJmaMsm = true
        )
        val (uMid, vMid, spdMid) = grid.sampleVector(0, 35.0, 135.0)
        assertEquals(2.0f, uMid, 0.01f)
        assertEquals(2.0f, vMid, 0.01f)
        assertEquals(hypot(2.0, 2.0).toFloat(), spdMid, 0.01f)
    }

    @Test
    fun decodeRealJmaMsmSampleIfPresent() {
        val sampleFile = File("/tmp/jma_msm_sample.om")
        if (!sampleFile.exists()) return

        val allBytes = sampleFile.readBytes()
        val tailLen = minOf(12288, allBytes.size)
        val tail = allBytes.copyOfRange(allBytes.size - tailLen, allBytes.size)

        val plan = OmSpatialFileDecoder.parseTailForWind(tail, allBytes.size.toLong())
        assertNotNull("Expected valid OM wind range plan", plan)
        plan!!
        assertEquals(505, plan.rows)
        assertEquals(481, plan.cols)

        val rangeBytes = allBytes.copyOfRange(plan.rangeStart.toInt(), plan.rangeEndExclusive.toInt())
        val decoded = OmSpatialFileDecoder.decodeWindDeciMs(plan, rangeBytes)
        assertNotNull("Expected successful PFor2D wind decode", decoded)
        val (uArr, vArr) = decoded!!
        assertEquals(505 * 481, uArr.size)
        assertEquals(505 * 481, vArr.size)

        // Verify exact bit-for-bit match against reference decode at Tokyo & Sea of Japan
        val rTokyo = Math.round((35.69 - 22.4) / 0.05).toInt()
        val cTokyo = Math.round((139.69 - 120.0) / 0.0625).toInt()
        assertEquals(-0.5f, uArr[rTokyo * 481 + cTokyo] * 0.1f, 0.01f)
        assertEquals(1.1f, vArr[rTokyo * 481 + cTokyo] * 0.1f, 0.01f)

        val rSea = Math.round((38.0 - 22.4) / 0.05).toInt()
        val cSea = Math.round((135.0 - 120.0) / 0.0625).toInt()
        assertEquals(5.8f, uArr[rSea * 481 + cSea] * 0.1f, 0.01f)
        assertEquals(10.5f, vArr[rSea * 481 + cSea] * 0.1f, 0.01f)
    }
}
