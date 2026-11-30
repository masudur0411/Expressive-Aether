package io.github.nemynew.expressiveweather.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 環境省「そらまめくん」実測局メタデータ（実在・稼働確認済みの主要42局）。
 */
data class SoramameStation(
    val prefCode: String,
    val stationCode: String,
    val nameJa: String,
    val lat: Double,
    val lon: Double
)

/**
 * そらまめくん実測局の最新 US EPA NowCast 換算 AQI 観測値。
 */
data class SoramameObservation(
    val station: SoramameStation,
    val observedEpochSec: Long,
    val usAqi: Float
)

/**
 * 環境省「そらまめくん」公式 API から日本域の主要実測局データを取得し、
 * 60分キャッシュ＋同時接続数制限のもとで Barnes 残差データ同化を行うリポジトリ。
 */
object SoramameStationRepository {
    private const val TAG = "SoramameStationRepo"
    private const val CACHE_TTL_MS = 60 * 60 * 1000L // サーバー負荷配慮のため最低60分キャッシュ
    private const val MAX_PREFS_PER_VIEWPORT = 3
    private const val MAX_STATIONS_PER_PREF = 10
    private val concurrencyLimit = Semaphore(2)

    /**
     * ライブ API で PM2.5 / OX / NO2 / SO2 応答を実機確認済みの日本主要42測定局。
     */
    val VERIFIED_STATIONS: List<SoramameStation> = listOf(
        // 北海道 (01)
        SoramameStation("01", "01101010", "札幌市中央区", 43.062, 141.354),
        SoramameStation("01", "01204010", "旭川市", 43.771, 142.365),
        // 宮城 (04)
        SoramameStation("04", "04101010", "仙台市青葉区", 38.268, 140.869),
        // 埼玉 (11)
        SoramameStation("11", "11201030", "川越市", 35.925, 139.486),
        SoramameStation("11", "11202040", "熊谷市", 36.147, 139.389),
        SoramameStation("11", "11203040", "川口市", 35.808, 139.724),
        // 千葉 (12)
        SoramameStation("12", "12204040", "船橋市", 35.695, 139.983),
        SoramameStation("12", "12207010", "松戸市", 35.788, 139.903),
        SoramameStation("12", "12217020", "柏市", 35.868, 139.976),
        SoramameStation("12", "12219010", "市原市", 35.498, 140.116),
        // 東京 (13)
        SoramameStation("13", "13101010", "千代田区", 35.694, 139.754),
        SoramameStation("13", "13103010", "港区", 35.658, 139.751),
        SoramameStation("13", "13104010", "新宿区", 35.694, 139.703),
        SoramameStation("13", "13108010", "江東区", 35.673, 139.817),
        SoramameStation("13", "13111010", "大田区", 35.561, 139.716),
        SoramameStation("13", "13113010", "渋谷区", 35.664, 139.698),
        SoramameStation("13", "13120010", "練馬区", 35.736, 139.652),
        SoramameStation("13", "13123010", "江戸川区", 35.707, 139.868),
        SoramameStation("13", "13202010", "立川市", 35.714, 139.408),
        SoramameStation("13", "13209010", "町田市", 35.547, 139.447),
        // 神奈川 (14)
        SoramameStation("14", "14101010", "横浜市鶴見区", 35.508, 139.683),
        SoramameStation("14", "14104030", "横浜市中区", 35.444, 139.642),
        SoramameStation("14", "14131020", "川崎市川崎区", 35.531, 139.703),
        SoramameStation("14", "14201020", "横須賀市", 35.281, 139.672),
        SoramameStation("14", "14205010", "藤沢市", 35.339, 139.490),
        // 愛知 (23)
        SoramameStation("23", "23101010", "名古屋市千種区", 35.166, 136.963),
        SoramameStation("23", "23201030", "豊橋市", 34.769, 137.391),
        SoramameStation("23", "23211020", "豊田市", 35.083, 137.156),
        // 京都 (26)
        SoramameStation("26", "26104010", "京都市中京区", 35.011, 135.752),
        SoramameStation("26", "26109010", "京都市伏見区", 34.936, 135.761),
        // 大阪 (27)
        SoramameStation("27", "27203030", "豊中市", 34.781, 135.470),
        SoramameStation("27", "27205060", "吹田市", 34.761, 135.516),
        SoramameStation("27", "27227030", "東大阪市", 34.679, 135.601),
        // 兵庫 (28)
        SoramameStation("28", "28110010", "神戸市中央区", 34.690, 135.196),
        SoramameStation("28", "28202010", "尼崎市", 34.734, 135.406),
        SoramameStation("28", "28204010", "西宮市", 34.738, 135.342),
        // 岡山 (33)
        SoramameStation("33", "33202020", "倉敷市", 34.585, 133.772),
        // 広島 (34)
        SoramameStation("34", "34207020", "福山市", 34.486, 133.362),
        // 福岡 (40)
        SoramameStation("40", "40101010", "北九州市門司区", 33.941, 130.960),
        SoramameStation("40", "40132010", "福岡市博多区", 33.590, 130.420),
        SoramameStation("40", "40133020", "福岡市中央区", 33.590, 130.399),
        SoramameStation("40", "40203060", "久留米市", 33.319, 130.508)
    )

