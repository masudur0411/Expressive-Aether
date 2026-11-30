package io.github.nemynew.expressiveweather.data

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import io.github.nemynew.expressiveweather.data.local.WeatherDatabase
import io.github.nemynew.expressiveweather.wearsync.WearConditionCode
import io.github.nemynew.expressiveweather.wearsync.WearDailyItem
import io.github.nemynew.expressiveweather.wearsync.WearHourlyItem
import io.github.nemynew.expressiveweather.wearsync.WearLocalization
import io.github.nemynew.expressiveweather.wearsync.WearPrecipBar
import io.github.nemynew.expressiveweather.wearsync.WearRainStatus
import io.github.nemynew.expressiveweather.wearsync.WearSyncPaths
import io.github.nemynew.expressiveweather.wearsync.WearWeatherSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * スマホ版 (:app) から Wear OS (:wear) へ最新天気・降水ナウキャスト・AQI・警報を送信するパブリッシャー。
 * Google Play Services がない端末でも安全にノーオペレーションへフォールバックする。
 */
object WearWeatherSyncPublisher {
    private const val TAG = "WearWeatherSyncPub"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun publishFromCacheAsync(context: Context) {
        val appCtx = context.applicationContext
        scope.launch {
            try {
                publishFromCache(appCtx)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "publishFromCacheAsync skipped: ${e.message}")
            }
        }
    }

    suspend fun publishFromCache(context: Context): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val db = try {
            WeatherDatabase.getInstance(appCtx)
        } catch (_: Exception) {
            null
        }
        val repo = WeatherRepository(
            weatherDao = db?.weatherDao(),
            savedCityDao = db?.savedCityDao(),
            context = appCtx
        )
        val city = repo.resolveFallbackCurrentCity()
        val data = repo.getCachedWeatherOrNull(city) ?: return@withContext false
        publish(appCtx, data, repo)
    }

    suspend fun publish(
        context: Context,
        weatherData: WeatherData,
        repo: WeatherRepository? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val effectiveRepo = repo ?: WeatherRepository(context = appCtx)
        val snapshot = buildSnapshot(
            weatherData = weatherData,
            language = effectiveRepo.getLanguage(),
            tempUnit = effectiveRepo.getTemperatureUnit(),
            windUnit = effectiveRepo.getWindSpeedUnit()
        )
        try {
            val req = PutDataMapRequest.create(WearSyncPaths.PATH_WEATHER_SNAPSHOT).apply {
                dataMap.putString(WearSyncPaths.KEY_PAYLOAD_JSON, snapshot.toJson())
                dataMap.putLong(WearSyncPaths.KEY_UPDATED_AT_MS, System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            Wearable.getDataClient(appCtx).putDataItem(req).await()
            Log.d(TAG, "Published Wear snapshot for ${snapshot.cityName} (${snapshot.precipBars.size} bars)")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Wear OS 未ペアリングや非 GMS 環境では静かにスキップ
            Log.d(TAG, "Wear DataClient unavailable or not paired: ${e.message}")
            false
        }
    }

    internal fun buildSnapshot(
        weatherData: WeatherData,
        language: AppLanguage,
        tempUnit: TemperatureUnit,
        windUnit: WindSpeedUnit
    ): WearWeatherSnapshot {
        val langCode = WearLocalization.normalizeLanguageCode(language.code)
        val nowcast = weatherData.precipitationNowcast
        val nowMs = System.currentTimeMillis()

        // 気象庁250mナウキャスト(5分刻み)または Open-Meteo(15分刻み)から直近60分の降水バーを構築
        val precipBars: List<WearPrecipBar>
        val intervalMinutes: Int
        val minutely = nowcast?.minutelyPoints.orEmpty()
        if (minutely.isNotEmpty()) {
            val futureOrNow = minutely.filter { it.timestampMillis >= nowMs - 5 * 60_000L }.take(12)
            val sourcePoints = if (futureOrNow.isNotEmpty()) futureOrNow else minutely.take(12)
            intervalMinutes = if (sourcePoints.size >= 2) {
                val deltaMin = ((sourcePoints[1].timestampMillis - sourcePoints[0].timestampMillis) / 60_000L).toInt()
                if (deltaMin in 1..30) deltaMin else 5
            } else {
                if (nowcast?.isJapan == true) 5 else 15
            }
            precipBars = sourcePoints.mapIndexed { idx, pt ->
                val minFromNow = ((pt.timestampMillis - nowMs) / 60_000L).toInt().coerceAtLeast(idx * intervalMinutes)
                WearPrecipBar(
                    timeLabel = pt.timeLabel,
                    minutesFromNow = minFromNow,
                    precipMmPerHour = pt.precipMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                    probability = pt.probability.coerceIn(0, 100)
                )
            }
        } else {
            // フォールバック：時間別予報から4本構成
            intervalMinutes = 15
            val curPrecip = weatherData.precipitationMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
            val nextHr = weatherData.hourlyForecast.firstOrNull()
            precipBars = listOf(0, 15, 30, 45).mapIndexed { i, minOff ->
                val mm = if (i < 2) curPrecip else (nextHr?.precipitationMm ?: curPrecip).coerceAtLeast(0.0)
                val prob = nextHr?.precipProb ?: weatherData.precipitationProbabilityMax
                WearPrecipBar(
                    timeLabel = if (minOff == 0) WearLocalization.nowLabel(langCode) else "+${minOff}m",
                    minutesFromNow = minOff,
                    precipMmPerHour = mm,
                    probability = prob.coerceIn(0, 100)
                )
            }
        }

        val alertInfo = weatherData.alertInfo
        val topGlobalAlert = weatherData.globalAlerts.firstOrNull()
        val alertHeadline: String? = when {
            alertInfo != null && alertInfo.activeWarnings.isNotEmpty() ->
                alertInfo.activeWarnings.first().name.ifBlank { alertInfo.headlineText }
            weatherData.jmaWarnings.isNotEmpty() -> weatherData.jmaWarnings.first()
            topGlobalAlert != null -> topGlobalAlert.eventName.ifBlank { topGlobalAlert.headline }
            else -> null
        }
        val alertLevel: Int = when {
            alertInfo != null && alertInfo.activeWarnings.isNotEmpty() -> alertInfo.alertLevel.level
            weatherData.jmaWarnings.isNotEmpty() -> 2
            topGlobalAlert != null -> 2
            else -> 0
        }

        val rainStatus = WearRainStatus.fromName(nowcast?.status?.name)
        val rainHeadline = nowcast?.localizedHeadline(language)?.takeIf { it.isNotBlank() }
            ?: if (weatherData.precipitationMm >= 0.1) {
                WearLocalization.conditionLabel(WearConditionCode.RAIN, langCode)
            } else {
                WearLocalization.noRainNextHour(langCode)
            }
        val rainSubText = nowcast?.localizedSubText(language).orEmpty()

        return WearWeatherSnapshot(
            cityName = weatherData.city.name,
            country = weatherData.city.country,
            latitude = weatherData.city.latitude,
            longitude = weatherData.city.longitude,
            languageCode = langCode,
            useFahrenheit = tempUnit == TemperatureUnit.FAHRENHEIT,
            windUnitId = windUnit.id,
            currentTempC = weatherData.currentTempC,
            feelsLikeC = weatherData.feelsLikeC,
            minTempC = weatherData.minTempC,
            maxTempC = weatherData.maxTempC,
            condition = WearConditionCode.fromName(weatherData.condition.name),
            conditionName = weatherData.conditionName,
            isDay = weatherData.isDay,
            humidity = weatherData.humidity.coerceIn(0, 100),
            uvIndex = weatherData.uvIndex.coerceAtLeast(0),
            windSpeedKmH = weatherData.windSpeedKmH.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
            windDirection = weatherData.windDirection,
            windDegree = weatherData.windDegree.takeIf { it.isFinite() } ?: 0f,
            pressureHpa = weatherData.pressureHpa,
            visibilityKm = weatherData.visibilityKm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 10.0,
            dewPointC = weatherData.dewPointC,
            sunrise = weatherData.sunSchedule.sunrise,
            sunset = weatherData.sunSchedule.sunset,
            dayProgress = weatherData.sunSchedule.dayProgress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.5f,
            precipitationSumMm = weatherData.precipitationSumMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
            usAqi = weatherData.airQuality.usAqi.coerceIn(0, 500),
            aqiAvailable = weatherData.airQuality.isAvailable,
            rainStatus = rainStatus,
            rainHeadline = rainHeadline,
            rainSubText = rainSubText,
            rainMinutesRemaining = nowcast?.minutesRemaining,
            currentPrecipMm = nowcast?.currentIntensityMm ?: weatherData.precipitationMm,
            peakPrecipMm = nowcast?.peakIntensityMm ?: (precipBars.maxOfOrNull { it.precipMmPerHour } ?: 0.0),
            maxPrecipProb = (nowcast?.maxProbability ?: weatherData.precipitationProbabilityMax).coerceIn(0, 100),
            precipBars = precipBars,
            precipIntervalMinutes = intervalMinutes,
            hourly = weatherData.hourlyForecast.take(12).map { h ->
                WearHourlyItem(
                    timeLabel = h.timeLabel,
                    hour = h.hour,
                    tempC = h.tempC,
                    condition = WearConditionCode.fromName(h.condition.name),
                    isDay = h.isDay,
                    precipProb = h.precipProb.coerceIn(0, 100),
                    precipMm = h.precipitationMm.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
                )
            },
            daily = weatherData.dailyForecast.take(5).map { d ->
                WearDailyItem(
                    dayLabel = d.dayLabel,
                    dateLabel = d.dateLabel,
                    condition = WearConditionCode.fromName(d.condition.name),
                    minTempC = d.minTempC,
                    maxTempC = d.maxTempC,
                    precipProb = d.precipProb.coerceIn(0, 100)
                )
            },
            alertHeadline = alertHeadline,
            alertLevel = alertLevel,
            sourceLabel = weatherData.dataSourceName.takeIf { it.isNotBlank() } ?: "Expressive Weather",
            isFromPhone = true,
            syncedAtMillis = System.currentTimeMillis()
        )
    }
}
