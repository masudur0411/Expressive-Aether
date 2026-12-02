package com.expressiveaether.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.CycloneCategory
import com.expressiveaether.app.data.CycloneFormationAlert
import com.expressiveaether.app.data.CyclonePosition
import com.expressiveaether.app.data.CycloneState
import com.expressiveaether.app.data.CycloneStorm
import com.expressiveaether.app.data.WatchMapData
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.knotsToKmh
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.DetailScaffold
import com.expressiveaether.app.ui.components.WatchMap
import com.expressiveaether.app.ui.components.WeatherAlertColors
import com.expressiveaether.app.ui.components.WeatherWarningType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Cyclone Watch detail screen — current position, winds in kt and km/h,
 * movement, the forecast track as a table and a real street/satellite map
 * (MapLibre; the simple Canvas plot remains as an offline fallback),
 * plus the JTWC attribution block.
 * All text is English: the Cyclone Watch feature is English-only.
 */
@Composable
fun CycloneDetailScreen(
    state: CycloneState?,
    weather: WeatherData?,
    city: City,
    language: AppLanguage,
    weatherAdaptiveThemeEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    themeMode: ThemeMode = ThemeMode.WEATHER,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    DetailScaffold(
        title = "Cyclone Watch",
        city = city,
        weather = weather,
        language = language,
        weatherAdaptiveThemeEnabled = weatherAdaptiveThemeEnabled,
        themePreset = themePreset,
        themeMode = themeMode,
        onBack = onBack,
        modifier = modifier
    ) {
        when (val current = state) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Checking JTWC bulletins…",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is CycloneState.Unavailable -> {
                CycloneInfoCard {
                    Text(
                        text = "Cyclone status unavailable",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The latest JTWC bulletins could not be loaded. Check your connection and try again.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Retry") }
                }
            }

            is CycloneState.Quiet -> {
                CycloneInfoCard {
                    Text(
                        text = "🌀 No active cyclone",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "There is currently no active tropical cyclone in the Bay of Bengal or the Arabian Sea, and no disturbance is being monitored for development.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "JTWC · checked ${formatLocalDateTime(current.checkedAtMillis)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is CycloneState.Watch -> {
                CycloneInfoCard {
                    Text(
                        text = "🌀 Disturbance being monitored",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "JTWC is monitoring weather in the North Indian Ocean. No numbered cyclone warning or formation alert is in effect.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "JTWC · checked ${formatLocalDateTime(current.checkedAtMillis)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                CycloneInfoCard {
                    SectionTitle("Latest JTWC advisory summary")
                    Text(
                        text = current.summaryText,
                        fontSize = 13.5.sp,
                        lineHeight = 19.5.sp
                    )
                }
            }

            is CycloneState.FormationAlert -> {
                val alert = current.alert
                val colors = WeatherAlertColors.forWarningType(WeatherWarningType.WARNING)
                CycloneColorCard(cardBg = colors.cardBg, contentColor = colors.contentColor) {
                    Text(
                        text = "🌀 Cyclone Formation Alert${alert.investId?.let { " — Invest $it" } ?: ""}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "A significant tropical cyclone may form within the next 12–24 hours.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "JTWC · issued ${formatUtcDateTime(alert.issuedAtMillis)}",
                        fontSize = 12.sp,
                        color = colors.contentColor.copy(alpha = 0.8f)
                    )
                }
                CycloneFormationMapSection(alert = alert)
                Spacer(modifier = Modifier.height(14.dp))
                CycloneInfoCard {
                    SectionTitle("Formation alert details")
                    alert.center?.let { InfoRow("Circulation center", it.format()) }
                    if (alert.windMinKt != null && alert.windMaxKt != null) {
                        InfoRow(
                            "Estimated winds",
                            "${alert.windMinKt}–${alert.windMaxKt} kt (${knotsToKmh(alert.windMinKt)}–${knotsToKmh(alert.windMaxKt)} km/h)"
                        )
                    }
                    if (alert.formationFrom != null && alert.formationTo != null) {
                        InfoRow(
                            "Formation area",
                            "Along a line from ${alert.formationFrom.format()} to ${alert.formationTo.format()}"
                        )
                    }
                    alert.movementText?.let { InfoRow("Movement", it) }
                    alert.developmentPotential?.let {
                        InfoRow("Development potential (24h)", it)
                    }
                }
                if (alert.summaryText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CycloneInfoCard {
                        SectionTitle("JTWC remarks")
                        Text(
                            text = alert.summaryText,
                            fontSize = 13.5.sp,
                            lineHeight = 19.5.sp
                        )
                    }
                }
            }

            is CycloneState.Active -> {
                val storm = current.storm
                val warningType = when {
                    (storm.maxWindKt ?: 0) >= 64 -> WeatherWarningType.SPECIAL_WARNING
                    (storm.maxWindKt ?: 0) >= 34 -> WeatherWarningType.WARNING
                    else -> WeatherWarningType.ADVISORY
                }
                val colors = WeatherAlertColors.forWarningType(warningType)
                CycloneColorCard(cardBg = colors.cardBg, contentColor = colors.contentColor) {
                    Text(
                        text = "🌀 Cyclone ${storm.displayName}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = storm.category,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "JTWC Warning Nr ${storm.warningNumber?.toString() ?: "—"} · issued ${formatUtcDateTime(storm.issuedAtMillis)}",
                        fontSize = 12.sp,
                        color = colors.contentColor.copy(alpha = 0.8f)
                    )
                }
                val plotPoints = buildList {
                    storm.position?.let { add("Now" to it) }
                    storm.forecasts.forEach { add("+${it.hoursAhead}h" to it.position) }
                }
                CycloneMapSection(storm = storm, plotPoints = plotPoints)
                Spacer(modifier = Modifier.height(14.dp))
                CycloneInfoCard {
                    SectionTitle("Current position & winds")
                    storm.position?.let { InfoRow("Position", it.format()) }
                    storm.maxWindKt?.let {
                        InfoRow("Max sustained winds", "$it kt (${knotsToKmh(it)} km/h)")
                    }
                    storm.gustKt?.let {
                        InfoRow("Gusts", "$it kt (${knotsToKmh(it)} km/h)")
                    }
                    storm.movementText?.let { InfoRow("Movement (past 6h)", it) }
                    if (storm.position == null && storm.maxWindKt == null) {
                        Text(
                            text = "Detailed figures could not be read from this bulletin.",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                if (storm.forecasts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CycloneInfoCard {
                        SectionTitle("Forecast track (JTWC)")
                        ForecastTableHeader()
                        storm.forecasts.forEach { point ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "+${point.hoursAhead}h\n${formatUtcDateTime(point.validAtMillis)}",
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.weight(1.15f)
                                )
                                Text(
                                    text = point.position.format(),
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = point.maxWindKt?.let { "$it kt\n${knotsToKmh(it)} km/h" } ?: "—",
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.weight(0.95f)
                                )
                                Text(
                                    text = CycloneCategory.fromWindKt(point.maxWindKt),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }
                    }
                }

                if (!storm.rawText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CycloneInfoCard {
                        SectionTitle("JTWC warning text")
                        Text(
                            text = storm.rawText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                if (!current.advisoryText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CycloneInfoCard {
                        SectionTitle("Latest JTWC advisory summary")
                        Text(
                            text = current.advisoryText,
                            fontSize = 13.5.sp,
                            lineHeight = 19.5.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        CycloneAttributionCard()
    }
}

@Composable
private fun ForecastTableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "Valid" to 1.15f,
            "Position" to 1f,
            "Wind" to 0.95f,
            "Category" to 1.1f
        ).forEach { (label, weight) ->
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(weight)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1.4f)
        )
    }
}

@Composable
private fun CycloneInfoCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content
        )
    }
}

@Composable
private fun CycloneColorCard(
    cardBg: Color,
    contentColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBg,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content
        )
    }
}

@Composable
private fun CycloneAttributionCard() {
    CycloneInfoCard {
        SectionTitle("About this data")
        Text(
            text = "Data: Joint Typhoon Warning Center (JTWC), U.S. Navy — public domain, via NOAA. " +
                "JTWC is not the official authority for the North Indian Ocean; official warnings come " +
                "from IMD (RSMC New Delhi) and NDMA SACHET alerts shown in this app.",
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "JTWC wind speeds are 1-minute sustained; IMD categories use 3-minute sustained winds, so figures can differ slightly.",
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Real street/satellite track map for an active storm. If the map fails
 * to load (e.g. no connection for tiles), the Canvas track plot below is
 * shown in its place.
 */
@Composable
private fun CycloneMapSection(
    storm: CycloneStorm,
    plotPoints: List<Pair<String, CyclonePosition>>
) {
    val overlay = remember(storm) { WatchMapData.cycloneOverlay(storm) }
    var mapFailed by remember { mutableStateOf(false) }
    when {
        overlay != null && !mapFailed -> {
            CycloneInfoCard {
                SectionTitle("Track map")
                WatchMap(
                    overlay = overlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    onError = { mapFailed = true }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Current position (red) and the JTWC forecast track (dashed). Switch between street and satellite views with the toggle on the map.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        plotPoints.size >= 2 -> {
            CycloneInfoCard {
                SectionTitle("Forecast track")
                CycloneTrackPlot(
                    points = plotPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )
                Text(
                    text = "Track points from the JTWC warning. Not an official forecast map — see the table below for exact figures.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Real street/satellite map for a formation alert's center and formation
 * area. If the map fails to load it is simply omitted — the alert details
 * below still carry the same coordinates in text.
 */
@Composable
private fun CycloneFormationMapSection(alert: CycloneFormationAlert) {
    val overlay = remember(alert) { WatchMapData.formationOverlay(alert) }
    var mapFailed by remember { mutableStateOf(false) }
    if (overlay != null && !mapFailed) {
        CycloneInfoCard {
            SectionTitle("Formation area map")
            WatchMap(
                overlay = overlay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(14.dp)),
                onError = { mapFailed = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Circulation center and the line along which a cyclone may form. Switch between street and satellite views with the toggle on the map.",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Minimal lat/lon track plot: graticule lines with degree labels, a
 * polyline through the fixes, and a labelled dot per fix. No map tiles.
 * Kept as the fallback when the real map cannot load.
 */
@Composable
private fun CycloneTrackPlot(
    points: List<Pair<String, CyclonePosition>>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val nowColor = MaterialTheme.colorScheme.error

    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val leftPad = 34.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val topPad = 10.dp.toPx()
        val rightPad = 26.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad
        if (plotW <= 0f || plotH <= 0f) return@Canvas

        var minLat = points.minOf { it.second.lat }
        var maxLat = points.maxOf { it.second.lat }
        var minLon = points.minOf { it.second.lon }
        var maxLon = points.maxOf { it.second.lon }
        // Pad the bounds so edge points are not clipped, keep a minimum span.
        val latPadDeg = maxOf(1.0, (maxLat - minLat) * 0.15)
        val lonPadDeg = maxOf(1.0, (maxLon - minLon) * 0.15)
        minLat -= latPadDeg; maxLat += latPadDeg
        minLon -= lonPadDeg; maxLon += lonPadDeg
        if (maxLat - minLat < 3.0) { val mid = (minLat + maxLat) / 2; minLat = mid - 1.5; maxLat = mid + 1.5 }
        if (maxLon - minLon < 3.0) { val mid = (minLon + maxLon) / 2; minLon = mid - 1.5; maxLon = mid + 1.5 }

        fun x(lon: Double): Float = leftPad + ((lon - minLon) / (maxLon - minLon) * plotW).toFloat()
        fun y(lat: Double): Float = topPad + ((maxLat - lat) / (maxLat - minLat) * plotH).toFloat()

        val range = maxOf(maxLat - minLat, maxLon - minLon)
        val step = when {
            range <= 6.0 -> 1.0
            range <= 14.0 -> 2.0
            else -> 5.0
        }

        val textPaint = android.graphics.Paint().apply {
            color = labelColor.toArgb()
            textSize = 10.sp.toPx()
            isAntiAlias = true
        }

        // Graticule: vertical (lon) lines + bottom labels
        var lonLine = ceil(minLon / step) * step
        while (lonLine <= maxLon) {
            val lx = x(lonLine)
            drawLine(gridColor, Offset(lx, topPad), Offset(lx, topPad + plotH), strokeWidth = 1f)
            drawContext.canvas.nativeCanvas.drawText(
                formatLonShort(lonLine), lx - 12.dp.toPx(), size.height - 6.dp.toPx(), textPaint
            )
            lonLine += step
        }
        // Graticule: horizontal (lat) lines + left labels
        var latLine = ceil(minLat / step) * step
        while (latLine <= maxLat) {
            val ly = y(latLine)
            drawLine(gridColor, Offset(leftPad, ly), Offset(leftPad + plotW, ly), strokeWidth = 1f)
            drawContext.canvas.nativeCanvas.drawText(
                formatLatShort(latLine), 2.dp.toPx(), ly + 3.dp.toPx(), textPaint
            )
            latLine += step
        }

        // Track polyline
        val path = Path()
        points.forEachIndexed { index, (_, pos) ->
            val px = x(pos.lon)
            val py = y(pos.lat)
            if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, lineColor, style = Stroke(width = 2.5.dp.toPx()))

        // Fix dots + labels
        points.forEachIndexed { index, (label, pos) ->
            val px = x(pos.lon)
            val py = y(pos.lat)
            val isNow = index == 0
            drawCircle(
                color = if (isNow) nowColor else lineColor,
                radius = if (isNow) 6.dp.toPx() else 4.dp.toPx(),
                center = Offset(px, py)
            )
            drawContext.canvas.nativeCanvas.drawText(
                label, px + 7.dp.toPx(), py - 6.dp.toPx(), textPaint
            )
        }
    }
}

private fun formatLonShort(lon: Double): String {
    val hemi = if (lon >= 0) "E" else "W"
    return "${abs(lon).toInt()}°$hemi"
}

private fun formatLatShort(lat: Double): String {
    val hemi = if (lat >= 0) "N" else "S"
    return "${abs(lat).toInt()}°$hemi"
}

private fun formatUtcDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(millis)) + " UTC"
}

private fun formatLocalDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.US)
    return fmt.format(Date(millis))
}