    private data class PrefCacheEntry(
        val fetchedAtMillis: Long,
        val observations: List<SoramameObservation>
    )

    private val cacheLock = Any()
    private val prefCache = HashMap<String, PrefCacheEntry>()

    fun isJapanViewport(viewport: WindFieldBounds): Boolean {
        return viewport.south <= 46.0 &&
            viewport.north >= 24.0 &&
            viewport.west <= 147.0 &&
            viewport.east >= 126.0
    }

    /**
     * ビューポート中心に近い最大 3 都道府県のそらまめくん実測観測値を取得（60分キャッシュ）。
     */
    suspend fun fetchObservationsForViewport(viewport: WindFieldBounds): List<SoramameObservation> = withContext(Dispatchers.IO) {
        if (!isJapanViewport(viewport)) return@withContext emptyList()

        val cLat = viewport.mercatorCenterLat
        val cLon = viewport.centerLon
        val pad = 1.5
        val inView = VERIFIED_STATIONS.filter { st ->
            st.lat in (viewport.south - pad)..(viewport.north + pad) &&
                st.lon in (viewport.west - pad)..(viewport.east + pad)
        }
        if (inView.isEmpty()) return@withContext emptyList()

        // 画面中心に最も近い都道府県を最大3県選出（帯域とサーバー負荷を厳格に抑制）
        val targetPrefs = inView
            .groupBy { it.prefCode }
            .entries
            .sortedBy { (_, list) ->
                list.minOf { st ->
                    val dLat = st.lat - cLat
                    val dLon = (st.lon - cLon) * cos(Math.toRadians(cLat))
                    dLat * dLat + dLon * dLon
                }
            }
            .take(MAX_PREFS_PER_VIEWPORT)

        coroutineScope {
            targetPrefs.map { (prefCode, stations) ->
                async {
                    fetchPrefectureObservations(prefCode, stations.take(MAX_STATIONS_PER_PREF))
                }
            }.awaitAll().flatten()
        }
    }

    private suspend fun fetchPrefectureObservations(
        prefCode: String,
        stations: List<SoramameStation>
    ): List<SoramameObservation> {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val cached = prefCache[prefCode]
            if (cached != null && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
                return cached.observations
            }
        }

