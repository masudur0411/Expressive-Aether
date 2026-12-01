package com.expressiveaether.app.ui.components

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.expressiveaether.app.data.WeatherCondition
import com.expressiveaether.app.theme.WeatherAtmosphereTheme
import com.expressiveaether.app.ui.haptics.ExpressiveHapticPattern
import com.expressiveaether.app.ui.haptics.LocalExpressiveHaptics
import com.expressiveaether.app.ui.util.DeviceTiltState
import com.expressiveaether.app.ui.util.LocalDeviceTiltState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal val WeatherCondition.hasRainAtmosphere: Boolean
    get() = this == WeatherCondition.RAIN || this == WeatherCondition.HEAVY_RAIN ||
        this == WeatherCondition.THUNDERSTORM

internal data class RainStyle(val dropCount: Int, val speed: Float, val slant: Float)

internal fun rainStyle(condition: WeatherCondition): RainStyle = when (condition) {
    WeatherCondition.HEAVY_RAIN -> RainStyle(dropCount = 195, speed = 1.48f, slant = 0.17f)
    WeatherCondition.THUNDERSTORM -> RainStyle(dropCount = 240, speed = 1.82f, slant = 0.25f)
    else -> RainStyle(dropCount = 140, speed = 1.05f, slant = 0.09f)
}

/**
 * 実際の風速（km/h）と降水強度（mm/h）に応じて雨粒密度・落下速度・自然風斜角を動的調整する。
 */
internal fun effectiveRainStyle(
    condition: WeatherCondition,
    windSpeedKmH: Double = 0.0,
    precipitationMm: Double = 0.0
): RainStyle {
    val base = rainStyle(condition)
    val safeWind = if (windSpeedKmH.isFinite()) windSpeedKmH.coerceIn(0.0, 90.0) else 0.0
    val safePrecip = if (precipitationMm.isFinite()) precipitationMm.coerceIn(0.0, 40.0) else 0.0

    // 強風ほど雨脚が斜めに吹き込み、落下速度も増す
    val windSlantBoost = ((safeWind / 45.0).toFloat() * 0.28f).coerceIn(0f, 0.34f)
    val windSpeedBoost = (1f + (safeWind / 60.0).toFloat() * 0.22f).coerceIn(1f, 1.28f)

    // 降水量（mm/h）が大きいほど本降り感を強める（0.0 のときは基本値を維持）
    val precipScale = when {
        safePrecip <= 0.01 -> 1.0f
        safePrecip < 1.0 -> 0.88f + (safePrecip.toFloat() * 0.12f)
        else -> (1.0f + ((safePrecip - 1.0) / 14.0).toFloat() * 0.30f).coerceAtMost(1.30f)
    }

    return RainStyle(
        dropCount = (base.dropCount * precipScale).roundToInt().coerceIn(96, 260),
        speed = base.speed * windSpeedBoost * (0.94f + precipScale * 0.06f),
        slant = (base.slant + windSlantBoost).coerceIn(0.06f, 0.62f)
    )
}

// Positive wrapping also works for wind-driven particles beyond the left edge.
internal fun rainPhase(value: Float): Float = value - kotlin.math.floor(value)

private data class RainParticle(
    val x: Float,
    val phase: Float,
    val depth: Float, // 0.0 (遠景) .. 1.0 (近景大粒)
    val speed: Float,
    val lengthJitter: Float
)

/** tone 0 = lit top sheet, 1 = body grey, 2 = dark belly / hanging chunk. */
internal data class StratusPuff(
    val phase: Float,      // horizontal position, wraps across both screen edges
    val yFrac: Float,      // vertical center as a fraction of the deck height
    val radiusFrac: Float, // radius as a fraction of the screen width
    val squash: Float,     // vertical squash: flat, sheet-like masses
    val tone: Int
)

internal data class StratusLayer(
    val puffs: List<StratusPuff>,
    val drift: Float,      // widths per second; slow parallax scroll
    val bob: Float,        // vertical sway amplitude as a fraction of height
    val bobSpeed: Float,
    val alpha: Float
)

internal data class Wisp(val phase: Float, val yFrac: Float, val widthFrac: Float, val alpha: Float)

/** Fraction of the screen height hidden by the cloud deck; heavier rain sits lower. */
internal fun stratusCoverage(condition: WeatherCondition): Float = when (condition) {
    WeatherCondition.THUNDERSTORM -> 0.68f
    WeatherCondition.HEAVY_RAIN -> 0.58f
    else -> 0.50f
}

/**
 * Layered nimbostratus deck: broad soft masses with darker rain-loaded bellies
 * and a ragged, hanging underside — sculpted with top silver-lining and shadowed base.
 * Deterministic from a fixed seed, so layout is stable across recomposition.
 */
