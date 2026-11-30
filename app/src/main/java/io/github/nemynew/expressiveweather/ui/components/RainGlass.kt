package io.github.nemynew.expressiveweather.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.nemynew.expressiveweather.R
import io.github.nemynew.expressiveweather.data.WeatherCondition
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun glassRainStrength(condition: WeatherCondition): Float = when (condition) {
    WeatherCondition.HEAVY_RAIN -> 0.95f
    WeatherCondition.THUNDERSTORM -> 1.40f
    WeatherCondition.RAIN -> 0.55f
    else -> 0f
}

/** Continuous stick/slip motion; velocity remains positive during the slow phase. */
internal fun glassTravel(seconds: Float, speed: Float, seed: Float): Float {
    val w1 = 1.25f
    val w2 = 2.50f
    val s1 = sin(seconds * w1 + seed) - sin(seed)
    val s2 = sin(seconds * w2 + seed * 1.7f) - sin(seed * 1.7f)
    return speed * (seconds + 0.54f * s1 + 0.08f * s2)
}

@Composable
internal fun rainGlassModifier(
    condition: WeatherCondition,
    isDark: Boolean,
    tiltState: io.github.nemynew.expressiveweather.ui.util.DeviceTiltState? = null,
    seconds: () -> Float
): Modifier {
    val strength = glassRainStrength(condition)
    if (strength <= 0f) return Modifier
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return refractingRainGlass(
            strength = strength,
            isDark = isDark,
            tiltState = tiltState,
            seconds = seconds
        )
    }
    return remember(strength, isDark, tiltState, seconds) {
        canvasRainGlass(strength, isDark, tiltState, seconds)
    }
}

/**
 * Android 13+ (API 33+): AGSL RuntimeShader による本物の光学屈折ガラス水滴。
 * 背景の雨雲・雨幕・雷光を物理レンズとして屈折させ、ゴミのように見える固定水滴を排除する。
 * シェーダー非対応 GPU 等では自動的に強化版 Canvas フォールバックへ退避。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun refractingRainGlass(
    strength: Float,
    isDark: Boolean,
    tiltState: io.github.nemynew.expressiveweather.ui.util.DeviceTiltState?,
    seconds: () -> Float
): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val shader = remember(context) {
        runCatching {
            val source = context.resources.openRawResource(R.raw.rain_window)
                .bufferedReader().use { it.readText() }
            RuntimeShader(source)
        }.onFailure {
            Log.w("RainGlass", "Using Canvas rain glass fallback: ${it.message}")
        }.getOrNull()
    }
    if (shader == null) {
        return remember(strength, isDark, tiltState, seconds) {
            canvasRainGlass(strength, isDark, tiltState, seconds)
        }
    }
    return Modifier.graphicsLayer {
        val safeW = size.width.coerceAtLeast(1f)
        val safeH = size.height.coerceAtLeast(1f)
        shader.setFloatUniform("resolution", safeW, safeH)
        shader.setFloatUniform("density", density.coerceAtLeast(1f))
        shader.setFloatUniform("time", seconds())
        shader.setFloatUniform("strength", strength)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "scene").asComposeRenderEffect()
        clip = true
    }
}

private data class WindowDrop(val x: Float, val y: Float, val radius: Float, val seed: Float)

/**
 * API 24–32 およびシェーダーフォールバック用：
 * 不自然な静止ゴミ水滴（暗い輪っかの固定粒）を撤廃し、
 * 淡く生まれて消える微細結露ハイライト＋自然にしたたる複数本の滑落水滴（ランナー）を描画する。
 */
