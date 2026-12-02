package com.expressiveaether.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.FfwcRepository
import com.expressiveaether.app.data.FloodState
import com.expressiveaether.app.data.FloodStationRange
import com.expressiveaether.app.data.FloodStation
import com.expressiveaether.app.data.FloodTrend
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Flood Watch home card (Bangladesh rivers, FFWC data).
 *
 * Rendered only for Bangladesh cities (MainScreen gates on
 * [FfwcRepository.isBangladesh]). Loads the nearby-station state from
 * [FfwcRepository] and renders one of:
 *  - All normal: a subtle single-row card ("Rivers near X are below
 *    danger level · FFWC · checked HH:mm")
 *  - Warning: amber styling, naming the station closest to danger
 *  - Above danger: red styling, naming the worst station and its margin
 *  - Fallback (no station within 75 km reporting): the same rows, but
 *    naming the nearest reporting stations instead — the card always
 *    shows real data for a Bangladesh city
 *  - No stations reporting anywhere: a subtle "not reporting" row
 *  - Unavailable: a subtle line that retries on tap
 *
 * Tapping opens the Flood Watch detail screen via [onOpenDetail] with the
 * state that was tapped.
 */
@Composable
fun FloodWatchCard(
    city: City,
    onOpenDetail: (FloodState) -> Unit,
    modifier: Modifier = Modifier
) {
    var state by remember(city.id) { mutableStateOf<FloodState?>(null) }
    var retryCount by remember(city.id) { mutableIntStateOf(0) }

    LaunchedEffect(city.id, retryCount) {
        state = FfwcRepository.fetchFloodDataForCity(city, forceFresh = retryCount > 0)
    }

    val current = state ?: return // stay invisible while the first check runs
    val cityName = city.nameEn.ifBlank { city.name }

    when (current) {
        is FloodState.Unavailable -> {
            SubtleFloodRow(
                title = "🌊 Flood Watch",
                description = "Could not check river levels right now. Tap to retry.",
                footer = null,
                onClick = { retryCount++ },
                modifier = modifier
            )
        }

        is FloodState.NoStationsNearby -> {
            SubtleFloodRow(
                title = "🌊 Flood Watch",
                description = "No FFWC station is reporting river levels right now",
                footer = "FFWC · checked ${formatLocalTime(current.checkedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is FloodState.AllNormal -> {
            if (current.range == FloodStationRange.FALLBACK) {
                SubtleFloodRow(
                    title = "🌊 Flood Watch",
                    description = "No reporting station within 75 km of $cityName — " +
                        "showing nearest reporting stations",
                    footer = "FFWC · nearest: ${current.nearest.name} · " +
                        "${formatKm(current.nearest.distanceKm)} km away · " +
                        "checked ${formatLocalTime(current.checkedAtMillis)}",
                    onClick = { onOpenDetail(current) },
                    modifier = modifier
                )
            } else {
                SubtleFloodRow(
                    title = "🌊 Flood Watch",
                    description = "Rivers near $cityName are below danger level",
                    footer = "FFWC · checked ${formatLocalTime(current.checkedAtMillis)}",
                    onClick = { onOpenDetail(current) },
                    modifier = modifier
                )
            }
        }

        is FloodState.WarningPresent -> {
            val worst = current.worst
            val colors = WeatherAlertColors.forWarningType(WeatherWarningType.ADVISORY)
            FloodAlertRow(
                colors = colors,
                title = "🌊 Flood Watch — ${worst.name} nearing danger level",
                description = stationSummaryLine(worst),
                footer = observedFooter(current.range, worst.latestObservedAtMillis),
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is FloodState.AboveDangerPresent -> {
            val worst = current.worst
            val colors = WeatherAlertColors.forWarningType(WeatherWarningType.SPECIAL_WARNING)
            FloodAlertRow(
                colors = colors,
                title = "🌊 Flood Alert — ${worst.name} above danger level",
                description = stationSummaryLine(worst),
                footer = observedFooter(current.range, worst.latestObservedAtMillis),
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }
    }
}

/** "Sangu River: 15.10 m — 0.30 m above danger level (14.80 m) ↑" style line. */
internal fun stationSummaryLine(station: FloodStation): String {
    val margin = station.marginM
    val marginText = if (margin >= 0) {
        "${formatMetres(margin)} m above danger level"
    } else {
        "${formatMetres(-margin)} m below danger level"
    }
    val trendArrow = when (station.trend) {
        FloodTrend.RISING -> " ↑"
        FloodTrend.FALLING -> " ↓"
        FloodTrend.STEADY -> " →"
        FloodTrend.UNKNOWN -> ""
    }
    return "${station.river}: ${formatMetres(station.latestLevelM)} m — " +
        "$marginText (${formatMetres(station.dangerLevelM)} m)$trendArrow"
}

internal fun formatMetres(value: Double): String = String.format(Locale.US, "%.2f", value)

internal fun formatKm(value: Double): String = String.format(Locale.US, "%.1f", value)

/** Footer for the warning rows; the fallback set is flagged as such. */
private fun observedFooter(range: FloodStationRange, observedAtMillis: Long): String =
    if (range == FloodStationRange.FALLBACK) {
        "FFWC · nearest reporting stations · observed ${formatBdTime(observedAtMillis)}"
    } else {
        "FFWC · observed ${formatBdTime(observedAtMillis)}"
    }

private fun formatLocalTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

/** Observation times are Bangladesh time: "01 Dec 18:00". */
internal fun formatBdTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("Asia/Dhaka")
    return fmt.format(Date(millis))
}

/** All-normal / unavailable presentation: plain Material surface. */
@Composable
private fun SubtleFloodRow(
    title: String,
    description: String,
    footer: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onSurface
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = contentColor.copy(alpha = 0.85f)
                )
                if (footer != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = footer,
                        fontSize = 11.5.sp,
                        color = contentColor.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Warning / above-danger presentation using the app's warning palette. */
@Composable
private fun FloodAlertRow(
    colors: WeatherWarningCardColors,
    title: String,
    description: String,
    footer: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.cardBg,
            contentColor = colors.contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.contentColor,
                    lineHeight = 21.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                    color = colors.contentColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = footer,
                    fontSize = 11.5.sp,
                    color = colors.contentColor.copy(alpha = 0.75f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