internal fun stratusLayers(condition: WeatherCondition): List<StratusLayer> {
    val storm = condition == WeatherCondition.THUNDERSTORM
    val random = Random(20260917)
    fun puffs(
        count: Int, yMin: Float, yMax: Float, rMin: Float, rMax: Float,
        squashMin: Float, squashMax: Float, litChance: Float, bellyChance: Float
    ): List<StratusPuff> = List(count) { i ->
        val tone = when {
            random.nextFloat() < litChance -> 0
            random.nextFloat() < bellyChance -> 2
            else -> 1
        }
        StratusPuff(
            phase = (i + random.nextFloat()) / count,
            yFrac = yMin + random.nextFloat() * (yMax - yMin),
            radiusFrac = rMin + random.nextFloat() * (rMax - rMin),
            squash = squashMin + random.nextFloat() * (squashMax - squashMin),
            tone = tone
        )
    }
    val back = StratusLayer(
        puffs(if (storm) 10 else 9, -0.18f, 0.28f, 0.26f, 0.38f, 0.30f, 0.44f, 0.58f, 0.04f),
        drift = 0.007f, bob = 0.010f, bobSpeed = 0.045f, alpha = 0.62f
    )
    val mid = StratusLayer(
        puffs(if (storm) 13 else 12, 0.10f, 0.62f, 0.20f, 0.30f, 0.34f, 0.50f, 0.22f, 0.34f),
        drift = 0.012f, bob = 0.014f, bobSpeed = 0.060f, alpha = 0.82f
    )
    val stormShelf = if (storm) listOf(
        StratusLayer(
            puffs(8, 0.30f, 0.80f, 0.18f, 0.28f, 0.30f, 0.45f, 0.00f, 0.85f),
            drift = 0.015f, bob = 0.012f, bobSpeed = 0.070f, alpha = 0.88f
        )
    ) else emptyList()
    val front = StratusLayer(
        puffs(if (storm) 13 else 12, 0.46f, 0.90f, 0.17f, 0.26f, 0.34f, 0.52f, 0.06f, 0.68f) +
            puffs(if (storm) 6 else 4, 0.88f, 1.18f, 0.12f, 0.20f, 0.20f, 0.30f, 0.00f, 0.90f),
        drift = 0.020f, bob = 0.016f, bobSpeed = 0.075f, alpha = 0.90f
    )
    return listOf(back, mid) + stormShelf + listOf(front)
}

/** Thin lit streaks combed along the sheet — the visible silver grain of the cloud deck. */
internal fun stratusWisps(condition: WeatherCondition): List<Wisp> {
    val random = Random(771)
    val count = if (condition == WeatherCondition.THUNDERSTORM) 9 else 7
    return List(count) {
        Wisp(
            phase = random.nextFloat(),
            yFrac = 0.05f + random.nextFloat() * 0.64f,
            widthFrac = 0.30f + random.nextFloat() * 0.30f,
            alpha = 0.07f + random.nextFloat() * 0.08f
        )
    }
}

/** Multi-scale, continuous underside; no repeated circular scallops. */
internal fun stratusEdge(x: Float): Float = 0.94f +
    0.035f * sin(x * 9.3f + 0.7f) + 0.022f * sin(x * 23.1f) +
    0.012f * sin(x * 57.7f + 1.4f) + 0.006f * sin(x * 113.3f)

