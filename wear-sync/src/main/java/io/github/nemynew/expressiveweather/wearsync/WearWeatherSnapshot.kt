package io.github.nemynew.expressiveweather.wearsync

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class WearConditionCode(val isPrecipitating: Boolean = false) {
    CLEAR(false),
    FEW_CLOUDS(false),
    CLOUDY(false),
    RAIN(true),
    HEAVY_RAIN(true),
    THUNDERSTORM(true),
    SNOW(true),
    FOG(false);

    companion object {
        fun fromName(name: String?): WearConditionCode {
            if (name.isNullOrBlank()) return CLEAR
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CLEAR
        }

        fun fromWmoCode(code: Int): WearConditionCode = when (code) {
            0 -> CLEAR
            1, 2 -> FEW_CLOUDS
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57, 61, 63, 80, 81 -> RAIN
            65, 66, 67, 82 -> HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> CLOUDY
        }
    }
}

@Serializable
enum class WearRainStatus {
    RAINING,
    RAIN_APPROACHING,
    RAIN_EXPECTED_TONIGHT,
    RAIN_EXPECTED_LATER,
    DRY;

    companion object {
        fun fromName(name: String?): WearRainStatus {
            if (name.isNullOrBlank()) return DRY
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DRY
        }
    }
}

@Serializable
data class WearPrecipBar(
    val timeLabel: String,
    val minutesFromNow: Int,
    val precipMmPerHour: Double,
    val probability: Int = 0
)

@Serializable
data class WearHourlyItem(
    val timeLabel: String,
    val hour: Int,
    val tempC: Int,
    val condition: WearConditionCode,
    val isDay: Boolean = true,
    val precipProb: Int = 0,
    val precipMm: Double = 0.0
)

@Serializable
data class WearDailyItem(
    val dayLabel: String,
    val dateLabel: String,
    val condition: WearConditionCode,
    val minTempC: Int,
    val maxTempC: Int,
    val precipProb: Int = 0
)

/**
 * スマホ (:app) ⇔ Wear OS (:wear) 間でやり取りする軽量天気スナップショット。
 * 気象庁250mナウキャスト5分刻み降水バー、US AQI、UV、警報、10言語・単位設定をすべて含む。
 */
