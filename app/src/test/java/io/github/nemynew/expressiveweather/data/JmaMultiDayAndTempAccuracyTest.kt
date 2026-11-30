package io.github.nemynew.expressiveweather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class JmaMultiDayAndTempAccuracyTest {

    private val asahikawa = City(
        id = "asahikawa",
        name = "旭川市",
        nameEn = "Asahikawa",
        country = "日本 北海道",
        latitude = 43.7706,
        longitude = 142.3649
    )

    private val hakodate = City(
        id = "hakodate",
        name = "函館市",
        nameEn = "Hakodate",
        country = "日本 北海道",
        latitude = 41.7687,
        longitude = 140.7288
    )

    private val kushiro = City(
        id = "kushiro",
        name = "釧路市",
        nameEn = "Kushiro",
        country = "日本 北海道",
        latitude = 42.9849,
        longitude = 144.3814
    )

    private val sapporo = City(
        id = "sapporo",
        name = "札幌市",
        nameEn = "Sapporo",
        country = "日本 北海道",
        latitude = 43.0618,
        longitude = 141.3545
    )

    @Test
    fun jmaAreaResolver_hokkaidoCities_doNotGetOverriddenBySapporo() {
        // #9: country="日本 北海道" によって旭川・函館・釧路が札幌(016000)に誤爆されないこと
        val asahikawaArea = JmaAreaResolver.resolve(
            asahikawa.latitude, asahikawa.longitude, asahikawa.name, asahikawa.country
        )
        assertEquals("012000", asahikawaArea.officeCode)
        assertEquals("12442", asahikawaArea.stationCode)

        val hakodateArea = JmaAreaResolver.resolve(
            hakodate.latitude, hakodate.longitude, hakodate.name, hakodate.country
        )
        assertEquals("017000", hakodateArea.officeCode)

        val kushiroArea = JmaAreaResolver.resolve(
            kushiro.latitude, kushiro.longitude, kushiro.name, kushiro.country
        )
        assertEquals("014100", kushiroArea.officeCode)

        val sapporoArea = JmaAreaResolver.resolve(
            sapporo.latitude, sapporo.longitude, sapporo.name, sapporo.country
        )
        assertEquals("016000", sapporoArea.officeCode)

        // 英語都市名でも旭川が 012000 に解決されること
        val asahikawaEn = JmaAreaResolver.resolve(
            asahikawa.latitude, asahikawa.longitude, "Asahikawa", "Japan Hokkaido"
        )
        assertEquals("012000", asahikawaEn.officeCode)
    }

    @Test
    fun resolveCurrentTempC_fallsBackToOpenMeteoOrForecastInsteadOfBogus20C() {
        // #9: AMeDAS 実測があるときは最優先
        assertEquals(
            -4,
            JmaWeatherParser.resolveCurrentTempC(
                observedAmedasTemp = -4,
                supplementaryCurrentTemp = -2,
                supplementaryHourlyTemp = -1,
                expectedTodayMin = -6,
                expectedTodayMax = 1
            )
        )

        // #9: AMeDAS 欠測時は Open-Meteo current.temperature_2m にフォールバック（20℃/21℃にならない）
        assertEquals(
            -3,
            JmaWeatherParser.resolveCurrentTempC(
                observedAmedasTemp = null,
                supplementaryCurrentTemp = -3,
                supplementaryHourlyTemp = -2,
                expectedTodayMin = -6,
                expectedTodayMax = 1
            )
        )

        // #9: Open-Meteo current も欠測なら時間別気温にフォールバック
        assertEquals(
            -2,
            JmaWeatherParser.resolveCurrentTempC(
                observedAmedasTemp = null,
                supplementaryCurrentTemp = null,
                supplementaryHourlyTemp = -2,
                expectedTodayMin = -6,
                expectedTodayMax = 1
            )
        )

        // #9: Open-Meteo 全体が未取得なら JMA 予報の中央値にフォールバック
        assertEquals(
            -2,
            JmaWeatherParser.resolveCurrentTempC(
                observedAmedasTemp = null,
                supplementaryCurrentTemp = null,
                supplementaryHourlyTemp = null,
                expectedTodayMin = -6,
                expectedTodayMax = 2
            )
        )
    }

    @Test
    fun synthesizeDiurnalDayHourlyForecast_generatesFull24HourTimelineForTargetDay() {
        // #13: 明日以降の 0:00〜23:00 の24時間タイムラインが対象日の最高・最低気温で生成されること
        val jst = TimeZone.getTimeZone("Asia/Tokyo")
        val tomorrowCal = Calendar.getInstance(jst).apply { add(Calendar.DAY_OF_YEAR, 1) }

        val hourly = JmaWeatherParser.synthesizeDiurnalDayHourlyForecast(
            dayMin = -5,
            dayMax = 3,
            dayPop = 70,
            dayCondition = WeatherCondition.SNOW,
            daySunrise = "06:40",
            daySunset = "16:00",
            baseWindSpeedKmH = 12.0,
            latitude = asahikawa.latitude,
            dayCal = tomorrowCal,
            timeZone = jst
        )

        assertEquals(24, hourly.size)
        assertEquals("0:00", hourly.first().timeLabel)
        assertEquals("23:00", hourly.last().timeLabel)
        assertNotEquals("現在", hourly.first().timeLabel)
        assertEquals(-5, hourly[5].tempC) // 5時が最低気温
        assertEquals(3, hourly[14].tempC) // 14時が最高気温
        assertEquals(WeatherCondition.SNOW, hourly[12].condition)
        assertEquals(70, hourly[12].precipProb)
        assertTrue(hourly[12].isDay)
        assertTrue(!hourly[2].isDay)
        assertTrue(!hourly[22].isDay)
    }

    @Test
    fun mapWmoWeatherCode_mapsPrecipitationAndClearConditionsAccurately() {
        assertEquals(WeatherCondition.CLEAR, JmaWeatherParser.mapWmoWeatherCode(0, true))
        assertEquals(WeatherCondition.CLOUDY, JmaWeatherParser.mapWmoWeatherCode(3, true))
        assertEquals(WeatherCondition.RAIN, JmaWeatherParser.mapWmoWeatherCode(61, true))
        assertEquals(WeatherCondition.HEAVY_RAIN, JmaWeatherParser.mapWmoWeatherCode(65, true))
        assertEquals(WeatherCondition.SNOW, JmaWeatherParser.mapWmoWeatherCode(73, false))
        assertEquals(WeatherCondition.THUNDERSTORM, JmaWeatherParser.mapWmoWeatherCode(95, true))
    }
}