/** Cached irregular contours, feathered by nested low-opacity fills when drawn. */
private fun stratusPatch(phase: Float): Path = Path().apply {
    repeat(65) { i ->
        val angle = i / 64f * (2f * PI.toFloat())
        val radius = 0.80f + 0.09f * sin(angle * 3f + phase * 17f) +
            0.06f * cos(angle * 7f + phase * 31f) + 0.035f * sin(angle * 13f)
        val x = cos(angle) * radius
        val y = sin(angle) * radius
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** リアルなジグザグと複数の分岐（サブブランチ）を持つ稲妻パスを生成 */
internal fun buildLightningPath(
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float,
    seed: Int,
    jitterScalePx: Float = 36f
): Path {
    val path = Path()
    val branchPaths = mutableListOf<Path>()
    path.moveTo(startX, startY)

    val random = Random(seed)
    val segments = 22
    val deltaX = (endX - startX) / segments
    val deltaY = (endY - startY) / segments
    val isHorizontal = kotlin.math.abs(endX - startX) > kotlin.math.abs(endY - startY) * 1.4f

    for (i in 1..segments) {
        val targetX = startX + deltaX * i
        val targetY = startY + deltaY * i
        val perpJitter = (random.nextFloat() - 0.5f) * jitterScalePx
        val axisJitter = (random.nextFloat() - 0.5f) * (jitterScalePx * 0.34f)
        val nextX = targetX + if (isHorizontal) axisJitter else perpJitter
        val nextY = targetY + if (isHorizontal) perpJitter else axisJitter

        path.lineTo(nextX, nextY)

        if (random.nextFloat() < 0.34f && i in 2..(segments - 3)) {
            var branchX = nextX
            var branchY = nextY
            val branchSign = if (random.nextBoolean()) 1f else -1f
            val branchSteps = 5 + random.nextInt(4)
            val branchStepLen = jitterScalePx * 0.52f

            val branchPath = Path()
            branchPath.moveTo(branchX, branchY)
            for (b in 1..branchSteps) {
                branchX += if (isHorizontal) {
                    (random.nextFloat() * 0.6f + 0.4f) * branchStepLen * kotlin.math.sign(deltaX).let { if (it == 0f) 1f else it }
                } else {
                    branchSign * (0.4f + random.nextFloat() * 0.65f) * branchStepLen
                }
                branchY += if (isHorizontal) {
                    (0.35f + random.nextFloat() * 0.65f) * branchStepLen
                } else {
                    (0.35f + random.nextFloat() * 0.55f) * branchStepLen
                }
                branchPath.lineTo(branchX, branchY)
            }
            branchPaths.add(branchPath)
        }
    }
    // 主幹を描き終えてからブランチを結合し、前枝先端から次の主幹頂点への誤接続を防止
    branchPaths.forEach { path.addPath(it) }
    return path
}

/**
 * 立体雨雲デッキ・斜め雨幕（レインシャフト）・4層被写界深度降雨・湿潤ミスト・光学屈折ガラス水滴を統合した
 * 次世代リアル雨背景レンダラー。
 */
@Composable
internal fun RainAtmosphere(
    condition: WeatherCondition,
    isDark: Boolean,
    atmosphere: WeatherAtmosphereTheme? = null,
    tiltState: com.expressiveaether.app.ui.util.DeviceTiltState? = null,
    windSpeedKmH: Double = 0.0,
    precipitationMm: Double = 0.0,
    scrollInProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    val style = remember(condition, windSpeedKmH.roundToInt(), (precipitationMm * 2.0).roundToInt()) {
        effectiveRainStyle(condition, windSpeedKmH, precipitationMm)
    }
    val drops = remember(style.dropCount) {
        val random = Random(917)
        List(style.dropCount) { index ->
            // 遠景 (0.0) 35% / 中景 (0.45) 45% / 近景大粒ボケ (0.9..1.0) 20% の被写界深度分布
            val depth = when (index % 10) {
                0, 1, 2, 3 -> 0.05f + random.nextFloat() * 0.18f
                4, 5, 6, 7 -> 0.44f + random.nextFloat() * 0.24f
                else -> 0.84f + random.nextFloat() * 0.16f
            }
            RainParticle(
                x = random.nextFloat(),
                phase = random.nextFloat(),
                depth = depth,
                speed = 0.82f + random.nextFloat() * 0.42f,
                lengthJitter = 0.80f + random.nextFloat() * 0.45f
            )
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val expressHaptics = LocalExpressiveHaptics.current
    val secondsState = remember { mutableFloatStateOf(0f) }
    // Lag fix: freeze the rain animation clock while the list scrolls.
    val scrollingNow = rememberUpdatedState(scrollInProgress)
    LaunchedEffect(lifecycle, condition, expressHaptics) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Disabled system animations leave a composed, static rain scene.
            val motionScale = Settings.Global.getFloat(
                context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            )
            if (motionScale > 0f) {
                var lastFrame = 0L
                var lastCycleIndex = -1
                var strike1Fired = false
                var strike3Fired = false
                while (true) {
                    withFrameNanos { now ->
                        if (lastFrame != 0L && !scrollingNow.value) {
                            secondsState.floatValue += (((now - lastFrame) / 1_000_000_000f) / motionScale)
                                .coerceAtMost(0.05f)

                            if (condition == WeatherCondition.THUNDERSTORM &&
                                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                            ) {
                                val t = secondsState.floatValue
                                val cycleIndex = (t / 9.2f).toInt()
                                val epoch = t % 9.2f
                                if (cycleIndex != lastCycleIndex) {
                                    lastCycleIndex = cycleIndex
                                    strike1Fired = false
                                    strike3Fired = false
                                }
                                if (epoch >= 2.10f && !strike1Fired) {
                                    strike1Fired = true
                                    expressHaptics.play(ExpressiveHapticPattern.WEATHER_THUNDER_RUMBLE)
                                }
                                if (epoch >= 7.40f && !strike3Fired) {
                                    strike3Fired = true
                                    expressHaptics.play(ExpressiveHapticPattern.WEATHER_THUNDER_RUMBLE)
                                }
                            }
                        }
                        lastFrame = now
                    }
                }
            }
        }
    }

    val secondsProvider = remember { { secondsState.floatValue } }
    val glass = rainGlassModifier(condition, isDark, tiltState, secondsProvider)
    val themeTopSky = atmosphere?.topSkyColor
    val themeMidSky = atmosphere?.midSkyColor
    val themeBottomSky = atmosphere?.midSkyColor?.let { lerp(it, Color(0xFF0A1624), 0.45f) }

    key(condition, isDark, themeTopSky) {
        Box(modifier.fillMaxSize().clipToBounds().then(glass).drawWithCache {
            val w = size.width
            val h = size.height
            val safeW = w.coerceAtLeast(1f)
            val safeH = h.coerceAtLeast(1f)
            val isWideTablet = safeW > safeH * 1.15f
            val storm = condition == WeatherCondition.THUNDERSTORM
            val heavy = condition == WeatherCondition.HEAVY_RAIN

            // 澄んだ深みのある雨空パレット（くすんだ泥グレーを解消＋現在のテーマ空色とも調和）
            val baseTop = when {
                isDark && storm -> Color(0xFF0A1022)
                isDark -> Color(0xFF0A192A)
                storm -> Color(0xFF1B2B44)
                heavy -> Color(0xFF233E58)
                else -> Color(0xFF2E5270)
            }
            val baseMid = when {
                isDark && storm -> Color(0xFF141E36)
                isDark -> Color(0xFF13293F)
                storm -> Color(0xFF2B3F5E)
                heavy -> Color(0xFF345672)
                else -> Color(0xFF436B8A)
            }
            val baseBottom = when {
                isDark && storm -> Color(0xFF060A16)
                isDark -> Color(0xFF07121E)
                storm -> Color(0xFF121E33)
                heavy -> Color(0xFF19324A)
                else -> Color(0xFF21405A)
            }
            val top = if (themeTopSky != null) lerp(baseTop, themeTopSky, 0.24f) else baseTop
            val middle = if (themeMidSky != null) lerp(baseMid, themeMidSky, 0.22f) else baseMid
            val bottom = if (themeBottomSky != null) lerp(baseBottom, themeBottomSky, 0.24f) else baseBottom
            val sky = Brush.verticalGradient(
                0.0f to top,
                0.48f to middle,
                1.0f to bottom
            )

            // 雲の切れ間から差す柔らかな散乱光（上空の奥行きと銀色の空気感を演出）
            val skyBreakColor = when {
                isDark && storm -> Color(0xFF5C6BC0)
                isDark -> Color(0xFF5FA3D0)
                storm -> Color(0xFF8FA8C8)
                else -> Color(0xFFB7D6EC)
            }
            val skyBreakBrush = Brush.radialGradient(
                0.0f to skyBreakColor.copy(alpha = if (isDark) 0.22f else 0.34f),
                0.5f to skyBreakColor.copy(alpha = if (isDark) 0.09f else 0.14f),
                1.0f to Color.Transparent,
                center = Offset.Zero,
                radius = (safeW * 0.92f).coerceAtLeast(1f)
            )

            // 画面下部のしっとりした雨霧・地表面の湿潤ミスト
            val mistColor = if (isDark) Color(0xFF6B93B5) else Color(0xFFC0D9EA)
            val groundMistBrush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.45f to mistColor.copy(alpha = if (isDark) 0.07f else 0.14f),
                1.0f to mistColor.copy(alpha = if (isDark) 0.15f else 0.25f),
                startY = safeH * 0.68f,
                endY = safeH
            )
            val deckH = (safeH * stratusCoverage(condition)).coerceAtLeast(1f)

            // 立体感・コントラストのあるボリュメトリック雨雲パレット（上端シルバーライニング＋厚い雨雲底）
            val lit = when {
                isDark && storm -> Color(0xFF475674)
                isDark -> Color(0xFF4C657D)
                storm -> Color(0xFF6D8099)
                heavy -> Color(0xFF7B93A8)
                else -> Color(0xFF93ADC2)
            }
            val body = when {
                isDark && storm -> Color(0xFF28334C)
                isDark -> Color(0xFF2B4157)
                storm -> Color(0xFF41546D)
                heavy -> Color(0xFF4E6880)
                else -> Color(0xFF5D7A92)
            }
            val belly = when {
                isDark && storm -> Color(0xFF141B2D)
                isDark -> Color(0xFF152536)
                storm -> Color(0xFF223044)
                heavy -> Color(0xFF2A3F54)
                else -> Color(0xFF334C62)
            }
            val tones = listOf(lit, body, belly)

            // デッキ下端の横一直線境目をなくし、下に向かって霧に溶け込むソフトグラデーションシート
            val sheet = Brush.verticalGradient(
                0.0f to lit.copy(alpha = 0.82f),
                0.45f to body.copy(alpha = 0.68f),
                0.78f to belly.copy(alpha = 0.36f),
                1.0f to Color.Transparent,
                startY = 0f,
                endY = deckH * 1.05f
            )

            // デッキ下端をオフスクリーンへ事前ベイク
            val deckCacheScale = (720f / (safeW * 1.4f)).coerceAtMost(0.48f).coerceAtLeast(0.20f)
            val deckBmpW = (safeW * 1.4f * deckCacheScale).roundToInt().coerceAtLeast(32)
            val deckBmpH = (deckH * 1.25f * deckCacheScale).roundToInt().coerceAtLeast(32)
            val bakedDeckBitmap = ImageBitmap(deckBmpW, deckBmpH)
            run {
                val offCanvas = Canvas(bakedDeckBitmap)
                val offScope = CanvasDrawScope()
                val rawDeckPaths = List(6) { feather ->
                    Path().apply {
                        moveTo(-w * 0.2f, -h * 0.1f)
                        lineTo(w * 1.2f, -h * 0.1f)
                        for (i in 168 downTo 0) {
                            val x = -0.2f + i / 120f
                            lineTo(x * w, deckH * (stratusEdge(x) + feather * 0.008f))
                        }
                        close()
                    }
                }
                offScope.draw(
                    density = this,
                    layoutDirection = layoutDirection,
                    canvas = offCanvas,
                    size = Size(deckBmpW.toFloat(), deckBmpH.toFloat())
                ) {
                    withTransform({
                        scale(deckCacheScale, deckCacheScale, Offset.Zero)
                        translate(w * 0.2f, h * 0.1f)
                    }) {
                        rawDeckPaths.asReversed().forEach { drawPath(it, sheet, alpha = 0.28f) }
                    }
                }
            }
            val deckDstW = (safeW * 1.4f).roundToInt().coerceAtLeast(1)
            val deckDstH = (deckH * 1.25f).roundToInt().coerceAtLeast(1)

            // 高精細（192×192）マルチローブ・ボリュメトリック雲パフスプライト
            // 単一楕円の硬い輪郭（UFO感）を完全に排除し、複数ガウスローブを重ねて本物の層積雲の柔らかさを再現
            val layers = stratusLayers(condition)
            val puffVariants = 4
            val puffSpriteSize = 192
            val puffSpritesByTone = List(tones.size) { toneIdx ->
                val toneColor = tones[toneIdx]
                val rimHighlight = lerp(toneColor, Color(0xFFE6F3FF), if (toneIdx == 0) 0.45f else 0.22f)
                val baseShadow = lerp(toneColor, Color(0xFF0E1D2E), if (toneIdx == 2) 0.36f else 0.18f)
                List(puffVariants) { variantIdx ->
                    val bmp = ImageBitmap(puffSpriteSize, puffSpriteSize)
                    val offCanvas = Canvas(bmp)
                    val offScope = CanvasDrawScope()
                    val half = puffSpriteSize / 2f
                    val rng = Random(toneIdx * 101 + variantIdx * 37 + 19)

                    offScope.draw(
                        density = this,
                        layoutDirection = layoutDirection,
                        canvas = offCanvas,
                        size = Size(puffSpriteSize.toFloat(), puffSpriteSize.toFloat())
                    ) {
                        // 1. 中心の柔らかいベース雲体（スプライト端で必ず alpha = 0 に収束）
                        val coreBrush = Brush.radialGradient(
                            0.00f to toneColor.copy(alpha = 0.40f),
                            0.42f to toneColor.copy(alpha = 0.26f),
                            0.76f to toneColor.copy(alpha = 0.08f),
                            1.00f to Color.Transparent,
                            center = Offset(half, half),
                            radius = half * 0.94f
                        )
                        drawCircle(brush = coreBrush, radius = half * 0.94f, center = Offset(half, half))

                        // 2. 不規則に重なる 7 つの雲塊サブローブ（上側は明るく、下側は湿った雨雲底の陰影）
                        for (lobe in 0 until 7) {
                            val angle = (lobe / 7f) * 2f * PI.toFloat() + rng.nextFloat() * 0.55f
                            val dist = half * (0.14f + rng.nextFloat() * 0.24f)
                            val cx = half + cos(angle) * dist * 1.15f
                            val cy = half + sin(angle) * dist * 0.72f
                            val maxSafeR = (half * 0.94f - kotlin.math.hypot(cx - half, cy - half)).coerceAtLeast(half * 0.24f)
                            val lobeR = (half * (0.36f + rng.nextFloat() * 0.22f)).coerceAtMost(maxSafeR)
                            val lobeColor = when {
                                cy < half - half * 0.06f -> rimHighlight
                                cy > half + half * 0.08f -> baseShadow
                                else -> toneColor
                            }
                            val peakAlpha = when {
                                cy < half - half * 0.06f -> 0.28f
                                cy > half + half * 0.08f -> 0.24f
                                else -> 0.26f
                            }
                            val lobeBrush = Brush.radialGradient(
                                0.00f to lobeColor.copy(alpha = peakAlpha),
                                0.45f to lobeColor.copy(alpha = peakAlpha * 0.52f),
                                0.80f to lobeColor.copy(alpha = peakAlpha * 0.14f),
                                1.00f to Color.Transparent,
                                center = Offset(cx, cy),
                                radius = lobeR
                            )
                            drawCircle(brush = lobeBrush, radius = lobeR, center = Offset(cx, cy))
                        }
                    }
                    bmp
                }
            }

            val wisps = stratusWisps(condition)
            val wispBmpW = 160
            val wispBmpH = 40
            val bakedWispSprite = ImageBitmap(wispBmpW, wispBmpH).also { bmp ->
                val offCanvas = Canvas(bmp)
                val offScope = CanvasDrawScope()
                val wispLight = lerp(lit, Color.White, if (isDark) 0.22f else 0.36f)
                offScope.draw(
                    density = this,
                    layoutDirection = layoutDirection,
                    canvas = offCanvas,
                    size = Size(wispBmpW.toFloat(), wispBmpH.toFloat())
                ) {
                    withTransform({
                        translate(wispBmpW / 2f, wispBmpH / 2f)
                        scale(1f, (wispBmpH.toFloat() / wispBmpW.toFloat()), Offset.Zero)
                    }) {
                        val wispR = wispBmpW * 0.46f
                        val wispBrush = Brush.radialGradient(
                            0.00f to wispLight.copy(alpha = 0.44f),
                            0.45f to wispLight.copy(alpha = 0.22f),
                            0.80f to wispLight.copy(alpha = 0.06f),
                            1.00f to Color.Transparent,
                            center = Offset.Zero,
                            radius = wispR
                        )
                        drawCircle(brush = wispBrush, radius = wispR, center = Offset.Zero)
                    }
                }
            }

            val margin = w * 0.65f
            val span = w + margin * 2f
            val vignette = Brush.horizontalGradient(listOf(
                Color(0xFF081624).copy(alpha = if (isDark) 0.24f else 0.16f),
                Color.Transparent,
                Color(0xFF081624).copy(alpha = if (isDark) 0.22f else 0.14f)
            ))
            val topGlassSheen = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = if (isDark) 0.05f else 0.10f),
                1.0f to Color.Transparent,
                startY = 0f,
                endY = safeH * 0.14f
            )

            // 3層（遠景細雨・中景主雨筋・近景高速水滴）— 白っぽさを抑えた澄んだ透明感のアクアスレート雨色
            val rainColorFar = if (isDark) Color(0xFF9AC5E3).copy(alpha = 0.18f) else Color(0xFFBDDDF2).copy(alpha = 0.24f)
            val rainColorMid = if (isDark) Color(0xFFB5D8F0).copy(alpha = 0.32f) else Color(0xFFD2ECFC).copy(alpha = 0.40f)
            val rainColorNear = if (isDark) Color(0xFFCCE6F8).copy(alpha = 0.38f) else Color(0xFFE3F4FF).copy(alpha = 0.46f)

            // タブレット横長時は中央のカード群で隠れない左右サイド空域＋上部雲間に落雷・幕電を配置
            val boltJitterPx = (safeW.coerceAtMost(safeH) * 0.042f).coerceAtLeast(16.dp.toPx())
            val bolt1Center = if (isWideTablet) Offset(w * 0.89f, deckH * 0.16f) else Offset(w * 0.72f, deckH * 0.25f)
            val bolt1Path = if (storm) buildLightningPath(
                startX = bolt1Center.x,
                startY = bolt1Center.y,
                endX = if (isWideTablet) w * 0.82f else w * 0.62f,
                endY = if (isWideTablet) h * 0.86f else h * 0.82f,
                seed = 771,
                jitterScalePx = boltJitterPx
            ) else null
            val bolt2AnvilPath = if (storm) buildLightningPath(
                startX = w * 0.18f,
                startY = deckH * 0.24f,
                endX = w * 0.84f,
                endY = deckH * 0.30f,
                seed = 853,
                jitterScalePx = boltJitterPx * 0.9f
            ) else null
            val bolt3Center = if (isWideTablet) Offset(w * 0.13f, deckH * 0.18f) else Offset(w * 0.36f, deckH * 0.20f)
            val bolt3Path = if (storm) buildLightningPath(
                startX = bolt3Center.x,
                startY = bolt3Center.y,
                endX = if (isWideTablet) w * 0.20f else w * 0.24f,
                endY = if (isWideTablet) h * 0.82f else h * 0.76f,
                seed = 993,
                jitterScalePx = boltJitterPx
            ) else null

            val flash1Brush = Brush.radialGradient(
                listOf(Color(0xFFEDE7F6).copy(alpha = 0.68f), Color.Transparent),
                center = bolt1Center,
                radius = (safeW * 0.58f).coerceAtLeast(1f)
            )
            val flash2Center = if (isWideTablet) Offset(w * 0.50f, deckH * 0.22f) else Offset(w * 0.42f, deckH * 0.40f)
            val flash2Brush = Brush.radialGradient(
                listOf(Color(0xFFD1C4E9).copy(alpha = 0.55f), Color.Transparent),
                center = flash2Center,
                radius = (safeW * 0.74f).coerceAtLeast(1f)
            )
            val flash3Brush = Brush.radialGradient(
                listOf(Color(0xFFEDE7F6).copy(alpha = 0.62f), Color.Transparent),
                center = bolt3Center,
                radius = (safeW * 0.52f).coerceAtLeast(1f)
            )

            val dropTravelPx = h + 110.dp.toPx()
            val dropTopOffsetPx = 55.dp.toPx()
            val dropLenBasePx = 18.dp.toPx()
            val dropLenDepthPx = 42.dp.toPx()
            val dropStrokeBasePx = 0.45.dp.toPx()
            val dropStrokeDepthPx = 0.78.dp.toPx()
            val auraStroke1 = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            val plasmaStroke1 = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            val coreStroke1 = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val auraStroke3 = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val plasmaStroke3 = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            val coreStroke3 = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)

            onDrawBehind {
                if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                val time = secondsState.floatValue
                val rawTiltX = tiltState?.tiltX ?: 0f
                val rawTiltY = tiltState?.tiltY ?: 0f
                val tiltX = if (rawTiltX.isFinite()) rawTiltX else 0f
                val tiltY = if (rawTiltY.isFinite()) rawTiltY else 0f

                // 1. 澄んだ深みのある雨空グラデーション
                drawRect(sky)

                // 2. 上空の散乱光（雲の切れ間からの銀色の明かり）
                withTransform({ translate(w * 0.78f + tiltX * 20f, deckH * 0.24f + tiltY * 10f) }) {
                    scale(1.35f, 0.75f, Offset.Zero) {
                        drawCircle(skyBreakBrush, w * 0.78f, Offset.Zero, alpha = 0.72f)
                    }
                }

                // 3. 降雨斜角の算出（遠景の台形雨幕帯は廃止してすっきりした雨空を維持）
                val dynamicSlant = (style.slant - tiltX * 0.72f).coerceIn(-1.25f, 1.25f)

                // 4. 高精細ボリュメトリック雨雲デッキ（多層パララックス）
                drawImage(
                    image = bakedDeckBitmap,
                    dstOffset = IntOffset(
                        (-w * 0.2f + sin(time * 0.035f) * w * 0.04f + tiltX * 14f).roundToInt(),
                        (-h * 0.1f + tiltY * 8f).roundToInt()
                    ),
                    dstSize = IntSize(deckDstW, deckDstH)
                )
                layers.forEachIndexed { layerIndex, layer ->
                    val depthFactorX = (layerIndex + 1) * 24f
                    val depthFactorY = (layerIndex + 1) * 12f
                    val spritesForTone = puffSpritesByTone
                    layer.puffs.forEachIndexed { puffIndex, puff ->
                        val x = rainPhase(puff.phase + time * layer.drift) * span - margin + tiltX * depthFactorX
                        val y = deckH * puff.yFrac +
                            sin(time * layer.bobSpeed + puff.phase * 6.2832f) * h * layer.bob + tiltY * depthFactorY
                        val rx = (puff.radiusFrac * w).roundToInt().coerceAtLeast(1)
                        val ry = (puff.radiusFrac * w * puff.squash).roundToInt().coerceAtLeast(1)
                        drawImage(
                            image = spritesForTone[puff.tone][(layerIndex + puffIndex) % puffVariants],
                            dstOffset = IntOffset((x - rx).roundToInt(), (y - ry).roundToInt()),
                            dstSize = IntSize(rx * 2, ry * 2),
                            alpha = layer.alpha
                        )
                    }
                }
                wisps.forEach { wisp ->
                    val x = rainPhase(wisp.phase + time * 0.022f) * span - margin + tiltX * 18f
                    val y = deckH * wisp.yFrac + tiltY * 8f
                    val rx = (wisp.widthFrac * w).roundToInt().coerceAtLeast(1)
                    val ry = (deckH * 0.055f).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = bakedWispSprite,
                        dstOffset = IntOffset((x - rx).roundToInt(), (y - ry).roundToInt()),
                        dstSize = IntSize(rx * 2, ry * 2),
                        alpha = (wisp.alpha * 2.6f).coerceAtMost(1f)
                    )
                }

                // 5. 雷雨フラッシュ & 落雷・雲間放電
                var lightningFlashAlpha = 0f
                if (storm) {
                    drawRect(Color(0xFF15132D).copy(alpha = 0.14f))

                    val epoch = time % 9.2f

                    // Strike 1: 右側クラウド・トゥ・グラウンド落雷 (2.10s - 2.48s)
                    if (epoch in 2.10f..2.48f && bolt1Path != null) {
                        val lt = epoch - 2.10f
                        val intensity = when {
                            lt < 0.05f -> lt / 0.05f * 0.45f
                            lt < 0.15f -> 0.95f
                            lt < 0.20f -> 0.30f
                            lt < 0.28f -> 0.75f
                            else -> ((0.38f - lt) / 0.10f).coerceAtLeast(0f) * 0.45f
                        }
                        lightningFlashAlpha = intensity

                        drawCircle(brush = flash1Brush, alpha = intensity)
                        drawPath(bolt1Path, Color(0xFF7C4DFF).copy(alpha = intensity * 0.44f), style = auraStroke1)
                        drawPath(bolt1Path, Color(0xFFB388FF).copy(alpha = intensity * 0.88f), style = plasmaStroke1)
                        drawPath(bolt1Path, Color.White.copy(alpha = intensity * 0.98f), style = coreStroke1)
                    }

                    // Strike 2: 雲中シートライトニング / アンビルクローラー雲間放電 (5.10s - 5.65s)
                    if (epoch in 5.10f..5.65f) {
                        val lt = epoch - 5.10f
                        val sheetPulse = (sin(lt / 0.55f * PI.toFloat() * 2f).coerceAtLeast(0f) * 0.6f +
                            sin(lt / 0.55f * PI.toFloat()) * 0.4f).coerceIn(0f, 1f)
                        lightningFlashAlpha = sheetPulse * 0.58f

                        drawCircle(brush = flash2Brush, alpha = sheetPulse)
                        if (bolt2AnvilPath != null && sheetPulse > 0.25f) {
                            drawPath(bolt2AnvilPath, Color(0xFF9575CD).copy(alpha = sheetPulse * 0.45f), style = auraStroke3)
                            drawPath(bolt2AnvilPath, Color(0xFFEDE7F6).copy(alpha = sheetPulse * 0.82f), style = coreStroke3)
                        }
                    }

                    // Strike 3: 左側ダイアゴナル落雷 (7.40s - 7.76s)
                    if (epoch in 7.40f..7.76f && bolt3Path != null) {
                        val lt = epoch - 7.40f
                        val intensity = when {
                            lt < 0.04f -> lt / 0.04f * 0.40f
                            lt < 0.13f -> 0.92f
                            lt < 0.18f -> 0.25f
                            lt < 0.26f -> 0.68f
                            else -> ((0.36f - lt) / 0.10f).coerceAtLeast(0f) * 0.40f
                        }
                        lightningFlashAlpha = intensity

                        drawCircle(brush = flash3Brush, alpha = intensity)
                        drawPath(bolt3Path, Color(0xFF7C4DFF).copy(alpha = intensity * 0.42f), style = auraStroke3)
                        drawPath(bolt3Path, Color(0xFF80D8FF).copy(alpha = intensity * 0.86f), style = plasmaStroke3)
                        drawPath(bolt3Path, Color.White.copy(alpha = intensity * 0.98f), style = coreStroke3)
                    }

                    if (lightningFlashAlpha > 0.02f) {
                        drawRect(Color(0xFFEDE7F6).copy(alpha = lightningFlashAlpha * 0.34f))
                    }
                }

                // 6. 3層被写界深度降雨（遠景細雨 → 中景シャープ雨筋 → 近景ボケ大粒＋先端光輝滴）
                val lengthMult = (1f - tiltY * 0.22f).coerceIn(0.65f, 1.40f)
                val speedMult = (1f - tiltY * 0.18f).coerceIn(0.65f, 1.45f)
                val speedFactor = time * style.speed * speedMult
                val flashBoost = lightningFlashAlpha * 0.42f

                drops.forEach { drop ->
                    val y = rainPhase(drop.phase + speedFactor * drop.speed *
                        (0.32f + drop.depth * 0.56f)) * dropTravelPx - dropTopOffsetPx
                    val x = rainPhase(drop.x + y * dynamicSlant / w) * w
                    val length = (dropLenBasePx + drop.depth * dropLenDepthPx) * drop.lengthJitter * lengthMult
                    val endX = x + length * dynamicSlant
                    val endY = y + length

                    val baseColor = when {
                        drop.depth < 0.30f -> rainColorFar
                        drop.depth < 0.78f -> rainColorMid
                        else -> rainColorNear
                    }
                    val finalAlpha = (baseColor.alpha + flashBoost).coerceAtMost(0.92f)
                    val strokeW = dropStrokeBasePx + drop.depth * dropStrokeDepthPx

                    if (drop.depth >= 0.80f) {
                        // 近景の高速雨筋：繊細な空気ボケハロー＋鋭い銀色の芯＋先端の小さな水滴光沢
                        drawLine(
                            color = baseColor.copy(alpha = finalAlpha * 0.14f),
                            start = Offset(x, y),
                            end = Offset(endX, endY),
                            strokeWidth = strokeW * 1.65f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = baseColor.copy(alpha = finalAlpha * 0.72f),
                            start = Offset(x + length * dynamicSlant * 0.32f, y + length * 0.32f),
                            end = Offset(endX, endY),
                            strokeWidth = strokeW * 0.85f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = (finalAlpha * 0.85f).coerceAtMost(0.82f)),
                            radius = strokeW * 0.50f,
                            center = Offset(endX, endY)
                        )
                    } else {
                        // 遠景〜中景の繊細なテーパード雨筋（尾部が淡く消え、先端がシャープに光る）
                        drawLine(
                            color = baseColor.copy(alpha = finalAlpha * 0.26f),
                            start = Offset(x, y),
                            end = Offset(endX, endY),
                            strokeWidth = strokeW * 0.80f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = baseColor.copy(alpha = finalAlpha * 0.92f),
                            start = Offset(x + length * dynamicSlant * 0.50f, y + length * 0.50f),
                            end = Offset(endX, endY),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // 7. 画面下部の湿潤ミスト・画面端ビネット・上部ガラス光沢
                drawRect(groundMistBrush)
                drawRect(vignette)
                drawRect(topGlassSheen, topLeft = Offset.Zero, size = Size(w, h * 0.14f))
            }
        })
    }
}

