package io.github.nemynew.expressiveweather.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

/**
 * 風マップの表示領域（緯度・経度バウンディングボックス、日付変更線またぎ対応）
 */
data class WindFieldBounds(
    val south: Double,
    val north: Double,
    val west: Double,
    val east: Double
) {
    val latSpan: Double get() = (north - south).coerceAtLeast(0.01)

    val lonSpan: Double
        get() {
            val raw = if (east >= west) east - west else (east + 360.0) - west
            return raw.coerceIn(0.01, 360.0)
        }

    val centerLat: Double get() = (south + north) * 0.5

    /**
     * Web Mercator 投影上の正確な画面中央緯度（広域ズーム時の緯度歪みを補正）。
     */
    val mercatorCenterLat: Double
        get() {
            val sRad = Math.toRadians(south.coerceIn(-85.0511, 85.0511))
            val nRad = Math.toRadians(north.coerceIn(-85.0511, 85.0511))
            val mercMid = (ln(tan(PI * 0.25 + sRad * 0.5)) + ln(tan(PI * 0.25 + nRad * 0.5))) * 0.5
            return Math.toDegrees(atan(sinh(mercMid))).coerceIn(-85.0511, 85.0511)
        }

    val centerLon: Double get() = normalizeLongitude(west + lonSpan * 0.5)

    fun lonOffsetFromWest(lon: Double): Double {
        var diff = lon - west
        while (diff < 0.0) diff += 360.0
        while (diff >= 360.0) diff -= 360.0
        return diff
    }

    fun contains(other: WindFieldBounds): Boolean {
        if (south > other.south || north < other.north) return false
        if (lonSpan >= 359.0) return true
        val westOff = lonOffsetFromWest(other.west)
        return westOff <= lonSpan + 1e-6 && (westOff + other.lonSpan) <= lonSpan + 1e-6
    }

    /**
     * 指定ビューポートの大部分（50%以上）をこの範囲がカバーしているか判定。
     * 別大陸へパンした直後に旧グリッド端が引き伸ばされて表示されるのを防ぐ。
     */
    fun coversMostOf(viewport: WindFieldBounds): Boolean {
        val overlapSouth = max(south, viewport.south)
        val overlapNorth = min(north, viewport.north)
        val latOverlap = (overlapNorth - overlapSouth).coerceAtLeast(0.0)
        val latRatio = latOverlap / viewport.latSpan

        val lonRatio = if (lonSpan >= 359.0) {
            1.0
        } else {
            val vStart = lonOffsetFromWest(viewport.west)
            val vEnd = vStart + viewport.lonSpan
            val overlap1 = (min(vEnd, lonSpan) - max(vStart, 0.0)).coerceAtLeast(0.0)
            val overlap2 = (min(vEnd - 360.0, lonSpan) - max(vStart - 360.0, 0.0)).coerceAtLeast(0.0)
            ((overlap1 + overlap2) / viewport.lonSpan).coerceIn(0.0, 1.0)
        }
        return (latRatio * lonRatio) >= 0.45
    }

    companion object {
        fun normalizeLongitude(lon: Double): Double {
            var v = lon
            while (v > 180.0) v -= 360.0
            while (v < -180.0) v += 360.0
            return v
        }
    }
}

/**
 * 高精細モデル（気象庁 MSM 5km 等）の 1 時間分の圧縮風ベクトル（0.1 m/s 固定小数点）
 * 505×481 格子でも u+v 合計 約 970KB と省メモリに保持可能。
 */
class WindFieldSlice(
    val uDeciMs: ShortArray,
    val vDeciMs: ShortArray
)

/**
 * Open-Meteo S3 空間バイナリ `.om` 対応の数値予報モデル定義。
 * 日本域は 5km (JMA MSM)、欧州は 7km (DWD ICON-EU)、
 * 米国・アジア・オセアニア含む海外全域は 13km (NOAA GFS) / 25km (ECMWF IFS) を自動選択する。
 */