internal fun canvasRainGlass(
    strength: Float,
    isDark: Boolean,
    tiltState: io.github.nemynew.expressiveweather.ui.util.DeviceTiltState? = null,
    seconds: () -> Float
): Modifier =
    Modifier.drawWithCache {
        val random = Random(4301)
        val unit = density
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)

        // 1. 儚く明滅する微細結露（暗い縁取りのない純粋な光粒・最大26個）
        val glintCount = ((w / unit) * (h / unit) / 7200f).toInt().coerceIn(12, 26)
        val glints = List(glintCount) {
            WindowDrop(
                random.nextFloat() * w,
                random.nextFloat() * h,
                (1.1f + random.nextFloat() * 1.8f) * unit,
                random.nextFloat() * 6.2832f
            )
        }

        // 2. したたる滑落水滴（ランナー）— 通常の雨でもしっかり存在感が出る 4〜9 本
        val runnerCount = (3 + (strength * 4.2f).roundToInt()).coerceIn(4, 9)
        val laneWidth = w / runnerCount
        val runners = List(runnerCount) { index ->
            val laneX = (index + 0.22f + random.nextFloat() * 0.56f) * laneWidth
            WindowDrop(
                laneX,
                random.nextFloat(),
                (2.6f + random.nextFloat() * 1.9f) * unit,
                random.nextFloat() * 6.2832f
            )
        }

        // 透明感のある涙滴ヘッド用レンズスプライト（暗い縁を抑え、上端スペキュラ＋下端コースティクスを際立たせる）
        val spriteSize = 64
        val runnerSprite = ImageBitmap(spriteSize, spriteSize).also { bmp ->
            val offCanvas = Canvas(bmp)
            val offScope = CanvasDrawScope()
            val half = spriteSize / 2f
            val lensBrush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.16f),
                0.55f to Color(0xFFB3E5FC).copy(alpha = 0.20f),
                0.86f to Color(0xFF0D2438).copy(alpha = if (isDark) 0.20f else 0.14f),
                1.0f to Color.Transparent,
                center = Offset(half, half),
                radius = half
            )
            offScope.draw(
                density = this,
                layoutDirection = layoutDirection,
                canvas = offCanvas,
                size = Size(spriteSize.toFloat(), spriteSize.toFloat())
            ) {
                drawCircle(lensBrush, radius = half, center = Offset(half, half))
                drawCircle(
                    Color.White.copy(alpha = 0.88f),
                    radius = half * 0.22f,
                    center = Offset(half - half * 0.26f, half - half * 0.30f)
                )
                drawCircle(
                    Color(0xFFE1F5FE).copy(alpha = 0.48f),
                    radius = half * 0.30f,
                    center = Offset(half + half * 0.14f, half + half * 0.34f)
                )
            }
        }

        val glintSprite = ImageBitmap(32, 32).also { bmp ->
            val offCanvas = Canvas(bmp)
            val offScope = CanvasDrawScope()
            val half = 16f
            val softBrush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.55f),
                0.45f to Color(0xFFD6EEFA).copy(alpha = 0.22f),
                1.0f to Color.Transparent,
                center = Offset(half, half),
                radius = half
            )
            offScope.draw(
                density = this,
                layoutDirection = layoutDirection,
                canvas = offCanvas,
                size = Size(32f, 32f)
            ) {
                drawCircle(softBrush, radius = half, center = Offset(half, half))
            }
        }

        val tailFadePath = Path()
        val tailBrightPath = Path()
        val trailSteps = 12
        val trailColorUpper = Color(0xFFB3DCF2)
        val trailColorBright = Color.White
        val travelTotal = h + 220f * unit
        val trailLengthPx = (88f + strength * 42f) * unit

        onDrawWithContent {
            drawContent()
            if (size.width <= 1f || size.height <= 1f) return@onDrawWithContent

            val time = seconds()
            val rawTiltX = tiltState?.tiltX ?: 0f
            val rawTiltY = tiltState?.tiltY ?: 0f
            val tiltX = if (rawTiltX.isFinite()) rawTiltX else 0f
            val tiltY = if (rawTiltY.isFinite()) rawTiltY else 0f

            // A. 生まれては消える淡い微細水滴ハイライト（静止ゴミ感をゼロに）
            glints.forEach { drop ->
                val life = 0.5f + 0.5f * sin(time * 0.38f + drop.seed)
                if (life > 0.35f) {
                    val alpha = ((life - 0.35f) / 0.65f) * (if (isDark) 0.42f else 0.50f)
                    val r = drop.radius * (0.65f + 0.35f * life)
                    val rx = r.roundToInt().coerceAtLeast(1)
                    val ry = (r * 1.15f).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = glintSprite,
                        dstOffset = IntOffset((drop.x + tiltX * 4f - rx).roundToInt(), (drop.y + tiltY * 2f - ry).roundToInt()),
                        dstSize = IntSize(rx * 2, ry * 2),
                        alpha = alpha.coerceIn(0f, 1f)
                    )
                }
            }

            // B. したたる滑落水滴（ランナー）と濡れた軌跡
            val slideSpeed = (20f + strength * 15f) * (1f - tiltY * 0.18f).coerceIn(0.6f, 1.8f) * unit
            val stretchY = 1.36f + kotlin.math.abs(tiltY) * 0.14f

            runners.forEach { drop ->
                val currentTravel = glassTravel(time, slideSpeed, drop.seed)
                val rawY = rainPhase(drop.y + currentTravel / travelTotal) * travelTotal - 75f * unit

                fun meanderX(yPos: Float): Float {
                    val microWander = sin((yPos / unit) * 0.022f + drop.seed * 19f) * 1.8f * unit +
                        sin((yPos / unit) * 0.052f + drop.seed * 37f) * 0.7f * unit
                    val gyroSlant = (yPos / h) * (tiltX * 42f * unit)
                    return drop.x + microWander + gyroSlant
                }

                val headX = meanderX(rawY)
                val headY = rawY

                val distFromCenterX = kotlin.math.abs(headX - w * 0.5f) / (w * 0.5f)
                val distFromCenterY = kotlin.math.abs(headY - h * 0.24f) / (h * 0.16f)
                val inCenterText = distFromCenterX < 0.58f && distFromCenterY < 1.0f
                val alphaMult = if (inCenterText) 0.52f else 0.96f

                tailBrightPath.reset()
                tailFadePath.reset()
                tailBrightPath.moveTo(headX, headY)

                val midSplit = trailSteps / 2
                for (step in 1..trailSteps) {
                    val stepFrac = step.toFloat() / trailSteps
                    val trailY = headY - stepFrac * trailLengthPx
                    val trailX = meanderX(trailY)
                    if (step <= midSplit) {
                        tailBrightPath.lineTo(trailX, trailY)
                        if (step == midSplit) {
                            tailFadePath.moveTo(trailX, trailY)
                        }
                    } else {
                        tailFadePath.lineTo(trailX, trailY)
                    }
                    if (step == 3 || step == 7) {
                        drawCircle(
                            Color.White.copy(alpha = (if (step == 3) 0.38f else 0.20f) * alphaMult),
                            drop.radius * (if (step == 3) 0.24f else 0.16f),
                            Offset(trailX, trailY)
                        )
                    }
                }

                drawPath(
                    path = tailFadePath,
                    color = trailColorUpper.copy(alpha = 0.09f * alphaMult),
                    style = Stroke(width = drop.radius * 0.44f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = tailBrightPath,
                    color = trailColorBright.copy(alpha = 0.22f * alphaMult),
                    style = Stroke(width = drop.radius * 0.48f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = tailBrightPath,
                    color = trailColorBright.copy(alpha = 0.42f * alphaMult),
                    style = Stroke(width = drop.radius * 0.16f, cap = StrokeCap.Round)
                )

                val rx = drop.radius.roundToInt().coerceAtLeast(1)
                val ry = (drop.radius * stretchY).roundToInt().coerceAtLeast(1)
                drawImage(
                    image = runnerSprite,
                    dstOffset = IntOffset((headX - rx).roundToInt(), (headY - ry).roundToInt()),
                    dstSize = IntSize(rx * 2, ry * 2),
                    alpha = alphaMult
                )
            }
        }
    }
