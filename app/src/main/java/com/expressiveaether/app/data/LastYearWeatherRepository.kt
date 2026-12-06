package com.expressiveaether.app.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** High/low (°C) recorded on the same calendar date one year ago. */
data class LastYearWeather(
    val highC: Int,
    val lowC: Int,
    /** Display label of that date, e.g. "6 Dec 2025". */
    val dateLabel: String
)

/**
 * Pure comparison line for the "Last year today" card: compares today's
 * forecast high with last year's actual high, in the user's unit.
 */
internal fun lastYearComparisonLine(todayHighC: Int, lastYearHighC: Int, unit: TemperatureUnit): String {
    val delta = abs(unit.convert(todayHighC) - unit.convert(lastYearHighC))
    return when {
        todayHighC > lastYearHighC -> "Today is $delta${unit.symbol} warmer than last year"
        todayHighC < lastYearHighC -> "Today is $delta${unit.symbol} cooler than last year"
        else -> "About the same as last year"
    }
}

/**
 * Expressive Aether — fetches last year's weather for the same date from
 * the free Open-Meteo Archive API (no key). The answer for a given
 * city + date never changes, so successful results are cached permanently
 * in prefs (plus an in-memory cache). Never throws: any failure returns
 * null and the card simply hides.
 */
object LastYearWeatherRepository {
    private const val TAG = "LastYearWeather"
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_PREFIX = "last_year_weather_"

    private val mutex = Mutex()
    private val memoryCache = mutableMapOf<String, LastYearWeather>()

    suspend fun getLastYearWeather(context: Context, city: City): LastYearWeather? {
        // Calendar/SimpleDateFormat (not java.time) — minSdk is 24.
        val lastYearCal = Calendar.getInstance().apply { add(Calendar.YEAR, -1) }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(lastYearCal.time)
        val dateLabel = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(lastYearCal.time)
        val key = KEY_PREFIX + String.format(
            Locale.US, "%.2f_%.2f_%s", city.latitude, city.longitude, dateStr
        )

        memoryCache[key]?.let { return it }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(key, null)?.let { cached ->
            parseCached(cached, dateLabel)?.let { parsed ->
                memoryCache[key] = parsed
                return parsed
            }
        }

        return mutex.withLock {
            memoryCache[key]?.let { return@withLock it }
            val fetched = fetchFromArchive(city, dateStr, dateLabel) ?: return@withLock null
            memoryCache[key] = fetched
            prefs.edit()
                .putString(key, "${fetched.highC},${fetched.lowC}")
                .apply()
            fetched
        }
    }

    private fun parseCached(raw: String, dateLabel: String): LastYearWeather? {
        val parts = raw.split(",")
        if (parts.size != 2) return null
        val high = parts[0].trim().toIntOrNull() ?: return null
        val low = parts[1].trim().toIntOrNull() ?: return null
        return LastYearWeather(high, low, dateLabel)
    }

    private suspend fun fetchFromArchive(city: City, dateStr: String, dateLabel: String): LastYearWeather? {
        val url = "https://archive-api.open-meteo.com/v1/archive" +
            "?latitude=${city.latitude}&longitude=${city.longitude}" +
            "&start_date=$dateStr&end_date=$dateStr" +
            "&daily=temperature_2m_max,temperature_2m_min&timezone=auto"
        val text = AppHttpClient.getTextOrNull(url) ?: return null
        return try {
            val daily = JSONObject(text).optJSONObject("daily") ?: return null
            val maxArr = daily.optJSONArray("temperature_2m_max") ?: return null
            val minArr = daily.optJSONArray("temperature_2m_min") ?: return null
            if (maxArr.length() == 0 || minArr.length() == 0) return null
            if (maxArr.isNull(0) || minArr.isNull(0)) return null
            LastYearWeather(
                highC = maxArr.getDouble(0).roundToInt(),
                lowC = minArr.getDouble(0).roundToInt(),
                dateLabel = dateLabel
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse archive response", e)
            null
        }
    }
}
