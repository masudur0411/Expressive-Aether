package io.github.nemynew.expressiveweather.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * 大気質マップの現在の空間・数値精度モード（下部タイムラインバッジ表示用）。
 */
enum class AqiPrecisionMode {
    CAMS_INSTANT,
    CAMS_NOWCAST,
    HRRR_SMOKE_3KM,
    SORAMAME_ASSIMILATED_5KM;

    fun localizedTag(model: AqiSpatialModel?, language: AppLanguage): String = when (this) {
        SORAMAME_ASSIMILATED_5KM -> when (language) {
            AppLanguage.JAPANESE -> "NowCast + そらまめ (5km)"
            AppLanguage.KOREAN -> "NowCast + 실측동화 (5km)"
            AppLanguage.SIMPLIFIED_CHINESE -> "NowCast + 实测同化 (5km)"
            AppLanguage.TRADITIONAL_CHINESE -> "NowCast + 實測同化 (5km)"
            else -> "NowCast + Stations (5km)"
        }
        HRRR_SMOKE_3KM -> "HRRR-Smoke (3km)"
        CAMS_NOWCAST -> when (model) {
            AqiSpatialModel.CAMS_EUROPE -> when (language) {
                AppLanguage.JAPANESE -> "CAMS 欧州 NowCast (11km)"
                AppLanguage.KOREAN -> "CAMS 유럽 NowCast (11km)"
                AppLanguage.SIMPLIFIED_CHINESE -> "CAMS 欧洲 NowCast (11km)"
                AppLanguage.TRADITIONAL_CHINESE -> "CAMS 歐洲 NowCast (11km)"
                else -> "CAMS EU NowCast (11km)"
            }
            else -> "CAMS NowCast (40km)"
        }
        CAMS_INSTANT -> model?.localizedLabel(language) ?: "CAMS / Open-Meteo"
    }
}

/**
 * Open-Meteo S3 空間バイナリ `.om` 対応の大気質（CAMS）モデル定義。
 * - 欧州域は高精細 11km (CAMS Europe: 0.1°、420×700)
 * - 日本・アジア・米国含む全世界は 40km (CAMS Global: 0.4°、451×900)
 */
enum class AqiSpatialModel(
    val id: String,
    val baseUrl: String,
    val bounds: WindFieldBounds,
    val fullRows: Int,
    val fullCols: Int,
    val isGlobal: Boolean,
    val northToSouth: Boolean,
    val tailFetchBytes: Int,
    val labelJa: String,
    val labelKo: String,
    val labelZhCn: String,
    val labelZhTw: String,
    val labelEn: String
) {
    CAMS_EUROPE(
        id = "cams_europe",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/cams_europe",
        bounds = WindFieldBounds(south = 30.05, north = 71.95, west = -24.95, east = 44.95),
        fullRows = 420,
        fullCols = 700,
        isGlobal = false,
        northToSouth = true,
        tailFetchBytes = 32_768,
        labelJa = "CAMS 欧州 (11km)",
        labelKo = "CAMS 유럽 (11km)",
        labelZhCn = "CAMS 欧洲 (11km)",
        labelZhTw = "CAMS 歐洲 (11km)",
        labelEn = "CAMS Europe (11km)"
    ),
    CAMS_GLOBAL(
        id = "cams_global",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/cams_global",
        bounds = WindFieldBounds(south = -90.0, north = 90.0, west = -180.0, east = 179.6),
        fullRows = 451,
        fullCols = 900,
        isGlobal = true,
        northToSouth = false,
        tailFetchBytes = 24_576,
        labelJa = "CAMS グローバル (40km)",
        labelKo = "CAMS 글로벌 (40km)",
        labelZhCn = "CAMS 全球 (40km)",
        labelZhTw = "CAMS 全球 (40km)",
        labelEn = "CAMS Global (40km)"
    );

    val latestUrl: String get() = "$baseUrl/latest.json"

    fun localizedLabel(language: AppLanguage): String = when (language) {
        AppLanguage.JAPANESE -> labelJa
        AppLanguage.KOREAN -> labelKo
        AppLanguage.SIMPLIFIED_CHINESE -> labelZhCn
        AppLanguage.TRADITIONAL_CHINESE -> labelZhTw
        else -> labelEn
    }
}

data class AqiSliceWindow(
    val model: AqiSpatialModel,
    val rowStart: Int,
    val rowEndExclusive: Int,
    val colStart: Int,
    val colEndExclusive: Int
) {
    val rows: Int get() = rowEndExclusive - rowStart
    val cols: Int get() = colEndExclusive - colStart

    fun cacheKey(url: String): String = "${model.id}:$url:$rowStart:$rowEndExclusive:$colStart:$colEndExclusive"

    fun toBounds(): WindFieldBounds {
        val mb = model.bounds
        val latStep = mb.latSpan / (model.fullRows - 1).coerceAtLeast(1)
        val lonStep = mb.lonSpan / (model.fullCols - 1).coerceAtLeast(1)
        val (south, north) = if (model.northToSouth) {
            val n = mb.north - rowStart * latStep
            val s = mb.north - (rowEndExclusive - 1) * latStep
            s to n
        } else {
            val s = mb.south + rowStart * latStep
            val n = mb.south + (rowEndExclusive - 1) * latStep
            s to n
        }
        val west = WindFieldBounds.normalizeLongitude(mb.west + colStart * lonStep)
        val east = if (colStart == 0 && colEndExclusive == model.fullCols) {
            mb.east
        } else {
            WindFieldBounds.normalizeLongitude(mb.west + (colEndExclusive - 1) * lonStep)
        }
        return WindFieldBounds(south = south, north = north, west = west, east = east)
    }
}

/**
 * 1 時間分の US AQI 総合値グリッド（0..500 を Short で省メモリ保持）。
 * 格納順は常に南→北（row 0 = south, row rows-1 = north）。
 */
class AqiFieldSlice(
    val aqiValues: ShortArray
)

/**
 * NowCast / 8時間移動平均算出用の生汚染物質スライス（南→北格納）。
 */
internal class RawPollutantSlice(
    val pm25: FloatArray?,
    val pm10: FloatArray?,
    val ozone: FloatArray?,
    val no2: FloatArray?,
    val so2: FloatArray?,
    val co: FloatArray?
)

/**
 * 局所高精細オーバーレイ（日本 5km そらまめ同化場 / 米国 3km HRRR-Smoke 融合場）。
 */
data class LocalRefinedAqiPatch(
    val bounds: WindFieldBounds,
    val rows: Int,
    val cols: Int,
    val hourIndex: Int,
    val slice: AqiFieldSlice,
    val mode: AqiPrecisionMode
) {
    fun sampleOrNull(lat: Double, lon: Double): Float? {
        if (rows < 2 || cols < 2) return null
        if (lat < bounds.south || lat > bounds.north) return null
        val lonOff = bounds.lonOffsetFromWest(lon)
        if (lonOff > bounds.lonSpan) return null
        val fy = (((lat - bounds.south) / bounds.latSpan).coerceIn(0.0, 1.0) * (rows - 1)).toFloat()
        val fx = ((lonOff / bounds.lonSpan).coerceIn(0.0, 1.0) * (cols - 1)).toFloat()
        return sampleMonotoneBicubicShort(slice.aqiValues, rows, cols, fx, fy).coerceIn(0f, 500f)
    }
}

/**
 * 格子状の時系列 US AQI 総合値場（0〜500、海上含む）。
 */
