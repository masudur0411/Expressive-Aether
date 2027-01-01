package com.expressiveaether.app.data

import kotlin.math.exp
import kotlin.math.roundToInt

data class StargazingScore(
    val score: Int,
    val label: String,
    val detail: String
)

data class HeatStressInfo(
    val wbgtApproxC: Int,
    val label: String,
    val advice: String
)

/**
 * Pure on-device calculators for Stargazing Quality (0–100) and
 * Outdoor Heat Stress / Comfort (WBGT approximation).
 */
object OutdoorIndicesCalculator {

    fun calculateStargazingScore(
        weather: WeatherData,
        moonIlluminationPct: Int = 50
    ): StargazingScore {
        val skyBase = when (weather.condition) {
            WeatherCondition.CLEAR_DAY,
            WeatherCondition.CLEAR_NIGHT -> 92
            WeatherCondition.PARTLY_CLOUDY_DAY,
            WeatherCondition.PARTLY_CLOUDY_NIGHT -> 62
            WeatherCondition.CLOUDY -> 24
            WeatherCondition.FOG -> 14
            WeatherCondition.RAIN,
            WeatherCondition.HEAVY_RAIN,
            WeatherCondition.THUNDERSTORM,
            WeatherCondition.SNOW -> 5
        }
        val visBonus = when {
            weather.visibilityKm >= 18.0 -> 8
            weather.visibilityKm >= 10.0 -> 3
            weather.visibilityKm < 5.0 -> -15
            else -> -5
        }
        val humidityPenalty = when {
            weather.humidity > 85 -> -12
            weather.humidity > 70 -> -5
            else -> 0
        }
        // Bright moon washes out faint stars slightly on clear nights
        val moonPenalty = if (skyBase >= 60) ((moonIlluminationPct.coerceIn(0, 100) / 100.0) * 14.0).roundToInt() else 0

        val finalScore = (skyBase + visBonus + humidityPenalty - moonPenalty).coerceIn(0, 100)
        val label = when {
            finalScore >= 80 -> "Excellent"
            finalScore >= 60 -> "Good"
            finalScore >= 35 -> "Fair"
            else -> "Poor"
        }
        val detail = "Vis ${weather.visibilityKm.roundToInt()}km • Hum ${weather.humidity}%"
        return StargazingScore(score = finalScore, label = label, detail = detail)
    }

    fun calculateHeatStressIndex(weather: WeatherData): HeatStressInfo {
        val tempC = weather.currentTempC.toDouble()
        val rh = weather.humidity.coerceIn(0, 100).toDouble()
        // Magnus-Tetens water vapor pressure (hPa)
        val e = (rh / 100.0) * 6.105 * exp((17.27 * tempC) / (237.7 + tempC))
        // Australian BoM shaded WBGT approximation adjusted lightly for UV/wind
        val windCooling = (weather.windSpeedMs * 0.35).coerceAtMost(2.5)
        val sunLoad = (weather.uvIndex * 0.25).coerceAtMost(2.5)
        val wbgt = (0.567 * tempC + 0.393 * e + 3.94 - windCooling + sunLoad).roundToInt()

        val (label, advice) = when {
            wbgt >= 31 -> "Danger" to "Limit heavy outdoor activity"
            wbgt >= 28 -> "Warning" to "Take frequent shade & water breaks"
            wbgt >= 25 -> "Caution" to "Stay hydrated outdoors"
            wbgt >= 18 -> "Optimal" to "Comfortable outdoor conditions"
            else -> "Cool" to "Low heat stress risk"
        }
        return HeatStressInfo(wbgtApproxC = wbgt, label = label, advice = advice)
    }
}
