package com.expressiveaether.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.expressiveaether.app.data.WeatherCondition
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.WeatherFxState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Expressive Aether immersive weather FX.
 *
 * [WeatherFxHost] wraps the whole app UI: it gently shakes the app in
 * strong wind and draws a full-screen effect layer matching the live
 * weather — wet glass in rain, frost in deep cold, heat shimmer in a
 * hot wind (loo), lightning flashes in thunderstorms, falling snow,
 * and drifting mist in fog. The layer never intercepts touches.
 */

@Composable
fun WeatherFxHost(content: @Composable () -> Unit) {
    val weather by WeatherFxState.current.collectAsState()
    val density = LocalDensity.current
    val context = LocalContext.current
    // Effects adapt to the phone: strong devices get the full show,
    // weaker ones automatically get a lighter version (see FxQuality).
    val quality = remember { FxQualityDetector.detect(context.applicationContext) }

    val wind = weather?.windSpeedKmH ?: 0.0
    val gust = weather?.windGustsKmH ?: 0.0
    val shakeAmpDp = when {
        gust >= 70.0 || wind >= 55.0 -> 7f
        wind >= 40.0 -> 4.5f
        wind >= 28.0 -> 2.5f
        else -> 0f
    }
    val shakeAmpPx = with(density) { shakeAmpDp.dp.toPx() }

    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shakeAmpPx, quality) {
        if (shakeAmpPx <= 0f) {
            shakeX = 0f
            shakeY = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameMillis { frame ->
                // Shake updates follow the device's FX tier (full rate on
                // strong phones, ~30 fps on weak ones) — a gentle wobble
                // does not need more.
                if (quality.frameIntervalMs <= 0L || frame - last >= quality.frameIntervalMs) {
                    last = frame
                    val t = frame / 1000.0
                    shakeX = (sin(t * 7.3) * 0.6 + sin(t * 13.7) * 0.4).toFloat() * shakeAmpPx
                    shakeY = (cos(t * 6.1) * 0.5 + sin(t * 11.3) * 0.3).toFloat() * shakeAmpPx * 0.6f
                }
            }
        }
    }

    // The full-screen graphics layer only exists while the wind is actually
    // strong enough to shake — otherwise the app renders with zero FX cost.
    val hostModifier = if (shakeAmpPx > 0f) {
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = shakeX
                translationY = shakeY
            }
    } else {
        Modifier.fillMaxSize()
    }
    Box(modifier = hostModifier) {
        content()
        WeatherFxOverlay(weather = weather, quality = quality, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun WeatherFxOverlay(weather: WeatherData?, quality: FxQuality, modifier: Modifier = Modifier) {
    if (weather == null) return
    Box(modifier = modifier) {
        when (weather.condition) {
            WeatherCondition.THUNDERSTORM -> {
                RainFx(intensity = 1.0f, quality = quality, modifier = Modifier.fillMaxSize())
                LightningFx(modifier = Modifier.fillMaxSize())
            }
            WeatherCondition.HEAVY_RAIN -> RainFx(intensity = 0.95f, quality = quality, modifier = Modifier.fillMaxSize())
            WeatherCondition.RAIN -> RainFx(intensity = 0.65f, quality = quality, modifier = Modifier.fillMaxSize())
            WeatherCondition.SNOW -> SnowFx(quality = quality, modifier = Modifier.fillMaxSize())
            WeatherCondition.FOG -> FogFx(modifier = Modifier.fillMaxSize())
            else -> Unit
        }
        val isHotWind = weather.currentTempC >= 38 && weather.windSpeedKmH >= 15.0
        if ((isHotWind || weather.currentTempC >= 41) &&
            weather.condition != WeatherCondition.RAIN &&
            weather.condition != WeatherCondition.HEAVY_RAIN &&
            weather.condition != WeatherCondition.THUNDERSTORM
        ) {
            HeatFx(quality = quality, modifier = Modifier.fillMaxSize())
        }
        if (weather.feelsLikeC <= 0 || weather.currentTempC <= -2) {
            FrostFx(quality = quality, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---------------------------------------------------------------------------
// Shared FX clock: animated effects follow the device's quality tier —
// full refresh rate on strong phones, ~45 fps in the middle, ~30 fps on
// weak ones. Smooth to the eye at every tier, cheap where it matters.
// ---------------------------------------------------------------------------

@Composable
private fun rememberFxFrameTime(intervalMs: Long): Long {
    var frameTime by remember { mutableLongStateOf(0L) }
    LaunchedEffect(intervalMs) {
        var last = 0L
        while (true) {
            withFrameMillis { ms ->
                if (intervalMs <= 0L || ms - last >= intervalMs) {
                    last = ms
                    frameTime = ms
                }
            }
        }
    }
    return frameTime
}

// ---------------------------------------------------------------------------
// Rain: falling streaks + droplets sliding down the "wet glass"
// ---------------------------------------------------------------------------

private class RainDrop(val x: Float, val speed: Float, val phase: Float, val length: Float)
private class GlassDrop(val x: Float, val speed: Float, val phase: Float, val radius: Float)

@Composable
private fun RainFx(intensity: Float, quality: FxQuality, modifier: Modifier = Modifier) {
    val frameTime = rememberFxFrameTime(quality.frameIntervalMs)
    val sheenBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.01f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    }
    val streaks = remember(quality) {
        val rnd = Random(1234)
        List((70 * quality.particleScale).roundToInt()) {
            RainDrop(
                x = rnd.nextFloat(),
                speed = rnd.nextFloat() * 0.5f + 0.75f,
                phase = rnd.nextFloat(),
                length = rnd.nextFloat() * 0.02f + 0.018f
            )
        }
    }
    val glassDrops = remember(quality) {
        val rnd = Random(987)
        List((22 * quality.particleScale).roundToInt()) {
            GlassDrop(
                x = rnd.nextFloat(),
                speed = rnd.nextFloat() * 0.02f + 0.008f,
                phase = rnd.nextFloat(),
                radius = rnd.nextFloat() * 3.5f + 2f
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = frameTime / 1000f
        // wet sheen
        drawRect(brush = sheenBrush)
        // falling streaks (slight slant)
        val slant = w * 0.008f
        streaks.forEach { d ->
            val progress = (t * d.speed * (0.7f + intensity * 0.6f) + d.phase) % 1.15f
            val y = progress * h - h * 0.075f
            val x = d.x * w
            drawLine(
                color = Color.White.copy(alpha = 0.26f),
                start = Offset(x, y),
                end = Offset(x + slant, y + d.length * h),
                strokeWidth = 1.3f
            )
        }
        // droplets on the glass, slowly sliding down
        glassDrops.forEach { d ->
            val progress = (t * d.speed * (0.6f + intensity) + d.phase) % 1.1f
            val y = progress * h
            val x = d.x * w + sin(t * 0.7f + d.phase * 20f) * 3f
            val r = d.radius * density
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.03f)
                    ),
                    center = Offset(x, y),
                    radius = r
                ),
                radius = r,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = r * 0.28f,
                center = Offset(x - r * 0.25f, y - r * 0.25f)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Lightning: occasional double flash during thunderstorms
// ---------------------------------------------------------------------------

@Composable
private fun LightningFx(modifier: Modifier = Modifier) {
    var flash by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3500, 9500))
            flash = 0.30f
            delay(90)
            flash = 0.07f
            delay(70)
            flash = 0.20f
            delay(130)
            flash = 0f
        }
    }
    if (flash > 0f) {
        Box(modifier = modifier.background(Color.White.copy(alpha = flash)))
    }
}

// ---------------------------------------------------------------------------
// Snow: gently falling, swaying flakes
// ---------------------------------------------------------------------------

private class SnowFlake(val x: Float, val speed: Float, val phase: Float, val radius: Float, val sway: Float)

@Composable
private fun SnowFx(quality: FxQuality, modifier: Modifier = Modifier) {
    val frameTime = rememberFxFrameTime(quality.frameIntervalMs)
    val flakes = remember(quality) {
        val rnd = Random(555)
        List((55 * quality.particleScale).roundToInt()) {
            SnowFlake(
                x = rnd.nextFloat(),
                speed = rnd.nextFloat() * 0.03f + 0.02f,
                phase = rnd.nextFloat(),
                radius = rnd.nextFloat() * 2.2f + 1.4f,
                sway = rnd.nextFloat() * 22f + 8f
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = frameTime / 1000f
        flakes.forEach { f ->
            val progress = (t * f.speed + f.phase) % 1.05f
            val y = progress * h
            val x = f.x * w + sin(t * 0.6f + f.phase * 30f) * f.sway
            drawCircle(
                color = Color.White.copy(alpha = 0.75f),
                radius = f.radius * density,
                center = Offset(x, y)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Frost: frozen edges and corners in deep cold (static, drawn once)
// ---------------------------------------------------------------------------

@Composable
private fun FrostFx(quality: FxQuality, modifier: Modifier = Modifier) {
    val sparkles = remember(quality) {
        val rnd = Random(2024)
        List((46 * quality.particleScale).roundToInt()) {
            Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat() * 1.1f + 0.7f)
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // cold tint
        drawRect(color = Color(0xFFBFE3FF).copy(alpha = 0.05f))
        // frost creeping in from every edge
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                startY = 0f,
                endY = h * 0.20f
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.38f)),
                startY = h * 0.78f,
                endY = h
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                startX = 0f,
                endX = w * 0.16f
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.26f)),
                startX = w * 0.84f,
                endX = w
            )
        )
        // stronger frost in the corners
        listOf(Offset(0f, 0f), Offset(w, 0f), Offset(0f, h), Offset(w, h)).forEach { corner ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                    center = corner,
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = corner
            )
        }
        // ice sparkles near the edges
        sparkles.forEach { (fx, fy, r) ->
            val edgeBias = if (fy < 0.5f) fy * fy else (1f - fy) * (1f - fy)
            if (edgeBias < 0.16f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = r * density,
                    center = Offset(fx * w, fy * h)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Heat: warm tint + slowly rising shimmer ribbons in hot wind / extreme heat
// ---------------------------------------------------------------------------

@Composable
private fun HeatFx(quality: FxQuality, modifier: Modifier = Modifier) {
    val frameTime = rememberFxFrameTime(quality.frameIntervalMs)
    val ribbonCount = (5 * quality.particleScale).roundToInt().coerceIn(3, 5)
    val ribbonPaths = remember(quality) { List(ribbonCount) { Path() } }
    Box(modifier = modifier.background(Color(0xFFFF8A3D).copy(alpha = 0.05f)))
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = frameTime / 1000f
        for (k in 0 until ribbonCount) {
            val baseY = h - ((t * 26f + k * (h / 4.2f)) % (h * 1.15f))
            val path = ribbonPaths[k]
            path.reset()
            var x = 0f
            path.moveTo(0f, baseY)
            while (x <= w) {
                val y = baseY + sin(x * 0.012f + t * 2.2f + k * 1.7f) * 7f
                path.lineTo(x, y)
                x += w / 24f
            }
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.055f),
                style = Stroke(width = 16f * density)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Fog: soft drifting mist
// ---------------------------------------------------------------------------

@Composable
private fun FogFx(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFDFE6EC).copy(alpha = 0.10f),
                    Color(0xFFDFE6EC).copy(alpha = 0.17f),
                    Color(0xFFDFE6EC).copy(alpha = 0.10f)
                )
            )
        )
    )
}