data class AqiFieldGrid(
    val bounds: WindFieldBounds,
    val rows: Int,
    val cols: Int,
    val timestampsEpochSec: List<Long>,
    val aqiPerHour: List<FloatArray> = emptyList(),
    val highResSlices: Map<Int, AqiFieldSlice>? = null,
    val spatialModel: AqiSpatialModel? = null,
    val spatialWindow: AqiSliceWindow? = null,
    val precisionMode: AqiPrecisionMode = AqiPrecisionMode.CAMS_INSTANT,
    val refinedPatch: LocalRefinedAqiPatch? = null,
    val fetchedAtMillis: Long = System.currentTimeMillis()
) {
    val frameCount: Int get() = timestampsEpochSec.size
    val isHighResSpatial: Boolean get() = highResSlices != null || spatialModel != null

    fun hasHourLoaded(hourIndex: Int): Boolean {
        if (highResSlices != null) return highResSlices.containsKey(hourIndex)
        return hourIndex in aqiPerHour.indices
    }

    /**
     * 指定時刻・指定座標の US AQI（0..500）を単調バイキュービック補間（リンギング防止）で取得する。
     * 局所高精細パッチ（そらまめ同化 5km / HRRR-Smoke 3km）が該当時刻・座標に存在する場合は優先融合する。
     */
    fun sampleAqi(hourIndex: Int, lat: Double, lon: Double): Float {
        val patch = refinedPatch
        if (patch != null && patch.hourIndex == hourIndex) {
            patch.sampleOrNull(lat, lon)?.let { return it }
        }
        return sampleBaseAqi(hourIndex, lat, lon)
    }

    fun sampleBaseAqi(hourIndex: Int, lat: Double, lon: Double): Float {
        if (rows < 2 || cols < 2) return 0f
        val fy = (((lat - bounds.south) / bounds.latSpan).coerceIn(0.0, 1.0) * (rows - 1)).toFloat()
        val lonOff = bounds.lonOffsetFromWest(lon)
        val clampedLonFrac = if (lonOff <= bounds.lonSpan) {
            lonOff / bounds.lonSpan
        } else {
            val distToWest = 360.0 - lonOff
            val distToEast = lonOff - bounds.lonSpan
            if (distToWest < distToEast) 0.0 else 1.0
        }
        val fx = (clampedLonFrac.coerceIn(0.0, 1.0) * (cols - 1)).toFloat()

        val slices = highResSlices
        if (slices != null) {
            val slice = slices[hourIndex] ?: slices.values.firstOrNull() ?: return 0f
            return sampleMonotoneBicubicShort(slice.aqiValues, rows, cols, fx, fy).coerceIn(0f, 500f)
        }

        if (aqiPerHour.isEmpty()) return 0f
        val idx = hourIndex.coerceIn(0, aqiPerHour.lastIndex)
        return sampleMonotoneBicubicFloat(aqiPerHour[idx], rows, cols, fx, fy).coerceIn(0f, 500f)
    }
}

/**
 * オーバーシュート（リンギング偽色）を防ぐ単調（クランプ付き）Catmull-Rom バイキュービック補間。
 */
internal fun sampleMonotoneBicubicShort(
    arr: ShortArray,
    rows: Int,
    cols: Int,
    fx: Float,
    fy: Float
): Float {
    val c1 = fx.toInt().coerceIn(0, cols - 2)
    val r1 = fy.toInt().coerceIn(0, rows - 2)
    val tx = (fx - c1).coerceIn(0f, 1f)
    val ty = (fy - r1).coerceIn(0f, 1f)

    val c0 = (c1 - 1).coerceAtLeast(0)
    val c2 = (c1 + 1).coerceAtMost(cols - 1)
    val c3 = (c1 + 2).coerceAtMost(cols - 1)
    val r0 = (r1 - 1).coerceAtLeast(0)
    val r2 = (r1 + 1).coerceAtMost(rows - 1)
    val r3 = (r1 + 2).coerceAtMost(rows - 1)

    val row0 = monotoneCatmullRom(arr[r0 * cols + c0].toFloat(), arr[r0 * cols + c1].toFloat(), arr[r0 * cols + c2].toFloat(), arr[r0 * cols + c3].toFloat(), tx)
    val row1 = monotoneCatmullRom(arr[r1 * cols + c0].toFloat(), arr[r1 * cols + c1].toFloat(), arr[r1 * cols + c2].toFloat(), arr[r1 * cols + c3].toFloat(), tx)
    val row2 = monotoneCatmullRom(arr[r2 * cols + c0].toFloat(), arr[r2 * cols + c1].toFloat(), arr[r2 * cols + c2].toFloat(), arr[r2 * cols + c3].toFloat(), tx)
    val row3 = monotoneCatmullRom(arr[r3 * cols + c0].toFloat(), arr[r3 * cols + c1].toFloat(), arr[r3 * cols + c2].toFloat(), arr[r3 * cols + c3].toFloat(), tx)
    return monotoneCatmullRom(row0, row1, row2, row3, ty)
}

internal fun sampleMonotoneBicubicFloat(
    arr: FloatArray,
    rows: Int,
    cols: Int,
    fx: Float,
    fy: Float
): Float {
    val c1 = fx.toInt().coerceIn(0, cols - 2)
    val r1 = fy.toInt().coerceIn(0, rows - 2)
    val tx = (fx - c1).coerceIn(0f, 1f)
    val ty = (fy - r1).coerceIn(0f, 1f)

    val c0 = (c1 - 1).coerceAtLeast(0)
    val c2 = (c1 + 1).coerceAtMost(cols - 1)
    val c3 = (c1 + 2).coerceAtMost(cols - 1)
    val r0 = (r1 - 1).coerceAtLeast(0)
    val r2 = (r1 + 1).coerceAtMost(rows - 1)
    val r3 = (r1 + 2).coerceAtMost(rows - 1)

    val row0 = monotoneCatmullRom(arr[r0 * cols + c0], arr[r0 * cols + c1], arr[r0 * cols + c2], arr[r0 * cols + c3], tx)
    val row1 = monotoneCatmullRom(arr[r1 * cols + c0], arr[r1 * cols + c1], arr[r1 * cols + c2], arr[r1 * cols + c3], tx)
    val row2 = monotoneCatmullRom(arr[r2 * cols + c0], arr[r2 * cols + c1], arr[r2 * cols + c2], arr[r2 * cols + c3], tx)
    val row3 = monotoneCatmullRom(arr[r3 * cols + c0], arr[r3 * cols + c1], arr[r3 * cols + c2], arr[r3 * cols + c3], tx)
    return monotoneCatmullRom(row0, row1, row2, row3, ty)
}

private fun monotoneCatmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
    val t2 = t * t
    val t3 = t2 * t
    val raw = 0.5f * (
        (2f * p1) +
            (-p0 + p2) * t +
            (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
            (-p0 + 3f * p1 - 3f * p2 + p3) * t3
        )
    val lo = min(p1, p2)
    val hi = max(p1, p2)
    return raw.coerceIn(lo, hi)
}

/**
 * NOAA HRRR CONUS 3km (Spherical Lambert Conic Conformal, 1059×1799, dx=dy=3000m) 座標変換ヘルパー。
 */
internal object HrrrConusProjection {
    private const val R_METERS = 6371229.0
    private const val LAT_STD_RAD = 38.5 * PI / 180.0
    private const val LON0_RAD = -97.5 * PI / 180.0
    private const val DX_METERS = 3000.0
    const val FULL_ROWS = 1059
    const val FULL_COLS = 1799

    // NOAA HRRR CONUS 公式 SW コーナー (21.138123°N, -122.719528°E)
    private const val SW_LAT_RAD = 21.138123 * PI / 180.0
    private const val SW_LON_RAD = -122.719528 * PI / 180.0

    private val n = sin(LAT_STD_RAD)
    private val f = (cos(LAT_STD_RAD) * tan(PI * 0.25 + LAT_STD_RAD * 0.5).pow(n)) / n
    private val rhoSw = R_METERS * f / tan(PI * 0.25 + SW_LAT_RAD * 0.5).pow(n)
    private val thetaSw = n * (SW_LON_RAD - LON0_RAD)
    private val xSw = rhoSw * sin(thetaSw)
    private val ySw = -rhoSw * cos(thetaSw)

