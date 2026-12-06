package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WatchAlertNotifierTest {

    // ---- prune ----

    @Test
    fun prune_keepsOnlyStillActiveIds() {
        val previous = setOf("a", "b", "c")
        assertEquals(setOf("b", "c"), pruneNotified(previous, setOf("b", "c", "d")))
    }

    @Test
    fun prune_emptyActive_clearsEverything() {
        assertTrue(pruneNotified(setOf("a"), emptySet()).isEmpty())
    }

    // ---- cyclone identities ----

    private fun storm(designator: String = "05B", name: String? = "MOCHA") = CycloneStorm(
        designator = designator,
        name = name,
        warningNumber = 7,
        issuedAtMillis = 1_700_000_000_000L,
        position = CyclonePosition(15.2, 88.5),
        maxWindKt = 55,
        gustKt = 65,
        movementText = null,
        forecasts = emptyList(),
        rawText = null
    )

    @Test
    fun cycloneIdentity_activeStorm_usesDesignatorAndName() {
        assertEquals(
            "active:05B:MOCHA",
            cycloneIdentityFor(CycloneState.Active(storm(), advisoryText = null))
        )
    }

    @Test
    fun cycloneIdentity_unnamedStorm_usesDesignatorOnly() {
        assertEquals(
            "active:06A:",
            cycloneIdentityFor(CycloneState.Active(storm("06A", null), advisoryText = null))
        )
    }

    @Test
    fun cycloneIdentity_newWarningNumber_sameStorm_sameIdentity() {
        // A re-issued warning for the same system must not buzz again.
        val first = cycloneIdentityFor(CycloneState.Active(storm(), null))
        val reissued = cycloneIdentityFor(
            CycloneState.Active(storm().copy(warningNumber = 8, issuedAtMillis = 1_700_021_600_000L), null)
        )
        assertEquals(first, reissued)
    }

    @Test
    fun cycloneIdentity_formationAlert_usesInvestAndIssueTime() {
        val alert = CycloneFormationAlert(
            investId = "92B",
            issuedAtMillis = 1_700_000_000_000L,
            center = null,
            windMinKt = 20,
            windMaxKt = 25,
            formationFrom = null,
            formationTo = null,
            movementText = null,
            developmentPotential = "HIGH",
            summaryText = "Formation alert text"
        )
        assertEquals("tcfa:92B:1700000000000", cycloneIdentityFor(CycloneState.FormationAlert(alert)))
    }

    @Test
    fun cycloneIdentity_quietAndWatch_areNull() {
        assertNull(cycloneIdentityFor(CycloneState.Quiet(checkedAtMillis = 0L)))
        assertNull(cycloneIdentityFor(CycloneState.Watch(summaryText = "x", checkedAtMillis = 0L)))
        assertNull(cycloneIdentityFor(CycloneState.Unavailable))
    }

    // ---- flood identities ----

    /** 2026-12-02 10:00 UTC = 16:00 in Dhaka -> Dhaka date 2026-12-02. */
    private val observedMillis: Long = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(2026, Calendar.DECEMBER, 2, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun station(id: Int, level: Double, danger: Double) = FloodStation(
        id = id,
        name = "Station$id",
        river = "River$id",
        basin = "Brahmaputra",
        district = "District",
        lat = 25.0,
        lon = 90.0,
        dangerLevelM = danger,
        latestLevelM = level,
        latestObservedAtMillis = observedMillis,
        trend = FloodTrend.RISING,
        distanceKm = 12.0
    )

    @Test
    fun floodIdentities_warningPresent_onlyNonNormalStations() {
        val warning = station(1, level = 9.80, danger = 10.00) // 0.20 below -> WARNING
        val normal = station(2, level = 8.00, danger = 10.00)
        val state = FloodState.WarningPresent(
            stations = listOf(warning, normal),
            worst = warning,
            latestObservedAtMillis = observedMillis,
            checkedAtMillis = observedMillis
        )
        val ids = floodIdentitiesFor(state)
        assertEquals(setOf("1:WARNING:2026-12-02"), ids.keys)
        assertEquals(warning, ids["1:WARNING:2026-12-02"])
    }

    @Test
    fun floodIdentities_aboveDanger_statusInIdentity() {
        val above = station(3, level = 10.40, danger = 10.00)
        val state = FloodState.AboveDangerPresent(
            stations = listOf(above),
            worst = above,
            latestObservedAtMillis = observedMillis,
            checkedAtMillis = observedMillis
        )
        assertEquals(setOf("3:ABOVE_DANGER:2026-12-02"), floodIdentitiesFor(state).keys)
    }

    @Test
    fun floodIdentities_escalation_changesIdentity() {
        val warning = station(1, level = 9.80, danger = 10.00)
        val above = station(1, level = 10.10, danger = 10.00)
        assertTrue(floodIdentity(warning) != floodIdentity(above))
    }

    @Test
    fun floodIdentities_allNormalAndUnavailable_areEmpty() {
        val normal = station(1, level = 8.00, danger = 10.00)
        val allNormal = FloodState.AllNormal(
            stations = listOf(normal),
            nearest = normal,
            latestObservedAtMillis = observedMillis,
            checkedAtMillis = observedMillis
        )
        assertTrue(floodIdentitiesFor(allNormal).isEmpty())
        assertTrue(floodIdentitiesFor(FloodState.Unavailable).isEmpty())
    }
}
