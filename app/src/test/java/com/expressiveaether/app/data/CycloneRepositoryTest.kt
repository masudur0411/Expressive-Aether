package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CycloneRepositoryTest {

    private fun utcMillis(year: Int, month1: Int, day: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(year, month1 - 1, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // Real ABIO10 captured 2026-12-02: NIO quiet, one South Indian Ocean
    // disturbance (which must be ignored — Section 1 only).
    private val abioQuiet = """
ABIO10 PGTW 011800
MSGID/GENADMIN/JOINT TYPHOON WRNCEN PEARL HARBOR HI//
SUBJ/SIGNIFICANT TROPICAL WEATHER ADVISORY FOR THE INDIAN
OCEAN/011800Z-021800ZDEC2026//
RMKS/
1. NORTH INDIAN OCEAN AREA (MALAY PENINSULA WEST TO COAST OF AFRICA):
   A. TROPICAL CYCLONE SUMMARY: NONE.
   B. TROPICAL DISTURBANCE SUMMARY: NONE.
   C. SUBTROPICAL SYSTEM SUMMARY: NONE.
2. SOUTH INDIAN OCEAN AREA (135E WEST TO COAST OF AFRICA):
   A. TROPICAL CYCLONE SUMMARY: NONE.
   B. TROPICAL DISTURBANCE SUMMARY:
      (1) THE AREA OF CONVECTION (INVEST 90S) PREVIOUSLY LOCATED NEAR
3.5S 95.1E IS NOW LOCATED NEAR 3.5S 95.9E. MAXIMUM SUSTAINED
SURFACE WINDS ARE ESTIMATED AT 18 TO 23 KNOTS. THE POTENTIAL FOR THE
DEVELOPMENT OF A SIGNIFICANT TROPICAL CYCLONE WITHIN THE NEXT 24 HOURS
IS UPGRADED TO MEDIUM.
   C. SUBTROPICAL SYSTEM SUMMARY: NONE.//
NNNN
""".trimIndent()

    // Real WTIO21 TCFA captured 2026-12-02 (issued on the 16th at 0730Z).
    private val tcfa92b = """
WTIO21 PGTW 160730
MSGID/GENADMIN/JOINT TYPHOON WRNCEN PEARL HARBOR HI//
SUBJ/TROPICAL CYCLONE FORMATION ALERT (INVEST 92B)//
RMKS/
1. FORMATION OF A SIGNIFICANT TROPICAL CYCLONE IS POSSIBLE WITHIN
080 NM EITHER SIDE OF A LINE FROM 11.6N 87.0E TO 13.7N 84.8E
WITHIN THE NEXT 12 TO 24 HOURS. AVAILABLE DATA DOES NOT JUSTIFY
ISSUANCE OF NUMBERED TROPICAL CYCLONE WARNINGS AT THIS TIME.
WINDS IN THE AREA ARE ESTIMATED TO BE 28 TO 33 KNOTS. METSAT
IMAGERY AT 160730Z INDICATES THAT A CIRCULATION CENTER IS LOCATED
NEAR 11.6N 85.8E. THE SYSTEM IS MOVING NORTH-NORTHWESTWARD AT 07
KNOTS.
2. REMARKS: THE AREA OF CONVECTION (INVEST 92B) PREVIOUSLY LOCATED NEAR
10.7N 86.7E IS NOW LOCATED NEAR 11.6N 85.8E, APPROXIMATELY 338 NM EAST-
SOUTHEAST OF CHENNAI, INDIA. MAXIMUM SUSTAINED SURFACE WINDS ARE ESTIMATED AT 28 TO 33 KNOTS.
MINIMUM SEA LEVEL PRESSURE IS ESTIMATED TO BE NEAR 1004 MB. THE
POTENTIAL FOR THE DEVELOPMENT OF A SIGNIFICANT TROPICAL CYCLONE
WITHIN THE NEXT 24 HOURS IS HIGH.
3. THIS ALERT WILL BE REISSUED, UPGRADED TO WARNING OR CANCELLED BY
170730Z.//
NNNN
""".trimIndent()

    // Crafted numbered warning in the standard JTWC format.
    private val warning05b = """
WTIO21 PGTW 160600
MSGID/GENADMIN/JOINT TYPHOON WRNCEN PEARL HARBOR HI//
SUBJ/TROPICAL CYCLONE 05B (MOCHA) WARNING NR 012//
RMKS/
WARNING POSITION:
160600Z --- NEAR 15.2N 88.5E
MOVEMENT PAST 6 HOURS - 320 DEGREES AT 07 KT
MAX SUSTAINED WINDS - 55 KT, GUSTS 70 KT
FORECASTS:
12 HRS, VALID AT:
161800Z --- NEAR 16.4N 87.6E
MAX SUSTAINED WINDS - 65 KT, GUSTS 80 KT
24 HRS, VALID AT:
170600Z --- NEAR 17.8N 86.5E
MAX SUSTAINED WINDS - 75 KT, GUSTS 90 KT
72 HRS, VALID AT:
190600Z --- NEAR 20.1N 84.0E
MAX SUSTAINED WINDS - 45 KT, GUSTS 55 KT//
NNNN
""".trimIndent()

    @Test
    fun abio_quietNio_ignoresSouthIndianOcean() {
        val now = utcMillis(2026, 12, 2, 2, 0)
        val result = CycloneRepository.parseAbio(abioQuiet, now)
        assertNotNull(result)
        assertTrue(result!!.fresh)
        assertNull("South Indian Ocean content must not leak into Section 1", result.summaryText)
    }

    @Test
    fun abio_disturbanceInSection1_producesSummary() {
        val watch = abioQuiet.replace(
            "   B. TROPICAL DISTURBANCE SUMMARY: NONE.\n   C. SUBTROPICAL SYSTEM SUMMARY: NONE.\n2. SOUTH",
            "   B. TROPICAL DISTURBANCE SUMMARY:\n      (1) THE AREA OF CONVECTION (INVEST 94B) IS LOCATED NEAR\n" +
                "9.0N 92.0E. MAXIMUM SUSTAINED SURFACE WINDS ARE ESTIMATED AT\n" +
                "18 TO 23 KNOTS. THE POTENTIAL FOR DEVELOPMENT IS LOW.\n   C. SUBTROPICAL SYSTEM SUMMARY: NONE.\n2. SOUTH"
        )
        val now = utcMillis(2026, 12, 2, 2, 0)
        val result = CycloneRepository.parseAbio(watch, now)
        assertNotNull(result)
        assertNotNull(result!!.summaryText)
        assertTrue(result.summaryText!!.contains("INVEST 94B"))
    }

    @Test
    fun abio_stale_isNotFresh() {
        // Issued 011800; checked 5 days later -> older than the 36h window.
        val now = utcMillis(2026, 12, 6, 2, 0)
        val result = CycloneRepository.parseAbio(abioQuiet, now)
        assertNotNull(result)
        assertTrue(!result!!.fresh)
    }

    @Test
    fun tcfa_parsesInvestWindsCenterAndFormationLine() {
        val now = utcMillis(2026, 11, 16, 9, 0) // 1.5h after issue -> fresh
        val alert = CycloneRepository.parseFormationAlert(tcfa92b, now)
        assertNotNull(alert)
        alert!!
        assertEquals("92B", alert.investId)
        assertEquals(28, alert.windMinKt)
        assertEquals(33, alert.windMaxKt)
        assertEquals(11.6, alert.center!!.lat, 0.001)
        assertEquals(85.8, alert.center!!.lon, 0.001)
        assertEquals(11.6, alert.formationFrom!!.lat, 0.001)
        assertEquals(87.0, alert.formationFrom!!.lon, 0.001)
        assertEquals(13.7, alert.formationTo!!.lat, 0.001)
        assertEquals(84.8, alert.formationTo!!.lon, 0.001)
        assertEquals("HIGH", alert.developmentPotential)
        assertNotNull(alert.movementText)
        assertTrue(alert.movementText!!.contains("north-northwestward", ignoreCase = true))
        assertTrue(alert.summaryText.contains("INVEST 92B"))
    }

    @Test
    fun tcfa_stale_returnsNull() {
        // The same real TCFA checked on 2026-12-02 is weeks old -> inactive.
        val now = utcMillis(2026, 12, 2, 2, 0)
        assertNull(CycloneRepository.parseFormationAlert(tcfa92b, now))
    }

    @Test
    fun warning_parsesStormAndForecastTrack() {
        val now = utcMillis(2026, 11, 16, 9, 0) // 3h after issue -> fresh
        val storm = CycloneRepository.parseWarning(warning05b, now)
        assertNotNull(storm)
        storm!!
        assertEquals("05B", storm.designator)
        assertEquals("MOCHA", storm.name)
        assertEquals(12, storm.warningNumber)
        assertEquals(15.2, storm.position!!.lat, 0.001)
        assertEquals(88.5, storm.position!!.lon, 0.001)
        assertEquals(55, storm.maxWindKt)
        assertEquals(70, storm.gustKt)
        assertEquals("Severe Cyclonic Storm", storm.category)
        assertNotNull(storm.movementText)
        assertTrue(storm.movementText!!.contains("320 degrees"))
        assertEquals(3, storm.forecasts.size)
        val first = storm.forecasts[0]
        assertEquals(12, first.hoursAhead)
        assertEquals(16.4, first.position.lat, 0.001)
        assertEquals(87.6, first.position.lon, 0.001)
        assertEquals(65, first.maxWindKt)
        assertEquals(80, first.gustKt)
        assertEquals(utcMillis(2026, 11, 16, 18, 0), first.validAtMillis)
        assertEquals(72, storm.forecasts[2].hoursAhead)
    }

    @Test
    fun warning_stale_returnsNull() {
        val now = utcMillis(2026, 11, 17, 9, 0) // 27h after issue -> > 12h window
        assertNull(CycloneRepository.parseWarning(warning05b, now))
    }

    @Test
    fun parsers_doNotCrossMatch() {
        val now = utcMillis(2026, 11, 16, 9, 0)
        assertNull(CycloneRepository.parseWarning(tcfa92b, now))
        assertNull(CycloneRepository.parseFormationAlert(warning05b, now))
    }

    @Test
    fun resolveIssueTime_monthRolloverStepsBack() {
        // On Dec 1, a product dated the 30th at 1800Z belongs to Nov 30.
        val now = utcMillis(2026, 12, 1, 2, 0)
        val resolved = CycloneRepository.resolveIssueTimeMillis(30, 18, 0, now)
        assertEquals(utcMillis(2026, 11, 30, 18, 0), resolved)
    }

    @Test
    fun category_imdBoundaries() {
        assertEquals("Low Pressure Area", CycloneCategory.fromWindKt(16))
        assertEquals("Depression", CycloneCategory.fromWindKt(17))
        assertEquals("Depression", CycloneCategory.fromWindKt(27))
        assertEquals("Deep Depression", CycloneCategory.fromWindKt(28))
        assertEquals("Deep Depression", CycloneCategory.fromWindKt(33))
        assertEquals("Cyclonic Storm", CycloneCategory.fromWindKt(34))
        assertEquals("Cyclonic Storm", CycloneCategory.fromWindKt(47))
        assertEquals("Severe Cyclonic Storm", CycloneCategory.fromWindKt(48))
        assertEquals("Severe Cyclonic Storm", CycloneCategory.fromWindKt(63))
        assertEquals("Very Severe Cyclonic Storm", CycloneCategory.fromWindKt(64))
        assertEquals("Very Severe Cyclonic Storm", CycloneCategory.fromWindKt(89))
        assertEquals("Extremely Severe Cyclonic Storm", CycloneCategory.fromWindKt(90))
        assertEquals("Extremely Severe Cyclonic Storm", CycloneCategory.fromWindKt(119))
        assertEquals("Super Cyclonic Storm", CycloneCategory.fromWindKt(120))
    }
}
