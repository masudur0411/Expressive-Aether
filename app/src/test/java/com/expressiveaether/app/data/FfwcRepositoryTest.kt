package com.expressiveaether.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FfwcRepositoryTest {

    // Real station objects captured from api.ffwc.gov.bd/data_load/stations/
    // on 2026-12-02 (trimmed to four stations). Station 121's danger level is
    // "-" in the real payload and must be excluded by the parser.
    private val stationsJson = """
[
{"id": 6, "coords": "22.194878,92.216246", "name": "Bandarban", "river": "Sangu", "basin": "SE Hill", "dangerlevel": "14.80", "riverhighestwaterlevel": "20.34", "division": "Chattogram", "district": "Bandarban", "upazilla": "Bandarban Sadar", "long": "92.216246", "lat": "22.194878", "status": 1, "rhwl": 20.34},
{"id": 32, "coords": "23.696849,90.419454", "name": "Dhaka", "river": "Buriganga", "basin": "Brahmaputra", "dangerlevel": "5.55", "riverhighestwaterlevel": "6.69", "division": "Dhaka", "district": "Dhaka", "upazilla": "Keraniganj", "long": "90.419454", "lat": "23.696849", "status": 1, "rhwl": 6.69},
{"id": 41, "coords": "23.881792,90.4013", "name": "Tongi", "river": "Tongi Khal", "basin": "Brahmaputra", "dangerlevel": "5.65", "riverhighestwaterlevel": "6.68", "division": "Dhaka", "district": "Gazipur", "upazilla": "Gazipur Sadar", "long": "90.401300", "lat": "23.881792", "status": 1, "rhwl": 6.68},
{"id": 121, "coords": "25.168699,90.669998", "name": "Bijoypur", "river": "Someswari", "basin": "Meghna", "dangerlevel": "-", "riverhighestwaterlevel": "17.55", "division": "Mymensingh", "district": "Netrokona", "upazilla": "Durgapur", "long": "90.669998", "lat": "25.168699", "status": 1, "rhwl": 17.55}
]
""".trimIndent()

    // Real recent-observed series for station 6 (Bandarban), captured
    // 2026-12-02 and trimmed to its last nine entries. Latest is
    // 2026-11-30 15:00 = 4.04 m; 24h earlier (2026-11-29 15:00) is 4.08 m.
    private val bandarbanObservedJson = """
{"6": [{"2026-11-29 06": "4.10"}, {"2026-11-29 09": "4.09"}, {"2026-11-29 12": "4.09"}, {"2026-11-29 15": "4.08"}, {"2026-11-29 18": "4.08"}, {"2026-11-30 06": "4.06"}, {"2026-11-30 09": "4.06"}, {"2026-11-30 12": "4.05"}, {"2026-11-30 15": "4.04"}]}
""".trimIndent()

    // The captured dry-season payload carried no observations for the two
    // Dhaka-area stations, so their series here are small synthetic ones in
    // the real payload format, used for the distance/cutoff tests.
    private val dhakaObservedJson = """
{"32": [{"2026-11-30 09": "1.70"}, {"2026-12-01 09": "1.78"}], "41": [{"2026-11-30 09": "2.10"}, {"2026-12-01 09": "2.02"}], "6": [{"2026-12-01 09": "4.04"}]}
""".trimIndent()

    private fun city(country: String, lat: Double = 23.8103, lon: Double = 90.4125): City =
        City(
            id = "test",
            name = "Test",
            nameEn = "Test",
            country = country,
            latitude = lat,
            longitude = lon
        )

    @Test
    fun `parseStations reads real fixture and skips missing danger level`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        assertEquals(3, stations.size)
        assertTrue(stations.none { it.id == 121 })

        val bandarban = stations.first { it.id == 6 }
        assertEquals("Bandarban", bandarban.name)
        assertEquals("Sangu", bandarban.river)
        assertEquals("Bandarban", bandarban.district)
        assertEquals(14.80, bandarban.dangerLevelM, 0.001)
        assertEquals(22.194878, bandarban.lat, 0.000001)
        assertEquals(92.216246, bandarban.lon, 0.000001)
    }

    @Test
    fun `parseObservations extracts the latest observation`() {
        val readings = FfwcRepository.parseObservations(bandarbanObservedJson)
        val series = readings[6] ?: error("station 6 missing")
        assertEquals(9, series.size)

        val latest = series.maxByOrNull { it.atMillis } ?: error("no observations")
        assertEquals(4.04, latest.levelM, 0.001)
        assertEquals(
            FfwcRepository.parseObservationTimeMillis("2026-11-30 15"),
            latest.atMillis
        )
        // Series comes back sorted by time.
        assertEquals(series.sortedBy { it.atMillis }, series)
    }

    @Test
    fun `observation times are Bangladesh time`() {
        // 2026-12-01 18:00 in Asia/Dhaka (UTC+6) is 12:00 UTC.
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(2026, Calendar.DECEMBER, 1, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        assertEquals(
            cal.timeInMillis,
            FfwcRepository.parseObservationTimeMillis("2026-12-01 18")
        )
    }

    @Test
    fun `status classification boundaries`() {
        // At or above the danger level is ABOVE_DANGER.
        assertEquals(FloodStatus.ABOVE_DANGER, FloodLevels.statusFor(14.80, 14.80))
        assertEquals(FloodStatus.ABOVE_DANGER, FloodLevels.statusFor(15.20, 14.80))
        // Exactly 0.50 m below is still WARNING; 0.51 m below is NORMAL.
        assertEquals(FloodStatus.WARNING, FloodLevels.statusFor(14.30, 14.80))
        assertEquals(FloodStatus.NORMAL, FloodLevels.statusFor(14.29, 14.80))
        assertEquals(FloodStatus.NORMAL, FloodLevels.statusFor(4.04, 14.80))
    }

    @Test
    fun `trend classification boundaries`() {
        assertEquals(FloodTrend.RISING, FloodLevels.trendFor(0.06))
        assertEquals(FloodTrend.FALLING, FloodLevels.trendFor(-0.06))
        assertEquals(FloodTrend.STEADY, FloodLevels.trendFor(0.05))
        assertEquals(FloodTrend.STEADY, FloodLevels.trendFor(-0.05))
        assertEquals(FloodTrend.STEADY, FloodLevels.trendFor(0.0))
    }

    @Test
    fun `real Bandarban series gives a steady trend`() {
        val readings = FfwcRepository.parseObservations(bandarbanObservedJson)
        val series = readings[6] ?: error("station 6 missing")
        val latest = series.maxByOrNull { it.atMillis } ?: error("no observations")
        // 4.04 vs 4.08 twenty-four hours earlier: -0.04 is inside the deadband.
        assertEquals(FloodTrend.STEADY, FfwcRepository.trendFor(series, latest))
    }

    @Test
    fun `nearbyStations sorts by distance and applies the 75 km cutoff`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        val readings = FfwcRepository.parseObservations(dhakaObservedJson)
        // Dhaka city centre: Tongi (~8 km) and Dhaka (~13 km) are in range;
        // Bandarban (~290 km) has observations but must be cut off.
        val nearby = FfwcRepository.nearbyStations(stations, readings, 23.8103, 90.4125)
        assertEquals(listOf(41, 32), nearby.map { it.id })
        assertTrue(nearby[0].distanceKm < nearby[1].distanceKm)
        assertTrue(nearby.all { it.distanceKm <= FfwcRepository.MAX_DISTANCE_KM })
    }

    @Test
    fun `stations without observations are excluded`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        // Bandarban town is right next to station 6, but with no readings
        // the station must not appear, and the state is NoStationsNearby.
        val nearby = FfwcRepository.nearbyStations(stations, emptyMap(), 22.1953, 92.2184)
        assertTrue(nearby.isEmpty())
        val state = FfwcRepository.buildState(stations, emptyMap(), 22.1953, 92.2184, 123L)
        assertTrue(state is FloodState.NoStationsNearby)
    }

    @Test
    fun `buildState is AllNormal for the real dry-season Bandarban data`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        val readings = FfwcRepository.parseObservations(bandarbanObservedJson)
        val state = FfwcRepository.buildState(stations, readings, 22.1953, 92.2184, 999L)
        assertTrue(state is FloodState.AllNormal)
        state as FloodState.AllNormal
        assertEquals(6, state.nearest.id)
        assertEquals(4.04, state.nearest.latestLevelM, 0.001)
        assertEquals(FloodTrend.STEADY, state.nearest.trend)
        assertEquals(state.nearest.latestObservedAtMillis, state.latestObservedAtMillis)
        assertEquals(999L, state.checkedAtMillis)
        assertEquals(FloodStationRange.NEARBY, state.range)
    }

    @Test
    fun `buildState falls back to nearest reporting stations when none are within 75 km`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        // Only Bandarban (station 6, ~290 km away) is reporting. Dhaka's own
        // gauges are silent — the dry-season Dhaka case from the real app.
        val readings = FfwcRepository.parseObservations(bandarbanObservedJson)
        val state = FfwcRepository.buildState(stations, readings, 23.8103, 90.4125, 555L)
        assertTrue(state is FloodState.AllNormal)
        state as FloodState.AllNormal
        assertEquals(FloodStationRange.FALLBACK, state.range)
        assertEquals(listOf(6), state.stations.map { it.id })
        assertEquals(6, state.nearest.id)
        assertTrue(state.nearest.distanceKm > FfwcRepository.MAX_DISTANCE_KM)
        assertEquals(555L, state.checkedAtMillis)
    }

    @Test
    fun `fallback is capped at the three nearest reporting stations, sorted by distance`() {
        // The three real fixture stations plus two synthetic ones, all
        // reporting; the city (Panchagarh, far north-west) is over 75 km
        // from every one of them.
        val fiveStationsJson = """
[
{"id": 6, "name": "Bandarban", "river": "Sangu", "basin": "SE Hill", "dangerlevel": "14.80", "district": "Bandarban", "long": "92.216246", "lat": "22.194878"},
{"id": 32, "name": "Dhaka", "river": "Buriganga", "basin": "Brahmaputra", "dangerlevel": "5.55", "district": "Dhaka", "long": "90.419454", "lat": "23.696849"},
{"id": 41, "name": "Tongi", "river": "Tongi Khal", "basin": "Brahmaputra", "dangerlevel": "5.65", "district": "Gazipur", "long": "90.401300", "lat": "23.881792"},
{"id": 201, "name": "Bogura", "river": "Karatoa", "basin": "Brahmaputra", "dangerlevel": "12.00", "district": "Bogura", "long": "89.370000", "lat": "24.850000"},
{"id": 202, "name": "Tetulia", "river": "Mahananda", "basin": "Ganges", "dangerlevel": "10.00", "district": "Panchagarh", "long": "89.000000", "lat": "25.700000"}
]
""".trimIndent()
        val readings = FfwcRepository.parseObservations(
            """{"6": [{"2026-12-01 09": "4.04"}], "32": [{"2026-12-01 09": "1.78"}], "41": [{"2026-12-01 09": "2.02"}], "201": [{"2026-12-01 09": "6.00"}], "202": [{"2026-12-01 09": "5.00"}]}"""
        )
        val stations = FfwcRepository.parseStations(fiveStationsJson)
        assertEquals(5, stations.size)

        val fallback = FfwcRepository.nearestReportingStations(stations, readings, 26.34, 88.55)
        // Tetulia (~84 km), Bogura (~185 km), Tongi (~330 km) — Dhaka and
        // Bandarban are further away and fall off the cap of three.
        assertEquals(listOf(202, 201, 41), fallback.map { it.id })
        assertTrue(fallback.all { it.distanceKm > FfwcRepository.MAX_DISTANCE_KM })
        assertTrue(fallback.zipWithNext().all { (a, b) -> a.distanceKm < b.distanceKm })

        val state = FfwcRepository.buildState(stations, readings, 26.34, 88.55, 7L)
        assertTrue(state is FloodState.AllNormal)
        state as FloodState.AllNormal
        assertEquals(FloodStationRange.FALLBACK, state.range)
        assertEquals(3, state.stations.size)
        assertEquals(202, state.nearest.id)
    }

    @Test
    fun `nearby stations are preferred and fallback stations never leak in`() {
        val stations = FfwcRepository.parseStations(stationsJson)
        // Bandarban town: station 6 is right there; station 32 (Dhaka) is
        // also reporting but ~290 km away — with a nearby hit present, the
        // state must contain station 6 only, flagged NEARBY.
        val readings = FfwcRepository.parseObservations(
            """{"6": [{"2026-12-01 09": "4.04"}], "32": [{"2026-12-01 09": "1.78"}]}"""
        )
        val state = FfwcRepository.buildState(stations, readings, 22.1953, 92.2184, 3L)
        assertTrue(state is FloodState.AllNormal)
        state as FloodState.AllNormal
        assertEquals(FloodStationRange.NEARBY, state.range)
        assertEquals(listOf(6), state.stations.map { it.id })
    }

    @Test
    fun `buildState detects warning and above danger`() {
        val stations = FfwcRepository.parseStations(stationsJson)

        val warningReadings = FfwcRepository.parseObservations(
            """{"6": [{"2026-11-29 15": "14.20"}, {"2026-11-30 15": "14.55"}]}"""
        )
        val warning = FfwcRepository.buildState(stations, warningReadings, 22.1953, 92.2184, 1L)
        assertTrue(warning is FloodState.WarningPresent)
        warning as FloodState.WarningPresent
        assertEquals(6, warning.worst.id)
        assertEquals(FloodStatus.WARNING, warning.worst.status)
        assertEquals(FloodTrend.RISING, warning.worst.trend)

        val aboveReadings = FfwcRepository.parseObservations(
            """{"6": [{"2026-11-29 15": "14.90"}, {"2026-11-30 15": "15.10"}]}"""
        )
        val above = FfwcRepository.buildState(stations, aboveReadings, 22.1953, 92.2184, 1L)
        assertTrue(above is FloodState.AboveDangerPresent)
        above as FloodState.AboveDangerPresent
        assertEquals(6, above.worst.id)
        assertEquals(0.30, above.worst.marginM, 0.001)
    }

    @Test
    fun `isBangladesh matches country labels only`() {
        assertTrue(FfwcRepository.isBangladesh(city(country = "Bangladesh")))
        assertTrue(FfwcRepository.isBangladesh(city(country = "বাংলাদেশ")))
        assertTrue(!FfwcRepository.isBangladesh(city(country = "India")))
        assertTrue(!FfwcRepository.isBangladesh(city(country = "")))
    }
}
