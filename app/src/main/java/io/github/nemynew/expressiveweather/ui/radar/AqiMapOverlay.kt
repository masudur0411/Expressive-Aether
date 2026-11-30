package io.github.nemynew.expressiveweather.ui.radar

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.nemynew.expressiveweather.data.AqiFieldGrid
import io.github.nemynew.expressiveweather.data.AqiFieldRepository
import io.github.nemynew.expressiveweather.data.WindFieldBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private data class RenderedAqiHeatmap(
    val bitmap: ImageBitmap,
    val bounds: WindFieldBounds
)

// 4x4 Bayer 組織的ディザ行列（0..15）：滑らかなグラデーションでの8bit等高線バンディングを抑制
private val BAYER_4X4 = intArrayOf(
    0, 8, 2, 10,
    12, 4, 14, 6,
    3, 11, 1, 9,
    15, 7, 13, 5
)

/**
 * 地図上に US AQI（総合値 0〜500、海上含む）ヒートマップを描画する透過オーバーレイ。
 * - 単調バイキュービック補間＋ビューポート適応高解像度レンダリング（拡大時・局所パッチ適用時は最大576px）
 *   ＋微小 Bayer ディザリングにより、バンディングのない滑らかなヒートマップを生成する。
 * - パン・ズーム時は直近の Bitmap を自身の地理範囲（Web Mercator 空間）のまま GPU 側で 60fps 追従投影する。
 * - タッチイベントを一切消費しないため、下の GoogleMap の操作を妨げない。
 */
