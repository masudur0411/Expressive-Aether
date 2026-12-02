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
import com.expressiveaether.app.data.CycloneRepository
import com.expressiveaether.app.data.CycloneState
import com.expressiveaether.app.data.knotsToKmh
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cyclone Watch home card (North Indian Ocean — Bay of Bengal & Arabian Sea).
 *
 * Always-on, like the SACHET alerts: it loads the current JTWC-based state
 * from [CycloneRepository] and renders one of:
 *  - Quiet: a subtle single-row card ("No active cyclone ... · checked HH:mm")
 *  - Watch / Formation Alert: amber styling
 *  - Active warning: orange/red by IMD category, storm name + wind
 *  - Unavailable: a subtle line that retries on tap
 *
 * Tapping (except while loading) opens the Cyclone Watch detail screen via
 * [onOpenDetail] with the state that was tapped.
 */
@Composable
fun CycloneWatchCard(
    onOpenDetail: (CycloneState) -> Unit,
    modifier: Modifier = Modifier
) {
    var state by remember { mutableStateOf<CycloneState?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(retryCount) {
        state = CycloneRepository.getState(forceFresh = retryCount > 0)
    }

    val current = state ?: return // stay invisible while the first check runs

    when (current) {
        is CycloneState.Unavailable -> {
            SubtleCycloneRow(
                title = "🌀 Cyclone Watch",
                description = "Could not check cyclone status right now. Tap to retry.",
                footer = null,
                onClick = { retryCount++ },
                modifier = modifier
            )
        }

        is CycloneState.Quiet -> {
            SubtleCycloneRow(
                title = "🌀 Cyclone Watch",
                description = "No active cyclone in the Bay of Bengal or Arabian Sea",
                footer = "JTWC · checked ${formatLocalTime(current.checkedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is CycloneState.Watch -> {
            val colors = WeatherAlertColors.forWarningType(WeatherWarningType.ADVISORY)
            CycloneAlertRow(
                colors = colors,
                title = "🌀 Cyclone Watch — Disturbance being monitored",
                description = current.summaryText.replace("\n", " ").take(160),
                footer = "JTWC · checked ${formatLocalTime(current.checkedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is CycloneState.FormationAlert -> {
            val alert = current.alert
            val colors = WeatherAlertColors.forWarningType(WeatherWarningType.WARNING)
            val investLabel = alert.investId?.let { "Invest $it" } ?: "Tropical disturbance"
            val windText = if (alert.windMinKt != null && alert.windMaxKt != null) {
                " · Winds ${alert.windMinKt}–${alert.windMaxKt} kt"
            } else {
                ""
            }
            val potentialText = alert.developmentPotential?.let { " · Formation potential: $it" } ?: ""
            CycloneAlertRow(
                colors = colors,
                title = "🌀 Cyclone Formation Alert — $investLabel",
                description = "A significant tropical cyclone may form within the next 12–24 hours$windText$potentialText",
                footer = "JTWC · issued ${formatLocalTime(alert.issuedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is CycloneState.Active -> {
            val storm = current.storm
            val warningType = when {
                (storm.maxWindKt ?: 0) >= 64 -> WeatherWarningType.SPECIAL_WARNING
                (storm.maxWindKt ?: 0) >= 34 -> WeatherWarningType.WARNING
                else -> WeatherWarningType.ADVISORY
            }
            val colors = WeatherAlertColors.forWarningType(warningType)
            val windText = storm.maxWindKt?.let { kt ->
                val gust = storm.gustKt?.let { ", gusts $it kt" } ?: ""
                "Max winds $kt kt (${knotsToKmh(kt)} km/h)$gust"
            } ?: "Tap for the latest position and forecast track"
            CycloneAlertRow(
                colors = colors,
                title = "🌀 Cyclone ${storm.displayName} — ${storm.category}",
                description = windText,
                footer = "JTWC · Warning Nr ${storm.warningNumber?.toString() ?: "—"} · issued ${formatLocalTime(storm.issuedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }
    }
}

private fun formatLocalTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

/** Quiet / unavailable presentation: plain Material surface, no alarm colors. */
@Composable
private fun SubtleCycloneRow(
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

/** Watch / alert presentation using the app's standard warning palette. */
@Composable
private fun CycloneAlertRow(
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