    /**
     * (latDeg, lonDeg) を HRRR 3km 格子の (row, col) へ変換（範囲外なら null）。
     */
    fun latLonToRowCol(latDeg: Double, lonDeg: Double): Pair<Double, Double>? {
        if (latDeg < 20.5 || latDeg > 53.0 || lonDeg < -135.0 || lonDeg > -58.0) return null
        val latRad = Math.toRadians(latDeg)
        val lonRad = Math.toRadians(lonDeg)
        val rho = R_METERS * f / tan(PI * 0.25 + latRad * 0.5).pow(n)
        val theta = n * (lonRad - LON0_RAD)
        val x = rho * sin(theta)
        val y = -rho * cos(theta)
        val col = (x - xSw) / DX_METERS
        val row = (y - ySw) / DX_METERS
        if (row < 0.0 || row > (FULL_ROWS - 1).toDouble() || col < 0.0 || col > (FULL_COLS - 1).toDouble()) {
            return null
        }
        return row to col
    }
}

/**
 * 高精度 US AQI 空間場リポジトリ：
 * - Phase 1: Open-Meteo S3 CAMS (Global 40km / Europe 11km) ＋ US EPA 公式 NowCast 12h加重平均・8h O₃/CO平均
 * - Phase 2: 米国 CONUS 3km NOAA HRRR-Smoke (`mass_density_8m`) 融合
 * - Phase 3: 日本域 環境省そらまめくん実測局データ同化（Barnes 残差客観解析 5km）
 * - フォールバック: Open-Meteo Air Quality 複数座標バッチ API
 */
object AqiFieldRepository {
    private const val TAG = "AqiFieldRepository"
    private const val FALLBACK_ROWS = 10
    private const val FALLBACK_COLS = 10
    private const val MAX_HOURS = 25
    private const val CACHE_TTL_MS = 20 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 8
    private const val MAX_SLICE_CACHE_ENTRIES = 48
    private const val MAX_COMBINED_GAP_BYTES = 256 * 1024L
    private const val HRRR_BASE_URL = "https://openmeteo.s3.amazonaws.com/data_spatial/ncep_hrrr_conus"

    // 過去12時間 NowCast 算出時のオフセット（通信量を最小化しつつ全12時間窓を代表サンプリング）
    private val NOWCAST_PAST_OFFSETS = intArrayOf(1, 2, 4, 7, 11)

    private val CAMS_VARIABLES = setOf(
        "pm2_5",
        "pm10",
        "ozone",
        "nitrogen_dioxide",
        "sulphur_dioxide",
        "carbon_monoxide"
    )

    private data class SpatialManifest(
        val model: AqiSpatialModel,
        val fetchedAtMillis: Long,
        val allTimestampsEpochSec: List<Long>,
        val allOmUrls: List<String>,
        val startIndex: Int,
        val timestampsEpochSec: List<Long>,
        val omUrls: List<String>
    )

    private data class HrrrManifest(
        val fetchedAtMillis: Long,
        val timestampsEpochSec: List<Long>,
        val omUrls: List<String>
    )

