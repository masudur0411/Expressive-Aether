package com.expressiveaether.app.data

import com.expressiveaether.app.R

/**
 * Ambient weather sounds (Expressive Aether feature).
 *
 * Each sound is a short seamless loop bundled in res/raw, recorded from
 * freely licensed field recordings (Wikimedia Commons) and processed
 * into gentle background loops. Snow and hot-wind variants are derived
 * from the wind recording with muffled / dry EQ shaping.
 */
enum class AmbientSound(
    val resId: Int,
    val label: String
) {
    RAIN(R.raw.ambient_rain, "Rain"),
    STORM(R.raw.ambient_storm, "Thunderstorm"),
    WIND(R.raw.ambient_wind, "Wind"),
    HOT_WIND(R.raw.ambient_hotwind, "Hot wind"),
    SNOW(R.raw.ambient_snow, "Snowfall"),
    DAY(R.raw.ambient_day, "Clear day"),
    NIGHT(R.raw.ambient_night, "Night");

    companion object {
        fun fromName(name: String?): AmbientSound? =
            entries.firstOrNull { it.name == name }

        /**
         * Picks the sound matching the current weather.
         * Priority: thunderstorm > snow > rain > hot wind (loo) > strong wind
         * > clear day / clear night. Returns null when no sound fits
         * (calm cloudy / foggy weather stays silent).
         */
        fun forWeather(weather: WeatherData): AmbientSound? = when {
            weather.condition == WeatherCondition.THUNDERSTORM -> STORM
            weather.condition == WeatherCondition.SNOW -> SNOW
            weather.condition == WeatherCondition.RAIN ||
                weather.condition == WeatherCondition.HEAVY_RAIN -> RAIN
            weather.currentTempC >= 38 && weather.windSpeedKmH >= 15.0 -> HOT_WIND
            weather.windSpeedKmH >= 30.0 || weather.windGustsKmH >= 45.0 -> WIND
            (weather.condition == WeatherCondition.CLEAR ||
                weather.condition == WeatherCondition.FEW_CLOUDS) && weather.isDay -> DAY
            (weather.condition == WeatherCondition.CLEAR ||
                weather.condition == WeatherCondition.FEW_CLOUDS) && !weather.isDay -> NIGHT
            else -> null
        }
    }
}