private data class ForegroundRainStreak(
    val x: Float,
    val phase: Float,
    val speedMul: Float,
    val lengthDp: Float,
    val widthDp: Float,
    val alpha: Float,
    val parallax: Float
)

/**
 * 雨天時にカード群の前面（最前面・タッチ完全透過）を極薄く素早く横切る近景の透明雨筋。
 */
@Composable
internal fun RainForegroundOverlay(
    condition: WeatherCondition,
    isDark: Boolean,
    tiltState: DeviceTiltState? = null,
    windSpeedKmH: Double = 0.0,
    precipitationMm: Double = 0.0,
    modifier: Modifier = Modifier
) {
    if (!condition.hasRainAtmosphere) return

    val activeTilt = tiltState ?: LocalDeviceTiltState.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val timeSec = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val motionScale = Settings.Global.getFloat(
                context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            )
            if (motionScale > 0f) {
                var lastFrame = 0L
                while (true) {
                    withFrameNanos { now ->
                        if (lastFrame != 0L) {
                            val dt = (((now - lastFrame) / 1_000_000_000f) / motionScale)
                                .coerceAtMost(0.05f)
                            timeSec.floatValue += dt
                        }
                        lastFrame = now
                    }
                }
            }
        }
    }

    val style = remember(condition, windSpeedKmH, precipitationMm) {
        effectiveRainStyle(condition, windSpeedKmH, precipitationMm)
    }
    val streakCount = when (condition) {
        WeatherCondition.THUNDERSTORM -> 22
        WeatherCondition.HEAVY_RAIN -> 16
        else -> 11
    }
    val streaks = remember(streakCount) {
        val rng = Random(4409 + streakCount * 17)
        List(streakCount) {
            ForegroundRainStreak(
                x = rng.nextFloat(),
                phase = rng.nextFloat(),
                speedMul = 0.85f + rng.nextFloat() * 0.45f,
                lengthDp = 34f + rng.nextFloat() * 30f,
                widthDp = 0.55f + rng.nextFloat() * 0.42f,
                alpha = 0.11f + rng.nextFloat() * 0.10f,
                parallax = 34f + rng.nextFloat() * 24f
            )
        }
    }

    Box(modifier.fillMaxSize().clipToBounds().drawWithCache {
        val shadowEdgeColor = Color(0xFF071A2C)
        val clearAquaColor = if (isDark) Color(0xFF9AD4FA) else Color(0xFFC8E9FF)
        val glintColor = Color(0xFFF4FBFF)

        onDrawBehind {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@onDrawBehind

            val t = timeSec.floatValue
            val rawTx = activeTilt?.tiltX ?: 0f
            val rawTy = activeTilt?.tiltY ?: 0f
            val tx = if (rawTx.isFinite()) rawTx.coerceIn(-1.2f, 1.2f) else 0f
            val ty = if (rawTy.isFinite()) rawTy.coerceIn(-1.2f, 1.2f) else 0f

            val effectiveSlant = (style.slant + (-tx * 0.22f)).coerceIn(-0.48f, 0.65f)
            val travelH = h + 120.dp.toPx()
            val travelW = w + 100.dp.toPx()
            val shadowOffsetPx = 0.65.dp.toPx()

            for (i in streaks.indices) {
                val s = streaks[i]
                val fallRate = style.speed * s.speedMul * 0.56f
                val progress = rainPhase(s.phase + t * fallRate)
                val y = progress * travelH - 60.dp.toPx() + (-ty * s.parallax * 0.28f).dp.toPx()
                val driftFrac = effectiveSlant * (travelH / travelW.coerceAtLeast(1f))
                val x = rainPhase(
                    s.x + (progress * driftFrac) + (-tx * s.parallax).dp.toPx() / travelW
                ) * travelW - 50.dp.toPx()

                val lenPx = s.lengthDp.dp.toPx()
                val dx = effectiveSlant * lenPx
                val start = Offset(x - dx, y - lenPx)
                val mid = Offset(x - dx * 0.45f, y - lenPx * 0.45f)
                val end = Offset(x, y)
                val widthPx = s.widthDp.dp.toPx()

                drawLine(
                    color = shadowEdgeColor.copy(alpha = s.alpha * 0.52f),
                    start = Offset(mid.x - shadowOffsetPx, mid.y),
                    end = Offset(end.x - shadowOffsetPx, end.y),
                    strokeWidth = widthPx * 0.85f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = clearAquaColor.copy(alpha = s.alpha * 0.65f),
                    start = start,
                    end = end,
                    strokeWidth = widthPx * 0.80f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = glintColor.copy(alpha = s.alpha * 0.85f),
                    start = Offset(x - dx * 0.22f, y - lenPx * 0.22f),
                    end = end,
                    strokeWidth = widthPx * 0.65f,
                    cap = StrokeCap.Round
                )
            }
        }
    })
}
