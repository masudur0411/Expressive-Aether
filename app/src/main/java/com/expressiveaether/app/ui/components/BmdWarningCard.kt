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
import com.expressiveaether.app.data.BmdWarningRepository
import com.expressiveaether.app.data.BmdWarningState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * BMD Warnings home card (Bangladesh Meteorological Department bulletins).
 *
 * Rendered only for Bangladesh cities (MainScreen gates on
 * [com.expressiveaether.app.data.FfwcRepository.isBangladesh]). BMD
 * bulletins are national, so the card does not depend on the city. It
 * renders one of:
 *  - Quiet: a subtle single-row card ("No current warning bulletin ·
 *    BMD · checked HH:mm")
 *  - Bulletins present: an amber card naming the top-priority bulletin
 *    (red when it is a Special Weather Bulletin or Port Signals), with
 *    a "+N more" count when several pages carry bulletins
 *  - Unavailable: a subtle line that retries on tap
 *
 * Tapping opens the BMD Warnings detail screen via [onOpenDetail],
 * where BMD's own PDF bulletins are shown unmodified.
 */
@Composable
fun BmdWarningCard(
    onOpenDetail: (BmdWarningState) -> Unit,
    modifier: Modifier = Modifier
) {
    var state by remember { mutableStateOf<BmdWarningState?>(null) }
    var retryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(retryCount) {
        state = BmdWarningRepository.fetchWarnings(forceFresh = retryCount > 0)
    }

    val current = state ?: return // stay invisible while the first check runs

    when (current) {
        is BmdWarningState.Unavailable -> {
            SubtleBmdRow(
                title = "⚠️ BMD Warnings",
                description = "Could not check BMD bulletins right now. Tap to retry.",
                footer = null,
                onClick = { retryCount++ },
                modifier = modifier
            )
        }

        is BmdWarningState.Quiet -> {
            SubtleBmdRow(
                title = "⚠️ BMD Warnings",
                description = "No current warning bulletin",
                footer = "BMD · checked ${formatLocalTime(current.checkedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }

        is BmdWarningState.BulletinsPresent -> {
            val top = current.top
            val severe = top.slug == "Special-Weather-Bulletin" || top.slug == "Signals"
            val colors = WeatherAlertColors.forWarningType(
                if (severe) WeatherWarningType.SPECIAL_WARNING else WeatherWarningType.ADVISORY
            )
            val more = current.bulletins.size - 1
            val moreText = if (more > 0) " · +$more more" else ""
            BmdAlertRow(
                colors = colors,
                title = "⚠️ BMD Warning — ${top.title}",
                description = "Bulletin dated ${formatBulletinDate(top.dateEpochDay)}$moreText",
                footer = "BMD · checked ${formatLocalTime(current.checkedAtMillis)}",
                onClick = { onOpenDetail(current) },
                modifier = modifier
            )
        }
    }
}

/** "02 Dec 2026" for a bulletin date epoch day. */
internal fun formatBulletinDate(epochDay: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(epochDay * 86_400_000L))
}

private fun formatLocalTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

/** Quiet / unavailable presentation: plain Material surface. */
@Composable
private fun SubtleBmdRow(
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

/** Bulletin-present presentation using the app's warning palette. */
@Composable
private fun BmdAlertRow(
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