@Composable
fun AqiMapOverlay(
    aqiField: AqiFieldGrid?,
    liveViewportState: State<WindFieldBounds?>,
    fallbackViewport: WindFieldBounds,
    hourIndex: Int,
    isMapMoving: Boolean,
    idleViewport: WindFieldBounds? = null,
    modifier: Modifier = Modifier
) {
    var renderedHeatmap by remember { mutableStateOf<RenderedAqiHeatmap?>(null) }

    LaunchedEffect(aqiField, hourIndex, idleViewport) {
        if (aqiField == null) {
            renderedHeatmap = null
            return@LaunchedEffect
        }
        val renderBounds = computeAdaptiveRenderBounds(
            gridBounds = aqiField.bounds,
            idleViewport = idleViewport
        )
        val hasActivePatch = aqiField.refinedPatch?.hourIndex == hourIndex
        val isZoomedDetail = hasActivePatch || renderBounds.latSpan <= 20.0
        val maxAxisPx = if (isZoomedDetail) 544 else 352
        val minAxisPx = if (isZoomedDetail) 256 else 200

        val mercSpan = (aqiLatToMercatorY(renderBounds.north) - aqiLatToMercatorY(renderBounds.south)).coerceAtLeast(1e-4)
        val lonRadSpan = Math.toRadians(renderBounds.lonSpan.coerceAtLeast(0.05))
        val aspect = (lonRadSpan / mercSpan).coerceIn(0.45, 2.2)
        val (targetW, targetH) = if (aspect >= 1.0) {
            val w = maxAxisPx
            val h = (maxAxisPx / aspect).roundToInt().coerceIn(minAxisPx, maxAxisPx)
            w to h
        } else {
            val h = maxAxisPx
            val w = (maxAxisPx * aspect).roundToInt().coerceIn(minAxisPx, maxAxisPx)
            w to h
        }

        val rendered = withContext(Dispatchers.Default) {
            renderAqiHeatmapBitmap(
                grid = aqiField,
                bounds = renderBounds,
                hourIndex = hourIndex,
                widthPx = targetW,
                heightPx = targetH
            )
        }
        renderedHeatmap = RenderedAqiHeatmap(bitmap = rendered, bounds = renderBounds)
    }

    val heatmapAlpha by animateFloatAsState(
        targetValue = if (aqiField == null) 0f else if (isMapMoving) 0.72f else 0.80f,
        animationSpec = tween(durationMillis = 180),
        label = "aqiHeatmapAlpha"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val viewport = liveViewportState.value ?: fallbackViewport
        val rendered = renderedHeatmap
        val bmp = rendered?.bitmap
        val bmpBounds = rendered?.bounds

        if (aqiField != null && bmp != null && bmpBounds != null && heatmapAlpha > 0.01f) {
            val bw = bmp.width
            val bh = bmp.height
            val gNorth = aqiLatToMercatorY(bmpBounds.north)
            val gSouth = aqiLatToMercatorY(bmpBounds.south)
            val gMercSpan = (gNorth - gSouth).coerceAtLeast(1e-6)

            val vNorth = aqiLatToMercatorY(viewport.north)
            val vSouth = aqiLatToMercatorY(viewport.south)
            val vMercSpan = (vNorth - vSouth).coerceAtLeast(1e-6)

            val ovNorth = min(vNorth, gNorth)
            val ovSouth = max(vSouth, gSouth)
            if (ovNorth > ovSouth + 1e-6) {
                val dstTop = ((vNorth - ovNorth) / vMercSpan * h).roundToInt()
                val dstBottom = ((vNorth - ovSouth) / vMercSpan * h).roundToInt()
                val srcTop = ((gNorth - ovNorth) / gMercSpan * bh).roundToInt().coerceIn(0, bh - 1)
                val srcBottom = ((gNorth - ovSouth) / gMercSpan * bh).roundToInt().coerceIn(srcTop + 1, bh)

                if (dstBottom > dstTop) {
                    val vSpan = viewport.lonSpan
                    val gSpan = bmpBounds.lonSpan
                    var baseDelta = bmpBounds.west - viewport.west
                    while (baseDelta < -360.0) baseDelta += 360.0
                    while (baseDelta >= 360.0) baseDelta -= 360.0

                    for (shift in -1..1) {
                        val segStart = baseDelta + shift * 360.0
                        val segEnd = segStart + gSpan
                        val ovStart = max(0.0, segStart)
                        val ovEnd = min(vSpan, segEnd)
                        if (ovEnd > ovStart + 1e-5) {
                            val dstLeft = ((ovStart / vSpan) * w).roundToInt()
                            val dstRight = ((ovEnd / vSpan) * w).roundToInt()
                            val srcLeft = (((ovStart - segStart) / gSpan) * bw).roundToInt().coerceIn(0, bw - 1)
                            val srcRight = (((ovEnd - segStart) / gSpan) * bw).roundToInt().coerceIn(srcLeft + 1, bw)
                            if (dstRight > dstLeft) {
                                drawImage(
                                    image = bmp,
                                    srcOffset = IntOffset(srcLeft, srcTop),
                                    srcSize = IntSize(srcRight - srcLeft, srcBottom - srcTop),
                                    dstOffset = IntOffset(dstLeft, dstTop),
                                    dstSize = IntSize(dstRight - dstLeft, dstBottom - dstTop),
                                    alpha = heatmapAlpha,
                                    filterQuality = FilterQuality.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 拡大表示中は画面範囲（+28% マージン）に絞って高密度レンダリングすることで、
 * 局所 3〜5km パッチのディテールを潰さずに GPU 追従性を維持する。
 */
private fun computeAdaptiveRenderBounds(
    gridBounds: WindFieldBounds,
    idleViewport: WindFieldBounds?
): WindFieldBounds {
    if (idleViewport == null) return gridBounds
    // 日付変更線跨ぎの場合は安全にグリッド全体を使用
    if (gridBounds.east < gridBounds.west || idleViewport.east < idleViewport.west) {
        return gridBounds
    }
    if (idleViewport.latSpan >= gridBounds.latSpan * 0.72 && idleViewport.lonSpan >= gridBounds.lonSpan * 0.72) {
        return gridBounds
    }
    val padLat = idleViewport.latSpan * 0.28
    val padLon = idleViewport.lonSpan * 0.28
    val s = max(gridBounds.south, idleViewport.south - padLat)
    val n = min(gridBounds.north, idleViewport.north + padLat)
    val w = max(gridBounds.west, idleViewport.west - padLon)
    val e = min(gridBounds.east, idleViewport.east + padLon)
    return if (n > s + 0.002 && e > w + 0.002) {
        WindFieldBounds(south = s, north = n, west = w, east = e)
    } else {
        gridBounds
    }
}

private fun aqiLatToMercatorY(latDeg: Double): Double {
    val clamped = latDeg.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return ln(tan(PI * 0.25 + rad * 0.5))
}

private fun aqiMercatorYToLat(mercY: Double): Double {
    return Math.toDegrees(atan(sinh(mercY))).coerceIn(-85.0511, 85.0511)
}

private fun renderAqiHeatmapBitmap(
    grid: AqiFieldGrid,
    bounds: WindFieldBounds,
    hourIndex: Int,
    widthPx: Int,
    heightPx: Int
): ImageBitmap {
    val pixels = IntArray(widthPx * heightPx)
    val lonSpan = bounds.lonSpan
    val mercNorth = aqiLatToMercatorY(bounds.north)
    val mercSouth = aqiLatToMercatorY(bounds.south)
    val mercSpan = mercNorth - mercSouth
    val invW = 1.0 / (widthPx - 1).coerceAtLeast(1)
    val invH = 1.0 / (heightPx - 1).coerceAtLeast(1)

    var p = 0
    for (row in 0 until heightPx) {
        val lat = aqiMercatorYToLat(mercNorth - row * invH * mercSpan)
        val bayerRowOffset = (row and 3) shl 2
        for (col in 0 until widthPx) {
            val lon = WindFieldBounds.normalizeLongitude(bounds.west + col * invW * lonSpan)
            val rawAqi = grid.sampleAqi(hourIndex, lat, lon)
            // 微小な Bayer ディザ（±1.2 AQI）で色境界の段差を解消
            val bayerOffset = ((BAYER_4X4[bayerRowOffset + (col and 3)] / 15f) - 0.5f) * 2.4f
            val aqi = (rawAqi + bayerOffset).coerceIn(0f, 500f)
            // 地図の地名・海岸線を視認しやすくしつつ、高AQIエリアほど濃く鮮やかに発色
            val alpha = when {
                aqi <= 50f -> (126f + (aqi / 50f) * 24f)
                aqi <= 150f -> (150f + ((aqi - 50f) / 100f) * 34f)
                else -> (184f + ((aqi - 150f) / 350f).coerceIn(0f, 1f) * 36f)
            }.roundToInt().coerceIn(120, 220)
            pixels[p++] = AqiFieldRepository.aqiToArgb(aqi, alpha = alpha)
        }
    }

    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
    return bmp.asImageBitmap()
}