@Serializable
data class WearWeatherSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val cityName: String,
    val country: String = "",
    val latitude: Double = 35.6895,
    val longitude: Double = 139.6917,
    val languageCode: String = "ja",
    val useFahrenheit: Boolean = false,
    val windUnitId: String = "follow_language",
    val currentTempC: Int,
    val feelsLikeC: Int,
    val minTempC: Int,
    val maxTempC: Int,
    val condition: WearConditionCode,
    val conditionName: String = "",
    val isDay: Boolean = true,
    val humidity: Int = 50,
    val uvIndex: Int = 0,
    val windSpeedKmH: Double = 0.0,
    val windDirection: String = "",
    val windDegree: Float = 0f,
    val pressureHpa: Int = 1013,
    val visibilityKm: Double = 10.0,
    val dewPointC: Int = 8,
    val sunrise: String = "06:00",
    val sunset: String = "18:00",
    val dayProgress: Float = 0.5f,
    val precipitationSumMm: Double = 0.0,
    val usAqi: Int = 0,
    val aqiAvailable: Boolean = true,
    val rainStatus: WearRainStatus = WearRainStatus.DRY,
    val rainHeadline: String = "",
    val rainSubText: String = "",
    val rainMinutesRemaining: Int? = null,
    val currentPrecipMm: Double = 0.0,
    val peakPrecipMm: Double = 0.0,
    val maxPrecipProb: Int = 0,
    val precipBars: List<WearPrecipBar> = emptyList(),
    val precipIntervalMinutes: Int = 5,
    val hourly: List<WearHourlyItem> = emptyList(),
    val daily: List<WearDailyItem> = emptyList(),
    val alertHeadline: String? = null,
    val alertLevel: Int = 0,
    val sourceLabel: String = "",
    val isFromPhone: Boolean = true,
    val syncedAtMillis: Long = System.currentTimeMillis()
) {
    fun convertTemp(tempC: Int): Int =
        if (useFahrenheit) ((tempC * 9.0 / 5.0) + 32.0).roundToInt() else tempC

    fun formatTemp(tempC: Int, withUnit: Boolean = false): String {
        val v = convertTemp(tempC)
        return if (withUnit) "$v°${if (useFahrenheit) "F" else "C"}" else "$v°"
    }

    fun formatWindSpeed(): String {
        val kmh = if (windSpeedKmH.isFinite() && windSpeedKmH >= 0.0) windSpeedKmH else 0.0
        val useMsDefault = languageCode in setOf("ja", "ko", "zh-Hans", "zh-Hant", "ru")
        return when (windUnitId) {
            "ms" -> String.format(Locale.US, "%.1fm/s", kmh / 3.6)
            "mph" -> String.format(Locale.US, "%.0fmph", kmh * 0.621371)
            "kmh" -> String.format(Locale.US, "%.0fkm/h", kmh)
            else -> if (useMsDefault) {
                String.format(Locale.US, "%.1fm/s", kmh / 3.6)
            } else {
                String.format(Locale.US, "%.0fkm/h", kmh)
            }
        }
    }

    fun resolvedConditionName(): String =
        conditionName.takeIf { it.isNotBlank() } ?: WearLocalization.conditionLabel(condition, languageCode)

    fun hasActiveRainInNextHour(): Boolean =
        rainStatus == WearRainStatus.RAINING ||
            rainStatus == WearRainStatus.RAIN_APPROACHING ||
            precipBars.any { it.precipMmPerHour >= 0.1 } ||
            currentPrecipMm >= 0.1

    fun toJson(): String = serializerJson.encodeToString(this)

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        private val serializerJson = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
            isLenient = true
        }

        fun fromJson(raw: String?): WearWeatherSnapshot? {
            if (raw.isNullOrBlank()) return null
            return try {
                serializerJson.decodeFromString<WearWeatherSnapshot>(raw)
            } catch (_: Exception) {
                null
            }
        }

        /**
         * ウォッチフェイス編集画面・タイルプレビュー・初回読み込み前の見本データ。
         */
        fun sample(languageCode: String = WearLocalization.deviceLanguageCode()): WearWeatherSnapshot {
            val lang = WearLocalization.normalizeLanguageCode(languageCode)
            return WearWeatherSnapshot(
                cityName = WearLocalization.defaultCityLabel(lang),
                country = WearLocalization.defaultCountryLabel(lang),
                languageCode = lang,
                currentTempC = 17,
                feelsLikeC = 16,
                minTempC = 11,
                maxTempC = 21,
                condition = WearConditionCode.FEW_CLOUDS,
                conditionName = WearLocalization.conditionLabel(WearConditionCode.FEW_CLOUDS, lang),
                isDay = true,
                humidity = 54,
                uvIndex = 5,
                windSpeedKmH = 11.5,
                windDirection = WearLocalization.cardinalDirection(135f, lang),
                windDegree = 135f,
                pressureHpa = 1015,
                visibilityKm = 16.0,
                dewPointC = 9,
                sunrise = "06:28",
                sunset = "16:28",
                dayProgress = 0.62f,
                precipitationSumMm = 2.4,
                usAqi = 36,
                aqiAvailable = true,
                rainStatus = WearRainStatus.RAIN_APPROACHING,
                rainHeadline = WearLocalization.rainInMinutes(15, lang),
                rainSubText = "",
                rainMinutesRemaining = 15,
                currentPrecipMm = 0.0,
                peakPrecipMm = 3.2,
                maxPrecipProb = 65,
                precipIntervalMinutes = 5,
                precipBars = listOf(
                    WearPrecipBar(WearLocalization.nowLabel(lang), 0, 0.0, 10),
                    WearPrecipBar("+5", 5, 0.0, 20),
                    WearPrecipBar("+10", 10, 0.3, 35),
                    WearPrecipBar("+15", 15, 1.2, 55),
                    WearPrecipBar("+20", 20, 2.4, 65),
                    WearPrecipBar("+25", 25, 3.2, 65),
                    WearPrecipBar("+30", 30, 2.8, 60),
                    WearPrecipBar("+35", 35, 1.9, 50),
                    WearPrecipBar("+40", 40, 1.0, 40),
                    WearPrecipBar("+45", 45, 0.4, 25),
                    WearPrecipBar("+50", 50, 0.1, 15),
                    WearPrecipBar("+55", 55, 0.0, 10)
                ),
                hourly = listOf(
                    WearHourlyItem("15:00", 15, 17, WearConditionCode.FEW_CLOUDS, true, 20, 0.0),
                    WearHourlyItem("16:00", 16, 16, WearConditionCode.RAIN, true, 65, 2.4),
                    WearHourlyItem("17:00", 17, 15, WearConditionCode.RAIN, true, 50, 1.1),
                    WearHourlyItem("18:00", 18, 14, WearConditionCode.CLOUDY, false, 20, 0.0),
                    WearHourlyItem("19:00", 19, 13, WearConditionCode.FEW_CLOUDS, false, 10, 0.0),
                    WearHourlyItem("20:00", 20, 12, WearConditionCode.CLEAR, false, 5, 0.0)
                ),
                daily = listOf(
                    WearDailyItem(WearLocalization.todayLabel(lang), "11/28", WearConditionCode.FEW_CLOUDS, 11, 21, 65),
                    WearDailyItem("+1d", "11/29", WearConditionCode.CLEAR, 9, 20, 10),
                    WearDailyItem("+2d", "11/30", WearConditionCode.CLOUDY, 10, 18, 30),
                    WearDailyItem("+3d", "12/01", WearConditionCode.RAIN, 12, 16, 80),
                    WearDailyItem("+4d", "12/02", WearConditionCode.CLEAR, 8, 17, 10)
                ),
                sourceLabel = "Expressive Weather",
                isFromPhone = true
            )
        }
    }
}