    private val cacheLock = Any()
    private val gridCache = ArrayDeque<AqiFieldGrid>()
    private val manifestCache = HashMap<AqiSpatialModel, SpatialManifest>()
    private var hrrrManifestCache: HrrrManifest? = null
    private val spatialSliceCache = object : LinkedHashMap<String, AqiFieldSlice>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AqiFieldSlice>?): Boolean {
            return size > MAX_SLICE_CACHE_ENTRIES
        }
    }
    private val nowcastSliceCache = object : LinkedHashMap<String, AqiFieldSlice>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AqiFieldSlice>?): Boolean {
            return size > 24
        }
    }
    private val rawSliceCache = object : LinkedHashMap<String, RawPollutantSlice>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RawPollutantSlice>?): Boolean {
            return size > 32
        }
    }

    internal fun resolveSpatialWindow(viewport: WindFieldBounds): AqiSliceWindow {
        val eu = AqiSpatialModel.CAMS_EUROPE
        if (viewport.south >= eu.bounds.south &&
            viewport.north <= eu.bounds.north &&
            viewport.west >= eu.bounds.west &&
            viewport.east <= eu.bounds.east &&
            viewport.lonSpan <= 50.0
        ) {
            return buildSubWindow(eu, viewport, padDeg = 3.0)
        }
        val gl = AqiSpatialModel.CAMS_GLOBAL
        if (viewport.lonSpan >= 140.0 || viewport.east < viewport.west) {
            return AqiSliceWindow(gl, 0, gl.fullRows, 0, gl.fullCols)
        }
        return buildSubWindow(gl, viewport, padDeg = 12.0)
    }

    private fun buildSubWindow(
        model: AqiSpatialModel,
        viewport: WindFieldBounds,
        padDeg: Double
    ): AqiSliceWindow {
        val mb = model.bounds
        val latStep = mb.latSpan / (model.fullRows - 1).coerceAtLeast(1)
        val lonStep = mb.lonSpan / (model.fullCols - 1).coerceAtLeast(1)
        val s = (viewport.south - padDeg).coerceIn(mb.south, mb.north)
        val n = (viewport.north + padDeg).coerceIn(mb.south, mb.north)

        val (r0, r1) = if (model.northToSouth) {
            val top = ((mb.north - n) / latStep).toInt().coerceIn(0, model.fullRows - 2)
            val bottom = (((mb.north - s) / latStep).toInt() + 2).coerceIn(top + 2, model.fullRows)
            top to bottom
        } else {
            val bottom = ((s - mb.south) / latStep).toInt().coerceIn(0, model.fullRows - 2)
            val top = (((n - mb.south) / latStep).toInt() + 2).coerceIn(bottom + 2, model.fullRows)
            bottom to top
        }

        val wOff = (mb.lonOffsetFromWest(viewport.west) - padDeg).coerceIn(0.0, mb.lonSpan)
        val eOff = (mb.lonOffsetFromWest(viewport.east) + padDeg).coerceIn(wOff + lonStep, mb.lonSpan)
        val c0 = (wOff / lonStep).toInt().coerceIn(0, model.fullCols - 2)
        val c1 = ((eOff / lonStep).toInt() + 2).coerceIn(c0 + 2, model.fullCols)

        return AqiSliceWindow(
            model = model,
            rowStart = r0,
            rowEndExclusive = r1,
            colStart = c0,
            colEndExclusive = c1
        )
    }

    fun getCachedGridFor(viewport: WindFieldBounds, preferredHourIndex: Int = 0): AqiFieldGrid? {
        val now = System.currentTimeMillis()
        val targetWindow = resolveSpatialWindow(viewport)
        synchronized(cacheLock) {
            val freshSpatial = gridCache.firstOrNull { grid ->
                grid.isHighResSpatial &&
                    grid.spatialWindow == targetWindow &&
                    (now - grid.fetchedAtMillis) < CACHE_TTL_MS &&
                    grid.hasHourLoaded(preferredHourIndex)
            }
            if (freshSpatial != null) return freshSpatial

            val manifest = manifestCache[targetWindow.model]
            if (manifest != null && (now - manifest.fetchedAtMillis) < CACHE_TTL_MS && manifest.omUrls.isNotEmpty()) {
                val idx = preferredHourIndex.coerceIn(0, manifest.omUrls.lastIndex)
                val url = manifest.omUrls[idx]
                val key = targetWindow.cacheKey(url)
                if (nowcastSliceCache.containsKey(key) || spatialSliceCache.containsKey(key)) {
                    val (loaded, hasNowcast) = buildLoadedSlicesMapLocked(manifest, targetWindow)
                    return buildSpatialGrid(
                        manifest,
                        targetWindow,
                        loaded,
                        if (hasNowcast) AqiPrecisionMode.CAMS_NOWCAST else AqiPrecisionMode.CAMS_INSTANT
                    )
                }
            }

            return gridCache.firstOrNull { grid ->
                !grid.isHighResSpatial &&
                    (now - grid.fetchedAtMillis) < CACHE_TTL_MS &&
                    grid.bounds.contains(viewport) &&
                    grid.bounds.latSpan <= viewport.latSpan * 3.0 &&
                    grid.bounds.lonSpan <= viewport.lonSpan * 3.0
            }
        }
    }

    private fun buildLoadedSlicesMapLocked(
        manifest: SpatialManifest,
        window: AqiSliceWindow
    ): Pair<Map<Int, AqiFieldSlice>, Boolean> {
        val map = HashMap<Int, AqiFieldSlice>()
        var anyNowcast = false
        for (i in manifest.omUrls.indices) {
            val key = window.cacheKey(manifest.omUrls[i])
            val nc = nowcastSliceCache[key]
            if (nc != null) {
                map[i] = nc
                anyNowcast = true
            } else {
                spatialSliceCache[key]?.let { map[i] = it }
            }
        }
        return map to anyNowcast
    }

    private fun buildSpatialGrid(
        manifest: SpatialManifest,
        window: AqiSliceWindow,
        loadedSlices: Map<Int, AqiFieldSlice>,
        precisionMode: AqiPrecisionMode,
        refinedPatch: LocalRefinedAqiPatch? = null
    ): AqiFieldGrid {
        return AqiFieldGrid(
            bounds = window.toBounds(),
            rows = window.rows,
            cols = window.cols,
            timestampsEpochSec = manifest.timestampsEpochSec,
            highResSlices = loadedSlices,
            spatialModel = window.model,
            spatialWindow = window,
            precisionMode = refinedPatch?.mode ?: precisionMode,
            refinedPatch = refinedPatch,
            fetchedAtMillis = manifest.fetchedAtMillis
        )
    }

    /**
     * Stage 1（高速即時表示）: まず対象時刻の CAMS 空間スライスを最速取得して返す。
     */
    suspend fun fetchAqiField(
        viewport: WindFieldBounds,
        preferredHourIndex: Int = 0
    ): AqiFieldGrid? = withContext(Dispatchers.IO) {
        getCachedGridFor(viewport, preferredHourIndex)?.let { return@withContext it }

        val targetWindow = resolveSpatialWindow(viewport)
        fetchSpatialGrid(targetWindow, preferredHourIndex)?.let { return@withContext it }

        if (targetWindow.model == AqiSpatialModel.CAMS_EUROPE) {
            val globalWindow = buildSubWindow(AqiSpatialModel.CAMS_GLOBAL, viewport, padDeg = 12.0)
            fetchSpatialGrid(globalWindow, preferredHourIndex)?.let { return@withContext it }
        }

        fetchOpenMeteoFallbackGrid(viewport)
    }

    /**
     * Stage 2（バックグラウンド高精度化）:
     * 1. US EPA 公式 NowCast（過去12h加重平均PM + 8h移動平均O₃/CO）へ昇格
     * 2. 日本域では環境省「そらまめくん」実測局データ同化（Barnes 残差補正 5km パッチ）を重畳
     * 3. 米国 CONUS 域では NOAA HRRR-Smoke 3km (`mass_density_8m`) パッチを融合
     */
    suspend fun refineAqiField(
        grid: AqiFieldGrid,
        viewport: WindFieldBounds,
        hourIndex: Int
    ): AqiFieldGrid = withContext(Dispatchers.IO) {
        val window = grid.spatialWindow ?: return@withContext grid
        val manifest = fetchSpatialManifest(window.model) ?: return@withContext grid
        if (manifest.omUrls.isEmpty()) return@withContext grid
        val idx = hourIndex.coerceIn(0, manifest.omUrls.lastIndex)

        // 1. US EPA NowCast 昇格（過去12時間スライスを並列取得して統合）
        var refinedGrid = grid
        val nowcastSlice = computeOrGetNowCastSlice(manifest, window, idx)
        if (nowcastSlice != null) {
            refinedGrid = synchronized(cacheLock) {
                val (loaded, _) = buildLoadedSlicesMapLocked(manifest, window)
                val updated = buildSpatialGrid(
                    manifest = manifest,
                    window = window,
                    loadedSlices = loaded,
                    precisionMode = AqiPrecisionMode.CAMS_NOWCAST,
                    refinedPatch = grid.refinedPatch?.takeIf { it.hourIndex == idx }
                )
                gridCache.removeAll { it.spatialWindow == window }
                gridCache.addFirst(updated)
                updated
            }
        }

        // 2. 米国 CONUS 3km NOAA HRRR-Smoke 融合
        if (isUsConusViewport(viewport) && viewport.lonSpan <= 36.0) {
            val hrrrPatch = fetchHrrrSmokePatch(refinedGrid, viewport, idx)
            if (hrrrPatch != null) {
                return@withContext refinedGrid.copy(
                    precisionMode = AqiPrecisionMode.HRRR_SMOKE_3KM,
                    refinedPatch = hrrrPatch
                )
            }
        }

        // 3. 日本域 環境省そらまめくん実測データ同化（Barnes 残差補正 5km 相当）
        if (SoramameStationRepository.isJapanViewport(viewport) && viewport.lonSpan <= 45.0 && idx <= 8) {
            val observations = SoramameStationRepository.fetchObservationsForViewport(viewport)
            if (observations.isNotEmpty()) {
                // 観測局群の周辺 ±1.2°/±1.4° にフォーカスすることで、広域タブレット表示でも 4〜5km 格子を維持
                // （境界では Barnes ガウス重みが exp(-36) ≈ 0 のため背景場と完全に連続）
                val obsMinLat = observations.minOf { it.station.lat }
                val obsMaxLat = observations.maxOf { it.station.lat }
                val obsMinLon = observations.minOf { it.station.lon }
                val obsMaxLon = observations.maxOf { it.station.lon }
                val patchBounds = WindFieldBounds(
                    south = (obsMinLat - 1.2).coerceIn(refinedGrid.bounds.south, refinedGrid.bounds.north),
                    north = (obsMaxLat + 1.2).coerceIn(refinedGrid.bounds.south, refinedGrid.bounds.north),
                    west = (obsMinLon - 1.4).coerceIn(refinedGrid.bounds.west, refinedGrid.bounds.east),
                    east = (obsMaxLon + 1.4).coerceIn(refinedGrid.bounds.west, refinedGrid.bounds.east)
                )
                if (patchBounds.north > patchBounds.south + 0.1 && patchBounds.east > patchBounds.west + 0.1) {
                    val assimilated = SoramameStationRepository.assimilateBarnesResidualGrid(
                        backgroundGrid = refinedGrid,
                        targetHourIndex = idx,
                        observations = observations,
                        targetBounds = patchBounds,
                        outRows = 96,
                        outCols = 96
                    )
                    if (assimilated != null) {
                        val patch = LocalRefinedAqiPatch(
                            bounds = patchBounds,
                            rows = 96,
                            cols = 96,
                            hourIndex = idx,
                            slice = assimilated,
                            mode = AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM
                        )
                        return@withContext refinedGrid.copy(
                            precisionMode = AqiPrecisionMode.SORAMAME_ASSIMILATED_5KM,
                            refinedPatch = patch
                        )
                    }
                }
            }
        }

        refinedGrid
    }

    private fun expandPatchBounds(vp: WindFieldBounds, padFrac: Double): WindFieldBounds {
        val dLat = vp.latSpan * padFrac
        val dLon = vp.lonSpan * padFrac
        return WindFieldBounds(
            south = (vp.south - dLat).coerceIn(-85.0, 85.0),
            north = (vp.north + dLat).coerceIn(-85.0, 85.0),
            west = WindFieldBounds.normalizeLongitude(vp.west - dLon),
            east = WindFieldBounds.normalizeLongitude(vp.east + dLon)
        )
    }

    private fun isUsConusViewport(vp: WindFieldBounds): Boolean {
        return vp.south >= 20.5 && vp.north <= 51.0 && vp.west >= -128.0 && vp.east <= -60.0
    }

    private suspend fun computeOrGetNowCastSlice(
        manifest: SpatialManifest,
        window: AqiSliceWindow,
        hourIndex: Int
    ): AqiFieldSlice? {
        val targetUrl = manifest.omUrls.getOrNull(hourIndex) ?: return null
        val targetKey = window.cacheKey(targetUrl)
        synchronized(cacheLock) {
            nowcastSliceCache[targetKey]?.let { return it }
        }

        val absIdx = manifest.startIndex + hourIndex
        if (absIdx !in manifest.allOmUrls.indices) return null

        val urlsNewestFirst = ArrayList<String>(6)
        urlsNewestFirst.add(manifest.allOmUrls[absIdx])
        for (off in NOWCAST_PAST_OFFSETS) {
            val pastIdx = absIdx - off
            if (pastIdx >= 0) {
                urlsNewestFirst.add(manifest.allOmUrls[pastIdx])
            }
        }
        if (urlsNewestFirst.size < 2) return null

        val rawSlices = coroutineScope {
            urlsNewestFirst.map { u ->
                async { fetchRawPollutantSlice(window, u) }
            }.awaitAll().filterNotNull()
        }
        if (rawSlices.size < 2) return null

        val totalPoints = window.rows * window.cols
        val out = ShortArray(totalPoints)
        val n = rawSlices.size
        val pm25Buf = FloatArray(n)
        val pm10Buf = FloatArray(n)
        val o3Buf = FloatArray(n)
        val coBuf = FloatArray(n)
        val cur = rawSlices[0]
        // O3 / CO は直近 8 時間（オフセット 0, 1, 2, 4, 7 => 最大 5 サンプル）
        val n8h = min(n, 5)

        for (p in 0 until totalPoints) {
            for (k in 0 until n) {
                val sl = rawSlices[k]
                pm25Buf[k] = sl.pm25?.get(p) ?: Float.NaN
                pm10Buf[k] = sl.pm10?.get(p) ?: Float.NaN
                o3Buf[k] = sl.ozone?.get(p) ?: Float.NaN
                coBuf[k] = sl.co?.get(p) ?: Float.NaN
            }
            val pm25Nc = computeNowCastConcentration(pm25Buf)
            val pm10Nc = computeNowCastConcentration(pm10Buf)
            val o3Mean = computeRollingMean(o3Buf, n8h)
            val coMean = computeRollingMean(coBuf, n8h)
            val no2Cur = cur.no2?.get(p) ?: Float.NaN
            val so2Cur = cur.so2?.get(p) ?: Float.NaN
            val aqi = computeUsAqi(
                pm25UgM3 = pm25Nc,
                pm10UgM3 = pm10Nc,
                ozoneUgM3 = o3Mean,
                no2UgM3 = no2Cur,
                so2UgM3 = so2Cur,
                coUgM3 = coMean
            )
            out[p] = aqi.roundToInt().coerceIn(0, 500).toShort()
        }

        val slice = AqiFieldSlice(out)
        synchronized(cacheLock) {
            nowcastSliceCache[targetKey] = slice
        }
        return slice
    }

    private fun fetchHrrrManifest(): HrrrManifest? {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val cached = hrrrManifestCache
            if (cached != null && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) return cached
        }
        return try {
            val conn = (URL("$HRRR_BASE_URL/latest.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ExpressiveWeather-Android")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val refTime = json.optString("reference_time", "")
            if (refTime.length < 16) return null
            val refPath = "${refTime.substring(0, 4)}/${refTime.substring(5, 7)}/${refTime.substring(8, 10)}/${refTime.substring(11, 13)}${refTime.substring(14, 16)}Z"
            val validArr = json.optJSONArray("valid_times") ?: return null
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val tsList = ArrayList<Long>(validArr.length())
            val urls = ArrayList<String>(validArr.length())
            for (i in 0 until validArr.length()) {
                val vt = validArr.optString(i, "")
                if (vt.length < 16) continue
                val ep = try {
                    (parser.parse(vt)?.time ?: 0L) / 1000L
                } catch (_: Exception) {
                    0L
                }
                if (ep <= 0L) continue
                tsList.add(ep)
                urls.add("$HRRR_BASE_URL/$refPath/${vt.substring(0, 13)}${vt.substring(14, 16)}.om")
            }
            if (tsList.isEmpty()) return null
            val m = HrrrManifest(now, tsList, urls)
            synchronized(cacheLock) { hrrrManifestCache = m }
            m
        } catch (e: Exception) {
            Log.w(TAG, "fetchHrrrManifest failed: ${e.message}")
            null
        }
    }

    private fun fetchHrrrSmokePatch(
        baseGrid: AqiFieldGrid,
        viewport: WindFieldBounds,
        hourIndex: Int
    ): LocalRefinedAqiPatch? {
        val manifest = fetchHrrrManifest() ?: return null
        val targetTs = baseGrid.timestampsEpochSec.getOrNull(hourIndex) ?: return null
        var bestIdx = -1
        var bestDiff = Long.MAX_VALUE
        for (i in manifest.timestampsEpochSec.indices) {
            val diff = kotlin.math.abs(manifest.timestampsEpochSec[i] - targetTs)
            if (diff < bestDiff) {
                bestDiff = diff
                bestIdx = i
            }
        }
        if (bestIdx < 0 || bestDiff > 7200L) return null

        val patchBounds = expandPatchBounds(viewport, padFrac = 0.18)
        val corners = listOf(
            HrrrConusProjection.latLonToRowCol(patchBounds.south, patchBounds.west),
            HrrrConusProjection.latLonToRowCol(patchBounds.south, patchBounds.east),
            HrrrConusProjection.latLonToRowCol(patchBounds.north, patchBounds.west),
            HrrrConusProjection.latLonToRowCol(patchBounds.north, patchBounds.east),
            HrrrConusProjection.latLonToRowCol(patchBounds.mercatorCenterLat, patchBounds.centerLon)
        ).filterNotNull()
        if (corners.isEmpty()) return null

        val rMin = (corners.minOf { it.first }.toInt() - 4).coerceIn(0, HrrrConusProjection.FULL_ROWS - 2)
        val rMax = (corners.maxOf { it.first }.toInt() + 5).coerceIn(rMin + 2, HrrrConusProjection.FULL_ROWS)
        val cMin = (corners.minOf { it.second }.toInt() - 4).coerceIn(0, HrrrConusProjection.FULL_COLS - 2)
        val cMax = (corners.maxOf { it.second }.toInt() + 5).coerceIn(cMin + 2, HrrrConusProjection.FULL_COLS)

        val url = manifest.omUrls[bestIdx]
        return try {
            val (parsedTotal, tailBytes) = fetchRangeBytes(url, "bytes=-65536", 10_000) ?: return null
            val totalLength = parsedTotal ?: tailBytes.size.toLong()
            val tailBase = totalLength - tailBytes.size
            val meta = OmSpatialFileDecoder.parseTailMetaForVariables(
                tailBytes = tailBytes,
                fileTotalLength = totalLength,
                variableNames = setOf("mass_density_8m")
            ) ?: return null

            val (lutBytes, lutBase) = if (meta.lutRangeStart >= tailBase && meta.lutRangeEndExclusive <= totalLength) {
                tailBytes to tailBase
            } else {
                val (_, fetchedLut) = fetchRangeBytes(
                    url,
                    "bytes=${meta.lutRangeStart}-${meta.lutRangeEndExclusive - 1}",
                    10_000
                ) ?: return null
                fetchedLut to meta.lutRangeStart
            }

            val plan = OmSpatialFileDecoder.buildMultiVarSubGridPlan(
                meta = meta,
                lutBytes = lutBytes,
                lutBytesBaseOffset = lutBase,
                rowStart = rMin,
                rowEndExclusive = rMax,
                colStart = cMin,
                colEndExclusive = cMax
            ) ?: return null

            val range = plan.ranges["mass_density_8m"] ?: return null
            val layout = plan.layouts["mass_density_8m"] ?: return null
            if (range.second - range.first > 3 * 1024 * 1024L) return null

            val (_, dataBytes) = fetchRangeBytes(url, "bytes=${range.first}-${range.second - 1}", 14_000) ?: return null
            val smokeArr = OmSpatialFileDecoder.decodeVariableSubGridFloats(
                layout = layout,
                rangeBytes = dataBytes,
                rangeStart = range.first,
                rowStart = plan.rowStart,
                rowEndExclusive = plan.rowEndExclusive,
                colStart = plan.colStart,
                colEndExclusive = plan.colEndExclusive
            ) ?: return null

            val outRows = 128
            val outCols = 128
            val out = ShortArray(outRows * outCols)
            val latStep = patchBounds.latSpan / (outRows - 1).toDouble()
            val lonStep = patchBounds.lonSpan / (outCols - 1).toDouble()
            val subCols = plan.outCols
            val subRows = plan.outRows

            var p = 0
            for (r in 0 until outRows) {
                val lat = patchBounds.south + r * latStep
                for (c in 0 until outCols) {
                    val lon = WindFieldBounds.normalizeLongitude(patchBounds.west + c * lonStep)
                    val bgAqi = baseGrid.sampleBaseAqi(hourIndex, lat, lon)
                    val rc = HrrrConusProjection.latLonToRowCol(lat, lon)
                    var fused = bgAqi
                    if (rc != null) {
                        val localR = (rc.first - plan.rowStart).toInt()
                        val localC = (rc.second - plan.colStart).toInt()
                        if (localR in 0 until subRows && localC in 0 until subCols) {
                            val smokeUgM3 = smokeArr[localR * subCols + localC]
                            if (smokeUgM3.isFinite() && smokeUgM3 > 0f) {
                                val smokeAqi = computeUsAqi(pm25UgM3 = smokeUgM3)
                                fused = max(bgAqi, smokeAqi)
                            }
                        }
                    }
                    out[p++] = fused.roundToInt().coerceIn(0, 500).toShort()
                }
            }
            LocalRefinedAqiPatch(
                bounds = patchBounds,
                rows = outRows,
                cols = outCols,
                hourIndex = hourIndex,
                slice = AqiFieldSlice(out),
                mode = AqiPrecisionMode.HRRR_SMOKE_3KM
            )
        } catch (e: Exception) {
            Log.w(TAG, "fetchHrrrSmokePatch failed: ${e.message}")
            null
        }
    }

    suspend fun ensureHourLoaded(grid: AqiFieldGrid, hourIndex: Int): AqiFieldGrid = withContext(Dispatchers.IO) {
        if (!grid.isHighResSpatial || grid.hasHourLoaded(hourIndex)) return@withContext grid
        val window = grid.spatialWindow ?: return@withContext grid
        fetchSpatialGrid(window, hourIndex) ?: grid
    }

    suspend fun prefetchSpatialHour(grid: AqiFieldGrid, hourIndex: Int) = withContext(Dispatchers.IO) {
        val window = grid.spatialWindow ?: return@withContext
        val manifest = fetchSpatialManifest(window.model) ?: return@withContext
        if (manifest.omUrls.isEmpty()) return@withContext
        val idx = hourIndex.coerceIn(0, manifest.omUrls.lastIndex)
        val url = manifest.omUrls[idx]
        val alreadyCached = synchronized(cacheLock) { spatialSliceCache.containsKey(window.cacheKey(url)) }
        if (!alreadyCached) {
            fetchSpatialSlice(window, url)
        }
    }

    internal fun fetchSpatialGrid(window: AqiSliceWindow, preferredHourIndex: Int): AqiFieldGrid? {
        val manifest = fetchSpatialManifest(window.model) ?: return null
        if (manifest.omUrls.isEmpty()) return null
        val idx = preferredHourIndex.coerceIn(0, manifest.omUrls.lastIndex)
        val slice = fetchSpatialSlice(window, manifest.omUrls[idx]) ?: return null
        return synchronized(cacheLock) {
            spatialSliceCache[window.cacheKey(manifest.omUrls[idx])] = slice
            val (loadedSlices, hasNowcast) = buildLoadedSlicesMapLocked(manifest, window)
            val built = buildSpatialGrid(
                manifest = manifest,
                window = window,
                loadedSlices = loadedSlices,
                precisionMode = if (hasNowcast) AqiPrecisionMode.CAMS_NOWCAST else AqiPrecisionMode.CAMS_INSTANT
            )
            gridCache.removeAll { it.spatialWindow == window }
            gridCache.addFirst(built)
            while (gridCache.size > MAX_CACHE_ENTRIES) {
                gridCache.removeLast()
            }
            built
        }
    }

    private fun fetchSpatialManifest(model: AqiSpatialModel): SpatialManifest? {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val cached = manifestCache[model]
            if (cached != null && (now - cached.fetchedAtMillis) < CACHE_TTL_MS) {
                return cached
            }
        }
        return try {
            val conn = (URL(model.latestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ExpressiveWeather-Android")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val refTime = json.optString("reference_time", "")
            if (refTime.length < 16) return null
            val refPath = "${refTime.substring(0, 4)}/${refTime.substring(5, 7)}/${refTime.substring(8, 10)}/${refTime.substring(11, 13)}${refTime.substring(14, 16)}Z"

            val validArr = json.optJSONArray("valid_times") ?: return null
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val nowHourFloor = ((System.currentTimeMillis() / 1000L) / 3600L) * 3600L

            val allEntries = ArrayList<Pair<Long, String>>(validArr.length())
            for (i in 0 until validArr.length()) {
                val vt = validArr.optString(i, "")
                if (vt.length < 16) continue
                val epochSec = try {
                    (parser.parse(vt)?.time ?: 0L) / 1000L
                } catch (_: Exception) {
                    0L
                }
                if (epochSec <= 0L) continue
                val fileName = "${vt.substring(0, 13)}${vt.substring(14, 16)}.om"
                allEntries.add(epochSec to "${model.baseUrl}/$refPath/$fileName")
            }
            if (allEntries.isEmpty()) return null

            var startIdx = allEntries.indexOfLast { it.first <= nowHourFloor }
            if (startIdx < 0) startIdx = allEntries.indexOfFirst { it.first >= nowHourFloor }
            if (startIdx < 0) startIdx = (allEntries.size - MAX_HOURS).coerceAtLeast(0)
            val selected = allEntries.subList(startIdx, min(allEntries.size, startIdx + MAX_HOURS))

            val manifest = SpatialManifest(
                model = model,
                fetchedAtMillis = now,
                allTimestampsEpochSec = allEntries.map { it.first },
                allOmUrls = allEntries.map { it.second },
                startIndex = startIdx,
                timestampsEpochSec = selected.map { it.first },
                omUrls = selected.map { it.second }
            )
            synchronized(cacheLock) {
                manifestCache[model] = manifest
            }
            manifest
        } catch (e: Exception) {
            Log.w(TAG, "fetchSpatialManifest(${model.id}) failed: ${e.message}")
            null
        }
    }

    private fun fetchRangeBytes(url: String, rangeHeader: String, readTimeoutMs: Int = 12_000): Pair<Long?, ByteArray>? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = readTimeoutMs
            setRequestProperty("Range", rangeHeader)
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("User-Agent", "ExpressiveWeather-Android")
        }
        val code = conn.responseCode
        if (code != 206 && code != 200) {
            conn.disconnect()
            return null
        }
        val contentRange = conn.getHeaderField("Content-Range")
        val bytes = conn.inputStream.use { it.readBytes() }
        conn.disconnect()
        return parseContentRangeTotal(contentRange) to bytes
    }

    private fun parseContentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash + 1 >= header.length) return null
        return header.substring(slash + 1).trim().toLongOrNull()
    }

    private fun fetchRawPollutantSlice(window: AqiSliceWindow, url: String): RawPollutantSlice? {
        val cacheKey = window.cacheKey(url)
        synchronized(cacheLock) {
            rawSliceCache[cacheKey]?.let { return it }
        }
        return try {
            val (parsedTotal, tailBytes) = fetchRangeBytes(url, "bytes=-${window.model.tailFetchBytes}", 10_000) ?: return null
            val totalLength = parsedTotal ?: tailBytes.size.toLong()
            val tailBaseOffset = totalLength - tailBytes.size
            val meta = OmSpatialFileDecoder.parseTailMetaForVariables(
                tailBytes = tailBytes,
                fileTotalLength = totalLength,
                variableNames = CAMS_VARIABLES
            ) ?: return null

            val (lutBytes, lutBaseOffset) = if (meta.lutRangeStart >= tailBaseOffset && meta.lutRangeEndExclusive <= totalLength) {
                tailBytes to tailBaseOffset
            } else {
                val (_, fetchedLut) = fetchRangeBytes(
                    url,
                    "bytes=${meta.lutRangeStart}-${meta.lutRangeEndExclusive - 1}",
                    10_000
                ) ?: return null
                fetchedLut to meta.lutRangeStart
            }

            val plan = OmSpatialFileDecoder.buildMultiVarSubGridPlan(
                meta = meta,
                lutBytes = lutBytes,
                lutBytesBaseOffset = lutBaseOffset,
                rowStart = window.rowStart,
                rowEndExclusive = window.rowEndExclusive,
                colStart = window.colStart,
                colEndExclusive = window.colEndExclusive
            ) ?: return null

            val sortedRanges = plan.ranges.entries.sortedBy { it.value.first }
            val mergedSegments = ArrayList<Pair<Long, Long>>()
            for ((_, range) in sortedRanges) {
                if (mergedSegments.isEmpty()) {
                    mergedSegments.add(range)
                } else {
                    val last = mergedSegments.last()
                    if (range.first - last.second <= MAX_COMBINED_GAP_BYTES &&
                        (max(last.second, range.second) - last.first) <= 4 * 1024 * 1024L
                    ) {
                        mergedSegments[mergedSegments.lastIndex] = last.first to max(last.second, range.second)
                    } else {
                        mergedSegments.add(range)
                    }
                }
            }

            val fetchedSegments = ArrayList<Triple<Long, Long, ByteArray>>(mergedSegments.size)
            for ((segStart, segEnd) in mergedSegments) {
                val (_, segBytes) = fetchRangeBytes(url, "bytes=$segStart-${segEnd - 1}", 15_000) ?: return null
                fetchedSegments.add(Triple(segStart, segEnd, segBytes))
            }

            val flipVertical = window.model.northToSouth
            val outRows = plan.outRows
            val outCols = plan.outCols
            val decodedVars = HashMap<String, FloatArray>(plan.layouts.size)
            for ((name, layout) in plan.layouts) {
                val range = plan.ranges[name] ?: continue
                val seg = fetchedSegments.firstOrNull { it.first <= range.first && it.second >= range.second } ?: continue
                val arr = OmSpatialFileDecoder.decodeVariableSubGridFloats(
                    layout = layout,
                    rangeBytes = seg.third,
                    rangeStart = seg.first,
                    rowStart = plan.rowStart,
                    rowEndExclusive = plan.rowEndExclusive,
                    colStart = plan.colStart,
                    colEndExclusive = plan.colEndExclusive
                ) ?: continue
                decodedVars[name] = if (flipVertical) flipRowsSouthToNorth(arr, outRows, outCols) else arr
            }
            if (decodedVars.isEmpty()) return null

            val raw = RawPollutantSlice(
                pm25 = decodedVars["pm2_5"],
                pm10 = decodedVars["pm10"],
                ozone = decodedVars["ozone"],
                no2 = decodedVars["nitrogen_dioxide"],
                so2 = decodedVars["sulphur_dioxide"],
                co = decodedVars["carbon_monoxide"]
            )
            synchronized(cacheLock) {
                rawSliceCache[cacheKey] = raw
            }
            raw
        } catch (e: Exception) {
            Log.w(TAG, "fetchRawPollutantSlice(${window.model.id}, $url) failed: ${e.message}")
            null
        }
    }

    private fun flipRowsSouthToNorth(src: FloatArray, rows: Int, cols: Int): FloatArray {
        val dst = FloatArray(src.size)
        for (r in 0 until rows) {
            val srcOff = r * cols
            val dstOff = (rows - 1 - r) * cols
            System.arraycopy(src, srcOff, dst, dstOff, cols)
        }
        return dst
    }

    private fun fetchSpatialSlice(window: AqiSliceWindow, url: String): AqiFieldSlice? {
        val cacheKey = window.cacheKey(url)
        synchronized(cacheLock) {
            nowcastSliceCache[cacheKey]?.let { return it }
            spatialSliceCache[cacheKey]?.let { return it }
        }
        val raw = fetchRawPollutantSlice(window, url) ?: return null
        val totalPoints = window.rows * window.cols
        val aqiShort = ShortArray(totalPoints)
        for (i in 0 until totalPoints) {
            val aqi = computeUsAqi(
                pm25UgM3 = raw.pm25?.get(i),
                pm10UgM3 = raw.pm10?.get(i),
                ozoneUgM3 = raw.ozone?.get(i),
                no2UgM3 = raw.no2?.get(i),
                so2UgM3 = raw.so2?.get(i),
                coUgM3 = raw.co?.get(i)
            )
            aqiShort[i] = aqi.roundToInt().coerceIn(0, 500).toShort()
        }
        val slice = AqiFieldSlice(aqiShort)
        synchronized(cacheLock) {
            spatialSliceCache[cacheKey] = slice
        }
        return slice
    }

    private fun fetchOpenMeteoFallbackGrid(viewport: WindFieldBounds): AqiFieldGrid? {
        val expanded = WindFieldRepository.expandViewportBounds(viewport)
        val totalPoints = FALLBACK_ROWS * FALLBACK_COLS
        val latCoords = StringBuilder(totalPoints * 8)
        val lonCoords = StringBuilder(totalPoints * 9)

        for (r in 0 until FALLBACK_ROWS) {
            val lat = expanded.south + (expanded.latSpan * r.toDouble() / (FALLBACK_ROWS - 1).toDouble())
            for (c in 0 until FALLBACK_COLS) {
                val lon = WindFieldBounds.normalizeLongitude(
                    expanded.west + (expanded.lonSpan * c.toDouble() / (FALLBACK_COLS - 1).toDouble())
                )
                if (latCoords.isNotEmpty()) {
                    latCoords.append(',')
                    lonCoords.append(',')
                }
                latCoords.append(String.format(Locale.US, "%.2f", lat))
                lonCoords.append(String.format(Locale.US, "%.2f", lon))
            }
        }

        val urlStr = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=$latCoords" +
            "&longitude=$lonCoords" +
            "&hourly=us_aqi" +
            "&timeformat=unixtime" +
            "&forecast_days=2" +
            "&timezone=GMT"

        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ExpressiveWeather-Android")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val parsed = parseOpenMeteoAqiBatchJson(
                body = body,
                bounds = expanded,
                rows = FALLBACK_ROWS,
                cols = FALLBACK_COLS,
                nowEpochSec = System.currentTimeMillis() / 1000L
            )
            if (parsed != null) {
                synchronized(cacheLock) {
                    gridCache.addFirst(parsed)
                    while (gridCache.size > MAX_CACHE_ENTRIES) {
                        gridCache.removeLast()
                    }
                }
            }
            parsed
        } catch (e: Exception) {
            Log.w(TAG, "fetchOpenMeteoFallbackGrid failed: ${e.message}")
            null
        }
    }

    internal fun parseOpenMeteoAqiBatchJson(
        body: String,
        bounds: WindFieldBounds,
        rows: Int,
        cols: Int,
        nowEpochSec: Long
    ): AqiFieldGrid? {
        val trimmed = body.trim()
        if (!trimmed.startsWith("[")) return null
        val rootArray = JSONArray(trimmed)
        val expectedPoints = rows * cols
        if (rootArray.length() < expectedPoints) return null

        val firstHourly = rootArray.optJSONObject(0)?.optJSONObject("hourly") ?: return null
        val timesArr = firstHourly.optJSONArray("time") ?: return null
        if (timesArr.length() == 0) return null

        val currentHourFloor = (nowEpochSec / 3600L) * 3600L
        var startIdx = 0
        for (i in 0 until timesArr.length()) {
            if (timesArr.optLong(i, 0L) >= currentHourFloor) {
                startIdx = i
                break
            }
        }
        val availableCount = min(MAX_HOURS, timesArr.length() - startIdx)
        if (availableCount <= 0) return null

        val timestamps = ArrayList<Long>(availableCount)
        for (h in 0 until availableCount) {
            timestamps.add(timesArr.optLong(startIdx + h, currentHourFloor + h * 3600L))
        }

        val aqiPerHour = List(availableCount) { FloatArray(expectedPoints) }
        for (p in 0 until expectedPoints) {
            val hourly = rootArray.optJSONObject(p)?.optJSONObject("hourly") ?: continue
            val aqiArr = hourly.optJSONArray("us_aqi") ?: continue
            for (h in 0 until availableCount) {
                val v = aqiArr.optDouble(startIdx + h, 0.0).takeIf { it.isFinite() } ?: 0.0
                aqiPerHour[h][p] = v.toFloat().coerceIn(0f, 500f)
            }
        }

        return AqiFieldGrid(
            bounds = bounds,
            rows = rows,
            cols = cols,
            timestampsEpochSec = timestamps,
            aqiPerHour = aqiPerHour
        )
    }

    /**
     * US EPA 公式 NowCast 重み付き平均濃度（最新時刻を index 0 とする最大 12 時間配列）。
     * $w = \max(0.5, c_{\min} / c_{\max})$, $C_{\text{NowCast}} = \frac{\sum c_i w^i}{\sum w^i}$
     */
    fun computeNowCastConcentration(hourlyValuesNewestFirst: FloatArray): Float {
        if (hourlyValuesNewestFirst.isEmpty()) return Float.NaN
        var cMin = Float.POSITIVE_INFINITY
        var cMax = Float.NEGATIVE_INFINITY
        var validCount = 0
        val limit = min(hourlyValuesNewestFirst.size, 12)
        for (i in 0 until limit) {
            val v = hourlyValuesNewestFirst[i]
            if (v.isFinite() && v >= 0f) {
                if (v < cMin) cMin = v
                if (v > cMax) cMax = v
                validCount++
            }
        }
        if (validCount == 0) return Float.NaN
        if (cMax <= 1e-4f) return 0f

        val w = (cMin / cMax).coerceIn(0.5f, 1.0f)
        var num = 0.0
        var den = 0.0
        var wPow = 1.0
        for (i in 0 until limit) {
            val v = hourlyValuesNewestFirst[i]
            if (v.isFinite() && v >= 0f) {
                num += v.toDouble() * wPow
                den += wPow
            }
            wPow *= w.toDouble()
        }
        return if (den > 0.0) (num / den).toFloat() else Float.NaN
    }

    /**
     * O₃ / CO 用の移動平均濃度（最新時刻を index 0 とする最大 maxHours 時間配列）。
     */
    fun computeRollingMean(hourlyValuesNewestFirst: FloatArray, maxHours: Int = 8): Float {
        if (hourlyValuesNewestFirst.isEmpty() || maxHours <= 0) return Float.NaN
        val limit = min(hourlyValuesNewestFirst.size, maxHours)
        var sum = 0.0
        var count = 0
        for (i in 0 until limit) {
            val v = hourlyValuesNewestFirst[i]
            if (v.isFinite() && v >= 0f) {
                sum += v.toDouble()
                count++
            }
        }
        return if (count > 0) (sum / count).toFloat() else Float.NaN
    }

    /**
     * 各汚染物質濃度（µg/m³）から US EPA 基準の総合 AQI（0〜500）を算出する。
     */
    fun computeUsAqi(
        pm25UgM3: Float? = null,
        pm10UgM3: Float? = null,
        ozoneUgM3: Float? = null,
        no2UgM3: Float? = null,
        so2UgM3: Float? = null,
        coUgM3: Float? = null
    ): Float {
        var maxAqi = 0f

        if (pm25UgM3 != null && pm25UgM3.isFinite() && pm25UgM3 >= 0f) {
            maxAqi = max(maxAqi, interpolateBreakpoints(pm25UgM3, PM25_CONC, AQI_STEPS))
        }
        if (pm10UgM3 != null && pm10UgM3.isFinite() && pm10UgM3 >= 0f) {
            maxAqi = max(maxAqi, interpolateBreakpoints(pm10UgM3, PM10_CONC, AQI_STEPS))
        }
        if (ozoneUgM3 != null && ozoneUgM3.isFinite() && ozoneUgM3 >= 0f) {
            val ppb = ozoneUgM3 / 2.00f
            maxAqi = max(maxAqi, interpolateBreakpoints(ppb, O3_PPB_CONC, AQI_STEPS))
        }
        if (no2UgM3 != null && no2UgM3.isFinite() && no2UgM3 >= 0f) {
            val ppb = no2UgM3 / 1.88f
            maxAqi = max(maxAqi, interpolateBreakpoints(ppb, NO2_PPB_CONC, AQI_STEPS))
        }
        if (so2UgM3 != null && so2UgM3.isFinite() && so2UgM3 >= 0f) {
            val ppb = so2UgM3 / 2.62f
            maxAqi = max(maxAqi, interpolateBreakpoints(ppb, SO2_PPB_CONC, AQI_STEPS))
        }
        if (coUgM3 != null && coUgM3.isFinite() && coUgM3 >= 0f) {
            val ppm = coUgM3 / 1145.0f
            maxAqi = max(maxAqi, interpolateBreakpoints(ppm, CO_PPM_CONC, AQI_STEPS))
        }

        return maxAqi.coerceIn(0f, 500f)
    }

    private val AQI_STEPS = floatArrayOf(0f, 50f, 100f, 150f, 200f, 300f, 400f, 500f)
    private val PM25_CONC = floatArrayOf(0f, 9.0f, 35.4f, 55.4f, 125.4f, 225.4f, 325.4f, 500.4f)
    private val PM10_CONC = floatArrayOf(0f, 54f, 154f, 254f, 354f, 424f, 504f, 604f)
    private val O3_PPB_CONC = floatArrayOf(0f, 54f, 70f, 85f, 105f, 200f, 404f, 604f)
    private val NO2_PPB_CONC = floatArrayOf(0f, 53f, 100f, 360f, 649f, 1249f, 1649f, 2049f)
    private val SO2_PPB_CONC = floatArrayOf(0f, 35f, 75f, 185f, 304f, 604f, 804f, 1004f)
    private val CO_PPM_CONC = floatArrayOf(0f, 4.4f, 9.4f, 12.4f, 15.4f, 30.4f, 40.4f, 50.4f)

    private fun interpolateBreakpoints(value: Float, conc: FloatArray, aqi: FloatArray): Float {
        if (value <= conc[0]) return aqi[0]
        val last = conc.lastIndex
        if (value >= conc[last]) return aqi[last]
        for (i in 0 until last) {
            val cLo = conc[i]
            val cHi = conc[i + 1]
            if (value <= cHi) {
                val frac = ((value - cLo) / (cHi - cLo).coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                return aqi[i] + (aqi[i + 1] - aqi[i]) * frac
            }
        }
        return aqi[last]
    }

    /**
     * US AQI (0〜500) の滑らかなヒートマップ ARGB カラーランプ。
     */
    fun aqiToArgb(aqi: Float, alpha: Int = 188): Int {
        val v = aqi.coerceIn(0f, 500f)
        val stops = floatArrayOf(0f, 35f, 65f, 100f, 145f, 200f, 300f, 400f, 500f)
        val reds = intArrayOf(0x12, 0x2E, 0xA8, 0xF5, 0xF5, 0xE6, 0x9B, 0x7E, 0x52)
        val greens = intArrayOf(0xD6, 0xDC, 0xE0, 0xB8, 0x42, 0x1A, 0x3A, 0x0A, 0x04)
        val blues = intArrayOf(0x52, 0x44, 0x26, 0x14, 0x24, 0x78, 0xB8, 0x26, 0x18)

        var idx = 0
        while (idx < stops.lastIndex - 1 && v > stops[idx + 1]) {
            idx++
        }
        val t = ((v - stops[idx]) / (stops[idx + 1] - stops[idx]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
        val r = (reds[idx] + (reds[idx + 1] - reds[idx]) * t).roundToInt().coerceIn(0, 255)
        val g = (greens[idx] + (greens[idx + 1] - greens[idx]) * t).roundToInt().coerceIn(0, 255)
        val b = (blues[idx] + (blues[idx + 1] - blues[idx]) * t).roundToInt().coerceIn(0, 255)
        val a = alpha.coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