        return concurrencyLimit.withPermit {
            // 二重取得防止のため再チェック
            synchronized(cacheLock) {
                val cached = prefCache[prefCode]
                if (cached != null && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
                    return@withPermit cached.observations
                }
            }

            try {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tokyo"))
                val ym = String.format(Locale.US, "%04d%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
                val codes = stations.joinToString(",") { it.stationCode }
                val urlStr = "https://soramame.env.go.jp/soramame/api/data_search" +
                    "?Start_YM=$ym&End_YM=$ym&TDFKN_CD=$prefCode&SKT_CD=$codes&REQUEST_DATA=PM2_5,OX,NO2,SO2"

                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 9_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "ExpressiveWeather-Android")
                }
                if (conn.responseCode !in 200..299) {
                    conn.disconnect()
                    return@withPermit emptyList()
                }
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                conn.disconnect()

                val stationMap = stations.associateBy { it.stationCode }
                val parsed = parseSoramameJson(body, stationMap)
                synchronized(cacheLock) {
                    prefCache[prefCode] = PrefCacheEntry(now, parsed)
                }
                parsed
            } catch (e: Exception) {
                Log.w(TAG, "fetchPrefectureObservations($prefCode) failed: ${e.message}")
                emptyList()
            }
        }
    }

    internal fun parseSoramameJson(
        body: String,
        stationMap: Map<String, SoramameStation>
    ): List<SoramameObservation> {
        val trimmed = body.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = JSONArray(trimmed)
        if (arr.length() == 0) return emptyList()

        data class RawRec(val epochSec: Long, val pm25: Float, val oxPpm: Float, val no2Ppm: Float, val so2Ppm: Float)

        val byStation = HashMap<String, ArrayList<RawRec>>()
        val jstParser = SimpleDateFormat("yyyy/MM/dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Tokyo")
        }

        // 配列末尾（最新時刻）から必要分のみ高速走査
        val startScan = (arr.length() - stationMap.size * 48).coerceAtLeast(0)
        for (i in startScan until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val code = obj.optString("SKT_CD", "")
            if (!stationMap.containsKey(code)) continue
            val dateStr = obj.optString("SKT_DATE", "")
            val hourInt = obj.optString("SKT_TIME", "").toIntOrNull() ?: continue
            val dayMs = try {
                jstParser.parse(dateStr)?.time ?: continue
            } catch (_: Exception) {
                continue
            }
            val epochSec = (dayMs / 1000L) + hourInt * 3600L
            val pm25 = obj.optString("PM2_5", "").toFloatOrNull() ?: Float.NaN
            val ox = obj.optString("OX", "").toFloatOrNull() ?: Float.NaN
            val no2 = obj.optString("NO2", "").toFloatOrNull() ?: Float.NaN
            val so2 = obj.optString("SO2", "").toFloatOrNull() ?: Float.NaN
            if (!pm25.isFinite() && !ox.isFinite() && !no2.isFinite() && !so2.isFinite()) continue
            byStation.getOrPut(code) { ArrayList() }.add(RawRec(epochSec, pm25, ox, no2, so2))
        }

        val results = ArrayList<SoramameObservation>(byStation.size)
        for ((code, recs) in byStation) {
            val station = stationMap[code] ?: continue
            recs.sortByDescending { it.epochSec }
            val latest = recs.firstOrNull() ?: continue
            val window12 = recs.take(12)
            val window8 = recs.take(8)

            // PM2.5 (µg/m³): US EPA 公式 NowCast 12時間加重平均
            val pm25Series = FloatArray(window12.size) { window12[it].pm25 }
            val pm25NowCast = AqiFieldRepository.computeNowCastConcentration(pm25Series)

            // OX (ppm -> µg/m³: ppm * 2000): 8時間移動平均
            val oxSeries = FloatArray(window8.size) {
                val v = window8[it].oxPpm
                if (v.isFinite() && v >= 0f) v * 2000f else Float.NaN
            }
            val ox8h = AqiFieldRepository.computeRollingMean(oxSeries, 8)

            // NO2 (ppm -> µg/m³: ppm * 1880), SO2 (ppm -> µg/m³: ppm * 2620)
            val no2Ug = if (latest.no2Ppm.isFinite() && latest.no2Ppm >= 0f) latest.no2Ppm * 1880f else Float.NaN
            val so2Ug = if (latest.so2Ppm.isFinite() && latest.so2Ppm >= 0f) latest.so2Ppm * 2620f else Float.NaN

            val aqi = AqiFieldRepository.computeUsAqi(
                pm25UgM3 = pm25NowCast,
                ozoneUgM3 = ox8h,
                no2UgM3 = no2Ug,
                so2UgM3 = so2Ug
            )
            if (aqi > 0f) {
                results.add(
                    SoramameObservation(
                        station = station,
                        observedEpochSec = latest.epochSec,
                        usAqi = aqi
                    )
                )
            }
        }
        return results
    }

    /**
     * Barnes 残差データ同化（背景 CAMS 場 ＋ 測定局での実測残差ガウス補正）。
     * - 測定局直上では実測 AQI に引き寄せ、海上・遠方では正則化項により自然に背景 CAMS 場へ回帰する。
     * - 観測からの経過時間・予報リードタイムに応じて補正強度を滑らかに減衰させる。
     */
    fun assimilateBarnesResidualGrid(
        backgroundGrid: AqiFieldGrid,
        targetHourIndex: Int,
        observations: List<SoramameObservation>,
        targetBounds: WindFieldBounds,
        outRows: Int = 96,
        outCols: Int = 96,
        radiusKm: Double = 22.0,
        regularization: Double = 0.22
    ): AqiFieldSlice? {
        if (observations.isEmpty() || outRows < 2 || outCols < 2) return null
        val targetEpochSec = backgroundGrid.timestampsEpochSec.getOrNull(targetHourIndex)
            ?: (System.currentTimeMillis() / 1000L)
        val leadHours = max(0.0, (targetEpochSec - (backgroundGrid.timestampsEpochSec.firstOrNull() ?: targetEpochSec)) / 3600.0)
        // +8時間以降の実測残差はほぼ消えるため計算省略
        if (leadHours > 8.0) return null
        val leadDecay = exp(-leadHours / 4.0)

        // 各測定局での残差 Δ_k = Observed - Background(same/nearest hour) を算出
        data class WeightedDelta(val lat: Double, val lon: Double, val cosLat: Double, val delta: Double, val weightMul: Double)

        val deltas = ArrayList<WeightedDelta>(observations.size)
        for (obs in observations) {
            val ageHours = kotlin.math.abs(targetEpochSec - obs.observedEpochSec) / 3600.0
            if (ageHours > 36.0) continue
            val recencyDecay = exp(-ageHours / 18.0)
            val bgAqi = backgroundGrid.sampleAqi(targetHourIndex, obs.station.lat, obs.station.lon).toDouble()
            val rawDelta = (obs.usAqi.toDouble() - bgAqi).coerceIn(-160.0, 160.0)
            deltas.add(
                WeightedDelta(
                    lat = obs.station.lat,
                    lon = obs.station.lon,
                    cosLat = cos(Math.toRadians(obs.station.lat)),
                    delta = rawDelta,
                    weightMul = recencyDecay * leadDecay
                )
            )
        }
        if (deltas.isEmpty()) return null

        val twoRSq = 2.0 * radiusKm * radiusKm
        val maxDistSq = (radiusKm * 3.5) * (radiusKm * 3.5)
        val out = ShortArray(outRows * outCols)
        val latStep = targetBounds.latSpan / (outRows - 1).toDouble()
        val lonStep = targetBounds.lonSpan / (outCols - 1).toDouble()

        var idx = 0
        for (r in 0 until outRows) {
            val lat = targetBounds.south + r * latStep
            for (c in 0 until outCols) {
                val lon = WindFieldBounds.normalizeLongitude(targetBounds.west + c * lonStep)
                val bg = backgroundGrid.sampleAqi(targetHourIndex, lat, lon).toDouble()
                var wSum = 0.0
                var wdSum = 0.0
                for (d in deltas) {
                    val dyKm = (lat - d.lat) * 111.132
                    val dxKm = (lon - d.lon) * 111.320 * d.cosLat
                    val distSq = dxKm * dxKm + dyKm * dyKm
                    if (distSq > maxDistSq) continue
                    val w = exp(-distSq / twoRSq) * d.weightMul
                    wSum += w
                    wdSum += w * d.delta
                }
                val assimilated = if (wSum > 1e-4) {
                    bg + (wdSum / (wSum + regularization))
                } else {
                    bg
                }
                out[idx++] = assimilated.roundToInt().coerceIn(0, 500).toShort()
            }
        }
        return AqiFieldSlice(out)
    }
}
