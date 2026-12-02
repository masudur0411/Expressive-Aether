package com.expressiveaether.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.LocalAppLanguage
import com.expressiveaether.app.data.LocalAppStrings
import com.expressiveaether.app.data.RadarFrame
import com.expressiveaether.app.data.RadarFrameTimeline
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.localizedName
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.GoogleSansFlex
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.RadarMap
import com.expressiveaether.app.ui.components.m3eBouncyClick
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Frame dwell time for the radar animation. */
private const val FRAME_DELAY_MS = 650L

/**
 * Weather Radar screen — RainViewer frames animated on the MapLibre base
 * maps (see [RadarMap]). Unlike the detail screens this is a full-screen
 * tool layout (no scrolling scaffold): top bar, the map, and a playback
 * bar with play/pause, the frame time and a scrub slider.
 *
 * Playback auto-starts on the latest observed frame once frames arrive;
 * scrubbing pauses, and the play button resumes. If frames cannot be
 * loaded the base map and city marker still render, with a retry pill.
 * All text is English: the radar feature is English-only.
 */
@Composable
fun RadarScreen(
    city: City,
    weather: WeatherData?,
    language: AppLanguage,
    weatherAdaptiveThemeEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    themeMode: ThemeMode = ThemeMode.WEATHER,
    frames: List<RadarFrame>,
    host: String?,
    isLoading: Boolean,
    loadFailed: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDay = weather?.isDay ?: true
    val isDark = ThemeMode.resolveIsDark(themeMode, isDay, isSystemDark)
    val strings = language.strings

    ExpressiveWeatherTheme(
        darkTheme = isDark,
        weatherCondition = weather?.condition,
        weatherAdaptiveColor = weatherAdaptiveThemeEnabled,
        themePreset = themePreset,
        language = language
    ) {
        CompositionLocalProvider(
            LocalAppLanguage provides language,
            LocalAppStrings provides strings
        ) {
            RadarScreenContent(
                city = city,
                language = language,
                frames = frames,
                host = host,
                isLoading = isLoading,
                loadFailed = loadFailed,
                onBack = onBack,
                onRetry = onRetry,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun RadarScreenContent(
    city: City,
    language: AppLanguage,
    frames: List<RadarFrame>,
    host: String?,
    isLoading: Boolean,
    loadFailed: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var frameIndex by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var mapFailed by remember { mutableStateOf(false) }

    // When frames first arrive, jump to the latest observed frame and play.
    LaunchedEffect(frames) {
        if (frames.isNotEmpty() && frameIndex !in frames.indices) {
            val lastObserved = frames.indexOfLast { !it.isForecast }
            frameIndex = if (lastObserved >= 0) lastObserved else frames.lastIndex
            isPlaying = true
        }
    }

    // Animation loop.
    LaunchedEffect(isPlaying, frames) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(FRAME_DELAY_MS)
            if (frames.isNotEmpty()) {
                frameIndex = (frameIndex + 1).mod(frames.size)
            }
        }
    }

    val currentFrame = frames.getOrNull(frameIndex)
    val frameTileUrl = if (host != null && currentFrame != null) {
        RadarFrameTimeline.tileUrl(host, currentFrame)
    } else {
        null
    }
    val showRetry = mapFailed || (loadFailed && frames.isEmpty())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- Top bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .size(44.dp)
                    .m3eBouncyClick(onClick = onBack)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weather Radar",
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = city.localizedName(language),
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- Map ---
        Box(modifier = Modifier.weight(1f)) {
            RadarMap(
                city = city,
                cityLabel = city.localizedName(language),
                frameTileUrl = frameTileUrl,
                modifier = Modifier.fillMaxSize(),
                onError = { mapFailed = true }
            )

            if (isLoading && frames.isEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Loading radar…",
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }
            }

            if (showRetry) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clickable {
                            mapFailed = false
                            onRetry()
                        }
                ) {
                    Text(
                        text = "Radar data unavailable — tap to retry",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // --- Playback bar ---
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    enabled = frames.size > 1
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.width(86.dp)) {
                    Text(
                        text = currentFrame?.let { formatFrameTime(it.time) } ?: "--:--",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            currentFrame == null -> "No frames"
                            currentFrame.isForecast -> "Nowcast"
                            else -> "Observed"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = if (frameIndex >= 0) frameIndex.toFloat() else 0f,
                    onValueChange = { value ->
                        isPlaying = false
                        frameIndex = value.roundToInt().coerceIn(0, (frames.size - 1).coerceAtLeast(0))
                    },
                    valueRange = 0f..(frames.size - 1).coerceAtLeast(0).toFloat(),
                    steps = if (frames.size > 2) frames.size - 2 else 0,
                    enabled = frames.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (frames.isNotEmpty() && frameIndex >= 0) {
                        "${frameIndex + 1}/${frames.size}"
                    } else {
                        "0/0"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Frame epoch-seconds → the user's local wall-clock time ("17:20"). */
private fun formatFrameTime(epochSeconds: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(epochSeconds * 1000L))