enum class WindSpatialModel(
    val id: String,
    val baseUrl: String,
    val bounds: WindFieldBounds,
    val fullRows: Int,
    val fullCols: Int,
    val isGlobal: Boolean,
    val tailFetchBytes: Int,
    val labelJa: String,
    val labelKo: String,
    val labelZhCn: String,
    val labelZhTw: String,
    val labelEn: String
) {
    JMA_MSM(
        id = "jma_msm",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/jma_msm",
        bounds = WindFieldBounds(south = 22.4, north = 47.6, west = 120.0, east = 150.0),
        fullRows = 505,
        fullCols = 481,
        isGlobal = false,
        tailFetchBytes = 12_288,
        labelJa = "気象庁 MSM (5km)",
        labelKo = "일본 기상청 MSM (5km)",
        labelZhCn = "日本气象厅 MSM (5km)",
        labelZhTw = "日本氣象廳 MSM (5km)",
        labelEn = "JMA MSM (5km)"
    ),
    DWD_ICON_EU(
        id = "dwd_icon_eu",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/dwd_icon_eu",
        bounds = WindFieldBounds(south = 29.5, north = 70.5, west = -23.5, east = 62.5),
        fullRows = 657,
        fullCols = 1377,
        isGlobal = false,
        tailFetchBytes = 32_768,
        labelJa = "DWD ICON-EU (7km)",
        labelKo = "DWD ICON-EU (7km)",
        labelZhCn = "DWD ICON-EU (7km)",
        labelZhTw = "DWD ICON-EU (7km)",
        labelEn = "DWD ICON-EU (7km)"
    ),
    NCEP_GFS_13KM(
        id = "ncep_gfs013",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/ncep_gfs013",
        bounds = WindFieldBounds(south = -89.912125, north = 89.912125, west = -180.0, east = 179.88281),
        fullRows = 1536,
        fullCols = 3072,
        isGlobal = true,
        tailFetchBytes = 32_768,
        labelJa = "NOAA GFS (13km)",
        labelKo = "NOAA GFS (13km)",
        labelZhCn = "NOAA GFS (13km)",
        labelZhTw = "NOAA GFS (13km)",
        labelEn = "NOAA GFS (13km)"
    ),
    ECMWF_IFS_25KM(
        id = "ecmwf_ifs025",
        baseUrl = "https://openmeteo.s3.amazonaws.com/data_spatial/ecmwf_ifs025",
        bounds = WindFieldBounds(south = -90.0, north = 90.0, west = -180.0, east = 179.75),
        fullRows = 721,
        fullCols = 1440,
        isGlobal = true,
        tailFetchBytes = 24_576,
        labelJa = "ECMWF IFS (25km)",
        labelKo = "ECMWF IFS (25km)",
        labelZhCn = "ECMWF IFS (25km)",
        labelZhTw = "ECMWF IFS (25km)",
        labelEn = "ECMWF IFS (25km)"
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

/**
 * 空間バイナリ `.om` の部分取得ウィンドウ情報（キャッシュキー・遅延読み込み用）
 */
data class SpatialSliceWindow(
    val model: WindSpatialModel,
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
        val south = mb.south + rowStart * latStep
        val north = mb.south + (rowEndExclusive - 1) * latStep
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
 * 格子状の時系列風ベクトル場（u: 東向き m/s, v: 北向き m/s）
 */
data class WindFieldGrid(
    val bounds: WindFieldBounds,
    val rows: Int,
    val cols: Int,
    val timestampsEpochSec: List<Long>,
    val uPerHour: List<FloatArray>,
    val vPerHour: List<FloatArray>,
    val speedPerHour: List<FloatArray>,
    val fetchedAtMillis: Long = System.currentTimeMillis(),
    val highResSlices: Map<Int, WindFieldSlice>? = null,
    val isHighResJmaMsm: Boolean = false,
    val spatialModel: WindSpatialModel? = if (isHighResJmaMsm) WindSpatialModel.JMA_MSM else null,
    val spatialWindow: SpatialSliceWindow? = null
) {
    val frameCount: Int get() = timestampsEpochSec.size
    val isHighResSpatial: Boolean get() = highResSlices != null || spatialModel != null || isHighResJmaMsm

    fun hasHourLoaded(hourIndex: Int): Boolean {
        if (highResSlices != null) return highResSlices.containsKey(hourIndex)
        return hourIndex in uPerHour.indices
    }

    /**
     * 指定時刻・指定座標の風ベクトル (u, v, speedMs) を取得する。
     * - 高精細 5km 気象庁 MSM（505×481）では高速バイリニア補間（5km 解像度をシャープに保持）
     * - 海外・広域 13×13 格子では Catmull-Rom バイキュービック補間（格子筋を解消）
     */
    fun sampleVector(hourIndex: Int, lat: Double, lon: Double): Triple<Float, Float, Float> {
        if (rows < 2 || cols < 2) return Triple(0f, 0f, 0f)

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
            val slice = slices[hourIndex] ?: slices.values.firstOrNull() ?: return Triple(0f, 0f, 0f)
            val r0 = fy.toInt().coerceIn(0, rows - 2)
            val c0 = fx.toInt().coerceIn(0, cols - 2)
            val ty = fy - r0
            val tx = fx - c0
            val i00 = r0 * cols + c0
            val i01 = i00 + 1
            val i10 = i00 + cols
            val i11 = i10 + 1
            val w00 = (1f - tx) * (1f - ty)
            val w01 = tx * (1f - ty)
            val w10 = (1f - tx) * ty
            val w11 = tx * ty

            val uArr = slice.uDeciMs
            val vArr = slice.vDeciMs
            val u = (uArr[i00] * w00 + uArr[i01] * w01 + uArr[i10] * w10 + uArr[i11] * w11) * 0.1f
            val v = (vArr[i00] * w00 + vArr[i01] * w01 + vArr[i10] * w10 + vArr[i11] * w11) * 0.1f
            val spd = hypot(u.toDouble(), v.toDouble()).toFloat()
            return Triple(u, v, spd)
        }

        if (uPerHour.isEmpty()) return Triple(0f, 0f, 0f)
        val idx = hourIndex.coerceIn(0, uPerHour.lastIndex)
        val uArr = uPerHour[idx]
        val vArr = vPerHour[idx]
        val sArr = speedPerHour[idx]

        val u = sampleBicubic(uArr, fx, fy)
        val v = sampleBicubic(vArr, fx, fy)
        val rawSpeed = sampleBicubic(sArr, fx, fy).coerceAtLeast(0f)
        val vecSpeed = hypot(u.toDouble(), v.toDouble()).toFloat()
        return Triple(u, v, max(rawSpeed, vecSpeed))
    }

    private fun sampleBicubic(arr: FloatArray, fx: Float, fy: Float): Float {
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

        val row0 = catmullRom(arr[r0 * cols + c0], arr[r0 * cols + c1], arr[r0 * cols + c2], arr[r0 * cols + c3], tx)
        val row1 = catmullRom(arr[r1 * cols + c0], arr[r1 * cols + c1], arr[r1 * cols + c2], arr[r1 * cols + c3], tx)
        val row2 = catmullRom(arr[r2 * cols + c0], arr[r2 * cols + c1], arr[r2 * cols + c2], arr[r2 * cols + c3], tx)
        val row3 = catmullRom(arr[r3 * cols + c0], arr[r3 * cols + c1], arr[r3 * cols + c2], arr[r3 * cols + c3], tx)
        return catmullRom(row0, row1, row2, row3, ty)
    }

    private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
    }
}

/**
 * Open-Meteo 複数座標バッチ API から広域の風場（風速・風向の格子データ）を取得・キャッシュするリポジトリ。
 * - 日本域は JMA MSM/GSM、海外は ECMWF/GFS/ICON 等が Open-Meteo 側で自動選択される
 * - 1回のHTTP通信で25時間分（現在〜24時間先）の 10x10 格子風場を一括取得
 * - ビューポート包含＋解像度比率チェック付きキャッシュによりズーム時も常に高精細
 */
object WindFieldRepository {
    private const val TAG = "WindFieldRepository"
    private const val GRID_ROWS = 13
    private const val GRID_COLS = 13
    private const val MAX_HOURS = 25
    private const val CACHE_TTL_MS = 20 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 12
    private const val MAX_SPATIAL_SLICE_CACHE = 18
    private const val CHUNK_SNAP = 32
    private const val MAX_COMBINED_GAP_BYTES = 64 * 1024L

    val JMA_MSM_BOUNDS: WindFieldBounds = WindSpatialModel.JMA_MSM.bounds

    private data class SpatialManifest(
        val model: WindSpatialModel,
        val fetchedAtMillis: Long,
        val timestampsEpochSec: List<Long>,
        val omUrls: List<String>
    )

    private val cacheLock = Any()
    private val gridCache = ArrayDeque<WindFieldGrid>()
    private val manifestCache = HashMap<WindSpatialModel, SpatialManifest>()
    private val spatialSliceCache = object : LinkedHashMap<String, WindFieldSlice>(20, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, WindFieldSlice>?): Boolean {
            return size > MAX_SPATIAL_SLICE_CACHE
        }
    }

    fun isViewportInsideJmaMsm(visibleBounds: WindFieldBounds): Boolean {
        return visibleBounds.latSpan <= 32.0 &&
            visibleBounds.lonSpan <= 36.0 &&
            WindSpatialModel.JMA_MSM.bounds.coversMostOf(visibleBounds)
    }

    /**
     * 現在の表示領域に最適な高精細空間モデル（`.om`）と部分取得ウィンドウを決定する。
     * - 日本・韓国・台湾域: 気象庁 MSM 5km（全格子 505×481）
     * - 欧州域（中・近距離）: DWD ICON-EU 7km（チャンク整合サブグリッド）
     * - 米国・アジア・オセアニア・南米等の海外全域（中・近距離）: NOAA GFS 13km（チャンク整合サブグリッド）
     * - 全球超広域または日付変更線またぎ: ECMWF IFS 25km（全地球 721×1440）
     */
    internal fun selectSpatialWindow(visibleBounds: WindFieldBounds): SpatialSliceWindow {
        if (isViewportInsideJmaMsm(visibleBounds)) {
            val m = WindSpatialModel.JMA_MSM
            return SpatialSliceWindow(m, 0, m.fullRows, 0, m.fullCols)
        }

        val crossesAntimeridian = visibleBounds.west > visibleBounds.east
        if (!crossesAntimeridian &&
            visibleBounds.latSpan <= 44.0 &&
            visibleBounds.lonSpan <= 78.0 &&
            WindSpatialModel.DWD_ICON_EU.bounds.coversMostOf(visibleBounds)
        ) {
            return computeChunkAlignedWindow(
                model = WindSpatialModel.DWD_ICON_EU,
                viewport = visibleBounds,
                marginFrac = 0.45,
                minMarginDeg = 4.0
            )
        }

        if (!crossesAntimeridian &&
            visibleBounds.latSpan <= 60.0 &&
            visibleBounds.lonSpan <= 105.0
        ) {
            return computeChunkAlignedWindow(
                model = WindSpatialModel.NCEP_GFS_13KM,
                viewport = visibleBounds,
                marginFrac = 0.50,
                minMarginDeg = 6.0
            )
        }

        val global = WindSpatialModel.ECMWF_IFS_25KM
        return SpatialSliceWindow(global, 0, global.fullRows, 0, global.fullCols)
    }

    internal fun computeChunkAlignedWindow(
        model: WindSpatialModel,
        viewport: WindFieldBounds,
        marginFrac: Double,
        minMarginDeg: Double
    ): SpatialSliceWindow {
        val mb = model.bounds
        val latMargin = max(minMarginDeg, viewport.latSpan * marginFrac)
        val lonMargin = max(minMarginDeg, viewport.lonSpan * marginFrac)

        val targetSouth = (viewport.south - latMargin).coerceIn(mb.south, mb.north)
        val targetNorth = (viewport.north + latMargin).coerceIn(mb.south, mb.north)
        val targetWest = (viewport.west - lonMargin).coerceIn(mb.west, mb.east)
        val targetEast = (viewport.east + lonMargin).coerceIn(mb.west, mb.east)

        val latStep = mb.latSpan / (model.fullRows - 1).coerceAtLeast(1)
        val lonStep = mb.lonSpan / (model.fullCols - 1).coerceAtLeast(1)

        val rawR0 = ((targetSouth - mb.south) / latStep).toInt().coerceIn(0, model.fullRows - 1)
        val rawR1 = (kotlin.math.ceil((targetNorth - mb.south) / latStep).toInt() + 1).coerceIn(rawR0 + 2, model.fullRows)
        val rawC0 = ((targetWest - mb.west) / lonStep).toInt().coerceIn(0, model.fullCols - 1)
        val rawC1 = (kotlin.math.ceil((targetEast - mb.west) / lonStep).toInt() + 1).coerceIn(rawC0 + 2, model.fullCols)

        // 32×32 チャンク境界にスナップし、微細なパンでキャッシュミスしないようにする
        val r0 = (rawR0 / CHUNK_SNAP) * CHUNK_SNAP
        val r1 = min(model.fullRows, ((rawR1 + CHUNK_SNAP - 1) / CHUNK_SNAP) * CHUNK_SNAP)
        val c0 = (rawC0 / CHUNK_SNAP) * CHUNK_SNAP
        val c1 = min(model.fullCols, ((rawC1 + CHUNK_SNAP - 1) / CHUNK_SNAP) * CHUNK_SNAP)

        return SpatialSliceWindow(
            model = model,
            rowStart = r0.coerceIn(0, model.fullRows - 2),
            rowEndExclusive = r1.coerceIn(r0 + 2, model.fullRows),
            colStart = c0.coerceIn(0, model.fullCols - 2),
            colEndExclusive = c1.coerceIn(c0 + 2, model.fullCols)
        )
    }

    /**
     * 気象風向（風が吹いてくる方位: 北=0°, 東=90°, 南=180°, 西=270°）と風速 (m/s) を
     * 画面描画用の移動ベクトル (u: +東, v: +北) へ変換する
     */
    internal fun meteorologicalToVector(speedMs: Double, directionFromDeg: Double): Pair<Float, Float> {
        val safeSpeed = if (speedMs.isFinite()) speedMs.coerceAtLeast(0.0) else 0.0
        val safeDir = if (directionFromDeg.isFinite()) directionFromDeg else 0.0
        val rad = Math.toRadians(safeDir)
        val u = (-safeSpeed * sin(rad)).toFloat()
        val v = (-safeSpeed * cos(rad)).toFloat()
        return u to v
    }

    /**
     * 風ベクトル (u: +東, v: +北) から気象風向（吹いてくる方位 0..360°）を復元する
     */
    internal fun vectorToMeteorologicalDegrees(u: Float, v: Float): Float {
        if (abs(u) < 1e-4f && abs(v) < 1e-4f) return 0f
        val fromRad = atan2((-u).toDouble(), (-v).toDouble())
        val deg = (fromRad * 180.0 / PI).toFloat()
        return (deg % 360f + 360f) % 360f
    }

    /**
     * Yahoo!天気 / Windy 系の高彩度・高視認性な風速カラーランプ (m/s -> ARGB)
     * HSV 空間で色相・彩度を連続補間することで、中間風速でも色が濁らず鮮やかな発色を維持する
     */
    fun windSpeedToArgb(speedMs: Float, alpha: Int = 255): Int {
        val s = speedMs.coerceIn(0f, 36f)
        data class HsvStop(val speed: Float, val h: Float, val sat: Float, val v: Float)
        // Hue は 224°(青) -> 150°(緑) -> 46°(黄) -> 0°(赤) -> -45°(マゼンタ) -> -84°(紫) と単調減少させて最短経路で鮮やかに補間
        val stops = arrayOf(
            HsvStop(0.0f, 224f, 0.88f, 0.84f),  // Calm deep blue
            HsvStop(2.0f, 200f, 0.92f, 0.92f),  // Light vivid sky blue
            HsvStop(4.0f, 150f, 0.88f, 0.82f),  // Breeze emerald green
            HsvStop(7.0f, 96f, 0.90f, 0.84f),   // Moderate vivid leaf-lime green
            HsvStop(10.0f, 46f, 0.98f, 0.94f),  // Fresh rich golden amber
            HsvStop(14.0f, 22f, 0.98f, 0.95f),  // Strong vivid orange
            HsvStop(19.0f, 2f, 0.94f, 0.90f),   // Gale vivid crimson red
            HsvStop(25.0f, -45f, 0.88f, 0.82f), // Storm vivid magenta (315°)
            HsvStop(32.0f, -84f, 0.86f, 0.78f)  // Violent deep violet (276°)
        )
        var lower = stops.first()
        var upper = stops.last()
        for (i in 0 until stops.lastIndex) {
            if (s >= stops[i].speed && s <= stops[i + 1].speed) {
                lower = stops[i]
                upper = stops[i + 1]
                break
            }
        }
        val span = (upper.speed - lower.speed).coerceAtLeast(0.001f)
        val t = ((s - lower.speed) / span).coerceIn(0f, 1f)
        val hRaw = lower.h + (upper.h - lower.h) * t
        val hue = ((hRaw % 360f) + 360f) % 360f
        val sat = (lower.sat + (upper.sat - lower.sat) * t).coerceIn(0f, 1f)
        val value = (lower.v + (upper.v - lower.v) * t).coerceIn(0f, 1f)
        val (r, g, b) = hsvToRgb(hue, sat, value)
        val a = alpha.coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun hsvToRgb(h: Float, s: Float, v: Float): Triple<Int, Int, Int> {
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Triple(
            ((rf + m) * 255f).toInt().coerceIn(0, 255),
            ((gf + m) * 255f).toInt().coerceIn(0, 255),
            ((bf + m) * 255f).toInt().coerceIn(0, 255)
        )
    }

    /**
     * 画面の広さに応じた世界固定の 2 倍比グリッド間隔（度）を選択する（13x13 = 12区間）。
     * - Tier 1 (maxSpan <= 22° / ズーム 5.2〜18): 固定 2.0° 間隔（24°×24°、日本全域〜市街地まで1枚で固定）
     * - Tier 2 (maxSpan <= 44° / ズーム 3.8〜5.2): 固定 4.0° 間隔（48°×48°、Tier 1 のちょうど2倍格子）
     * - Tier 3 (maxSpan <= 88° / ズーム 2.8〜3.8): 固定 8.0° 間隔（96°×96°、Tier 2 のちょうど2倍格子）
     * - Tier 4 (全球ズーム): 固定 12°/16° 間隔（144°×192°）
     * 通常のズームイン／アウト（ズーム 5.2〜18）で完全に同一グリッドを維持し、
     * 階層切替時も 2 倍比の整合格子とすることで色分布の急変を防止する。
     */
    internal fun selectGridStepDegrees(raw: WindFieldBounds): Pair<Double, Double> {
        val maxSpan = max(raw.latSpan, raw.lonSpan)
        return when {
            maxSpan <= 22.0 -> 2.0 to 2.0
            maxSpan <= 44.0 -> 4.0 to 4.0
            maxSpan <= 88.0 -> 8.0 to 8.0
            else -> 12.0 to 16.0
        }
    }

    /**
     * 画面の可視領域を世界固定の整数倍グリッド境界へ最近接スナップして取得範囲を決定する。
     */
    internal fun expandViewportBounds(raw: WindFieldBounds): WindFieldBounds {
        val (latStep, lonStep) = selectGridStepDegrees(raw)
        val latTotal = latStep * (GRID_ROWS - 1)
        val lonTotal = lonStep * (GRID_COLS - 1)

        val centerLat = raw.centerLat.coerceIn(-75.0, 75.0)
        val centerLon = raw.centerLon

        val idealSouth = round((centerLat - latTotal * 0.5) / latStep) * latStep
        val maxSouth = (78.0 - latTotal).coerceAtLeast(-78.0)
        val south = idealSouth.coerceIn(-78.0, maxSouth)
        val north = (south + latTotal).coerceAtMost(80.0)

        val west = WindFieldBounds.normalizeLongitude(
            round((centerLon - lonTotal * 0.5) / lonStep) * lonStep
        )
        val east = WindFieldBounds.normalizeLongitude(west + lonTotal)
        return WindFieldBounds(south = south, north = north, west = west, east = east)
    }

    fun getCachedGridFor(visibleBounds: WindFieldBounds, preferredHourIndex: Int = 0): WindFieldGrid? {
        val now = System.currentTimeMillis()
        val desiredWindow = selectSpatialWindow(visibleBounds)
        synchronized(cacheLock) {
            // 1. 同一モデルで現在ビューポートを包含するキャッシュ済み空間グリッドを優先返却
            val manifest = manifestCache[desiredWindow.model]
            if (manifest != null && (now - manifest.fetchedAtMillis) < CACHE_TTL_MS && manifest.omUrls.isNotEmpty()) {
                val idx = preferredHourIndex.coerceIn(0, manifest.omUrls.lastIndex)
                val exactKey = desiredWindow.cacheKey(manifest.omUrls[idx])
                if (spatialSliceCache.containsKey(exactKey)) {
                    val loadedSlices = buildLoadedSlicesMapLocked(manifest, desiredWindow)
                    return buildSpatialGrid(manifest, desiredWindow, loadedSlices)
                }
            }
            // 2. パン直後など、別ウィンドウでも現在ビューポートを十分包含する高精細グリッドがあれば即時再利用
            val cachedSpatial = gridCache.firstOrNull { cached ->
                cached.isHighResSpatial &&
                    cached.spatialModel == desiredWindow.model &&
                    (now - cached.fetchedAtMillis) < CACHE_TTL_MS &&
                    cached.bounds.contains(visibleBounds) &&
                    cached.hasHourLoaded(preferredHourIndex.coerceIn(0, (cached.frameCount - 1).coerceAtLeast(0)))
            }
            if (cachedSpatial != null) return cachedSpatial
        }

        val (desiredLatStep, _) = selectGridStepDegrees(visibleBounds)
        val desiredLatSpan = desiredLatStep * (GRID_ROWS - 1)
        synchronized(cacheLock) {
            return gridCache.firstOrNull { cached ->
                !cached.isHighResSpatial &&
                    (now - cached.fetchedAtMillis) < CACHE_TTL_MS &&
                    cached.bounds.contains(visibleBounds) &&
                    cached.bounds.latSpan <= desiredLatSpan * 1.15
            }
        }
    }

    private fun buildLoadedSlicesMapLocked(
        manifest: SpatialManifest,
        window: SpatialSliceWindow
    ): Map<Int, WindFieldSlice> {
        val map = HashMap<Int, WindFieldSlice>()
        manifest.omUrls.forEachIndexed { i, url ->
            spatialSliceCache[window.cacheKey(url)]?.let { map[i] = it }
        }
        return map
    }

    private fun buildSpatialGrid(
        manifest: SpatialManifest,
        window: SpatialSliceWindow,
        loadedSlices: Map<Int, WindFieldSlice>
    ): WindFieldGrid {
        return WindFieldGrid(
            bounds = window.toBounds(),
            rows = window.rows,
            cols = window.cols,
            timestampsEpochSec = manifest.timestampsEpochSec,
            uPerHour = emptyList(),
            vPerHour = emptyList(),
            speedPerHour = emptyList(),
            fetchedAtMillis = manifest.fetchedAtMillis,
            highResSlices = loadedSlices,
            isHighResJmaMsm = (window.model == WindSpatialModel.JMA_MSM),
            spatialModel = window.model,
            spatialWindow = window
        )
    }

    suspend fun fetchWindField(
        visibleBounds: WindFieldBounds,
        preferredHourIndex: Int = 0
    ): WindFieldGrid? = withContext(Dispatchers.IO) {
        getCachedGridFor(visibleBounds, preferredHourIndex)?.let { return@withContext it }

        // 1. 地域・ズームに最適な高精細空間バイナリ `.om`（JMA MSM 5km / ICON-EU 7km / NOAA GFS 13km / ECMWF 25km）を取得
        val primaryWindow = selectSpatialWindow(visibleBounds)
        fetchSpatialGrid(primaryWindow, preferredHourIndex)?.let { return@withContext it }

        // 2. 地域モデル（ICON-EU / GFS 13km / MSM）取得失敗時は全球 ECMWF IFS 25km 空間バイナリへフォールバック
        if (primaryWindow.model != WindSpatialModel.ECMWF_IFS_25KM) {
            val fallbackModel = WindSpatialModel.ECMWF_IFS_25KM
            val fallbackWindow = SpatialSliceWindow(fallbackModel, 0, fallbackModel.fullRows, 0, fallbackModel.fullCols)
            fetchSpatialGrid(fallbackWindow, preferredHourIndex)?.let { return@withContext it }
        }

        // 3. 最終フォールバック: Open-Meteo ポイント一括 API（13×13）
        val expanded = expandViewportBounds(visibleBounds)
        val latCoords = StringBuilder()
        val lonCoords = StringBuilder()
        val totalPoints = GRID_ROWS * GRID_COLS

        for (r in 0 until GRID_ROWS) {
            val lat = expanded.south + expanded.latSpan * (r.toDouble() / (GRID_ROWS - 1))
            for (c in 0 until GRID_COLS) {
                val lon = WindFieldBounds.normalizeLongitude(
                    expanded.west + expanded.lonSpan * (c.toDouble() / (GRID_COLS - 1))
                )
                if (latCoords.isNotEmpty()) {
                    latCoords.append(',')
                    lonCoords.append(',')
                }
                latCoords.append(String.format(Locale.US, "%.3f", lat))
                lonCoords.append(String.format(Locale.US, "%.3f", lon))
            }
        }

        val urlStr = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latCoords" +
            "&longitude=$lonCoords" +
            "&hourly=wind_speed_10m,wind_direction_10m" +
            "&wind_speed_unit=ms" +
            "&timeformat=unixtime" +
            "&forecast_days=2" +
            "&timezone=GMT"

        try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ExpressiveWeather-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                Log.w(TAG, "Open-Meteo wind grid HTTP $code")
                conn.disconnect()
                return@withContext null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val parsed = parseOpenMeteoWindBatchJson(
                body = body,
                bounds = expanded,
                rows = GRID_ROWS,
                cols = GRID_COLS,
                nowEpochSec = System.currentTimeMillis() / 1000L
            )
            if (parsed != null && parsed.uPerHour.isNotEmpty() && parsed.rows * parsed.cols == totalPoints) {
                synchronized(cacheLock) {
                    gridCache.addFirst(parsed)
                    while (gridCache.size > MAX_CACHE_ENTRIES) {
                        gridCache.removeLast()
                    }
                }
            }
            parsed
        } catch (e: Exception) {
            Log.w(TAG, "fetchWindField failed: ${e.message}")
            null
        }
    }

    /**
     * タイムライン操作・再生時に、高精細空間モデル（JMA MSM / ICON-EU / GFS 13km / ECMWF 25km）の
     * 指定時刻スライスが未取得ならオンデマンド取得する。
     */
    suspend fun ensureHourLoaded(grid: WindFieldGrid, hourIndex: Int): WindFieldGrid = withContext(Dispatchers.IO) {
        if (!grid.isHighResSpatial || grid.hasHourLoaded(hourIndex)) return@withContext grid
        val window = grid.spatialWindow ?: return@withContext grid
        fetchSpatialGrid(window, hourIndex) ?: grid
    }

    /**
     * 再生中に次の時刻の空間スライスを裏で先読みする（UIを止めない）。
     */
    suspend fun prefetchSpatialHour(grid: WindFieldGrid, hourIndex: Int) = withContext(Dispatchers.IO) {
        val window = grid.spatialWindow ?: return@withContext
        val manifest = fetchSpatialManifest(window.model) ?: return@withContext
        if (manifest.omUrls.isEmpty()) return@withContext
        val idx = hourIndex.coerceIn(0, manifest.omUrls.lastIndex)
        val url = manifest.omUrls[idx]
        val cacheKey = window.cacheKey(url)
        val alreadyCached = synchronized(cacheLock) { spatialSliceCache.containsKey(cacheKey) }
        if (!alreadyCached) {
            fetchSpatialSlice(window, url)
        }
    }

    suspend fun prefetchJmaMsmHour(hourIndex: Int) = withContext(Dispatchers.IO) {
        val m = WindSpatialModel.JMA_MSM
        val window = SpatialSliceWindow(m, 0, m.fullRows, 0, m.fullCols)
        val manifest = fetchSpatialManifest(m) ?: return@withContext
        if (manifest.omUrls.isEmpty()) return@withContext
        val idx = hourIndex.coerceIn(0, manifest.omUrls.lastIndex)
        val url = manifest.omUrls[idx]
        val alreadyCached = synchronized(cacheLock) { spatialSliceCache.containsKey(window.cacheKey(url)) }
        if (!alreadyCached) {
            fetchSpatialSlice(window, url)
        }
    }

    internal fun fetchSpatialGrid(window: SpatialSliceWindow, preferredHourIndex: Int): WindFieldGrid? {
        val manifest = fetchSpatialManifest(window.model) ?: return null
        if (manifest.omUrls.isEmpty()) return null
        val idx = preferredHourIndex.coerceIn(0, manifest.omUrls.lastIndex)
        val slice = fetchSpatialSlice(window, manifest.omUrls[idx]) ?: return null
        val grid = synchronized(cacheLock) {
            spatialSliceCache[window.cacheKey(manifest.omUrls[idx])] = slice
            val loadedSlices = buildLoadedSlicesMapLocked(manifest, window)
            val built = buildSpatialGrid(manifest, window, loadedSlices)
            gridCache.removeAll { it.spatialWindow == window }
            gridCache.addFirst(built)
            while (gridCache.size > MAX_CACHE_ENTRIES) {
                gridCache.removeLast()
            }
            built
        }
        return grid
    }

    private fun fetchSpatialManifest(model: WindSpatialModel): SpatialManifest? {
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
            // "2026-11-27T00:00:00Z" -> "2026/11/27/0000Z"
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
                // "2026-11-27T06:00Z" -> "2026-11-27T0600.om"
                val fileName = "${vt.substring(0, 13)}${vt.substring(14, 16)}.om"
                allEntries.add(epochSec to "${model.baseUrl}/$refPath/$fileName")
            }
            if (allEntries.isEmpty()) return null

            // ECMWF の 3時間刻みにも対応しつつ現在時刻に最も近い直近フレームから最大 25 フレームを選択
            var startIdx = allEntries.indexOfLast { it.first <= nowHourFloor }
            if (startIdx < 0) startIdx = allEntries.indexOfFirst { it.first >= nowHourFloor }
            if (startIdx < 0) startIdx = (allEntries.size - MAX_HOURS).coerceAtLeast(0)
            val selected = allEntries.subList(startIdx, min(allEntries.size, startIdx + MAX_HOURS))

            val manifest = SpatialManifest(
                model = model,
                fetchedAtMillis = now,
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

    private fun fetchSpatialSlice(window: SpatialSliceWindow, url: String): WindFieldSlice? {
        val cacheKey = window.cacheKey(url)
        synchronized(cacheLock) {
            spatialSliceCache[cacheKey]?.let { return it }
        }
        return try {
            // 1. 末尾メタデータ（12〜32KB）を Range 取得
            val (parsedTotal, tailBytes) = fetchRangeBytes(url, "bytes=-${window.model.tailFetchBytes}", 10_000) ?: return null
            val totalLength = parsedTotal ?: tailBytes.size.toLong()
            val tailBaseOffset = totalLength - tailBytes.size
            val meta = OmSpatialFileDecoder.parseTailMetaForWind(tailBytes, totalLength) ?: return null

            // 2. u/v LUT が末尾バッファ内に収まっていれば追加通信なし、収まっていなければ LUT 部分（2〜12KB）のみピンポイント取得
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

            val plan = OmSpatialFileDecoder.buildSubGridPlan(
                meta = meta,
                lutBytes = lutBytes,
                lutBytesBaseOffset = lutBaseOffset,
                rowStart = window.rowStart,
                rowEndExclusive = window.rowEndExclusive,
                colStart = window.colStart,
                colEndExclusive = window.colEndExclusive
            ) ?: return null

            // 3. 対象チャンクの圧縮データのみ Range 取得（u と v が近接していれば 1 回、離れていれば最小限の 2 回に自動分割）
            val gapBetweenUv = max(plan.uRangeStart, plan.vRangeStart) - min(plan.uRangeEndExclusive, plan.vRangeEndExclusive)
            val decoded = if (gapBetweenUv <= MAX_COMBINED_GAP_BYTES && (plan.combinedEndExclusive - plan.combinedStart) <= 6 * 1024 * 1024L) {
                val (_, combinedBytes) = fetchRangeBytes(
                    url,
                    "bytes=${plan.combinedStart}-${plan.combinedEndExclusive - 1}",
                    15_000
                ) ?: return null
                OmSpatialFileDecoder.decodeSubGridWindDeciMs(
                    plan = plan,
                    uBytes = combinedBytes,
                    uBytesBaseOffset = plan.combinedStart,
                    vBytes = combinedBytes,
                    vBytesBaseOffset = plan.combinedStart
                )
            } else {
                val (_, uBytes) = fetchRangeBytes(
                    url,
                    "bytes=${plan.uRangeStart}-${plan.uRangeEndExclusive - 1}",
                    15_000
                ) ?: return null
                val (_, vBytes) = fetchRangeBytes(
                    url,
                    "bytes=${plan.vRangeStart}-${plan.vRangeEndExclusive - 1}",
                    15_000
                ) ?: return null
                OmSpatialFileDecoder.decodeSubGridWindDeciMs(
                    plan = plan,
                    uBytes = uBytes,
                    uBytesBaseOffset = plan.uRangeStart,
                    vBytes = vBytes,
                    vBytesBaseOffset = plan.vRangeStart
                )
            } ?: return null

            val slice = WindFieldSlice(uDeciMs = decoded.first, vDeciMs = decoded.second)
            synchronized(cacheLock) {
                spatialSliceCache[cacheKey] = slice
            }
            slice
        } catch (e: Exception) {
            Log.w(TAG, "fetchSpatialSlice(${window.model.id}, $url) failed: ${e.message}")
            null
        }
    }

    private fun parseContentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash + 1 >= header.length) return null
        return header.substring(slash + 1).trim().toLongOrNull()
    }

    internal fun parseOpenMeteoWindBatchJson(
        body: String,
        bounds: WindFieldBounds,
        rows: Int,
        cols: Int,
        nowEpochSec: Long
    ): WindFieldGrid? {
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
            val ts = timesArr.optLong(i, 0L)
            if (ts >= currentHourFloor) {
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

        val uPerHour = List(availableCount) { FloatArray(expectedPoints) }
        val vPerHour = List(availableCount) { FloatArray(expectedPoints) }
        val speedPerHour = List(availableCount) { FloatArray(expectedPoints) }

        for (p in 0 until expectedPoints) {
            val pointHourly = rootArray.optJSONObject(p)?.optJSONObject("hourly") ?: continue
            val spdArr = pointHourly.optJSONArray("wind_speed_10m") ?: continue
            val dirArr = pointHourly.optJSONArray("wind_direction_10m") ?: continue
            for (h in 0 until availableCount) {
                val srcIdx = startIdx + h
                val spd = spdArr.optDouble(srcIdx, 0.0).takeIf { it.isFinite() } ?: 0.0
                val dir = dirArr.optDouble(srcIdx, 0.0).takeIf { it.isFinite() } ?: 0.0
                val (u, v) = meteorologicalToVector(spd, dir)
                uPerHour[h][p] = u
                vPerHour[h][p] = v
                speedPerHour[h][p] = spd.toFloat()
            }
        }

        return WindFieldGrid(
            bounds = bounds,
            rows = rows,
            cols = cols,
            timestampsEpochSec = timestamps,
            uPerHour = uPerHour,
            vPerHour = vPerHour,
            speedPerHour = speedPerHour
        )
    }
}
