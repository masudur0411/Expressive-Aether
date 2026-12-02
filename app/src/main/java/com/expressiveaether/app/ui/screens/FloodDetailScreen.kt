package com.expressiveaether.app.ui.screens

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.FloodState
import com.expressiveaether.app.data.FloodStationRange
import com.expressiveaether.app.data.FloodStation
import com.expressiveaether.app.data.FloodStatus
import com.expressiveaether.app.data.FloodTrend
import com.expressiveaether.app.data.WatchMapData
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.DetailScaffold
import com.expressiveaether.app.ui.components.WatchMap
import com.expressiveaether.app.ui.components.WeatherAlertColors
import com.expressiveaether.app.ui.components.WeatherWarningType
import com.expressiveaether.app.ui.components.formatBdTime
import com.expressiveaether.app.ui.components.formatMetres
import com.expressiveaether.app.ui.components.stationSummaryLine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Flood Watch detail screen — summary for the selected Bangladesh city,
 * a real street/satellite map of the stations, then every nearby FFWC
 * gauging station with its latest water level, danger level, margin,
 * status and ~24h trend, plus the FFWC attribution block.
 * All text is English: the Flood Watch feature is English-only.
 */
@Composable
fun FloodDetailScreen(
    state: FloodState?,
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
    val cityName = city.nameEn.ifBlank { city.name }
    DetailScaffold(
        title = "Flood Watch",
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
                            text = "Checking FFWC river levels…",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is FloodState.Unavailable -> {
                FloodInfoCard {
                    Text(
                        text = "River levels unavailable",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The latest FFWC river data could not be loaded. Check your connection and try again.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Retry") }
                }
            }

            is FloodState.NoStationsNearby -> {
                FloodInfoCard {
                    Text(
                        text = "🌊 No stations reporting",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No FFWC gauging station has recent observations at the moment — " +
                            "not near $cityName, and not anywhere else in Bangladesh either. " +
                            "River levels appear here as soon as stations report again.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "FFWC · checked ${formatLocalTime(current.checkedAtMillis)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is FloodState.AllNormal -> {
                FloodInfoCard {
                    Text(
                        text = "🌊 Rivers below danger level",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (current.range == FloodStationRange.FALLBACK) {
                            "All ${current.stations.size} nearest reporting stations are below their danger levels. " +
                                "Nearest: ${current.nearest.name} on the ${current.nearest.river} River, " +
                                "${formatKm(current.nearest.distanceKm)} km away at ${formatMetres(current.nearest.latestLevelM)} m " +
                                "(danger level ${formatMetres(current.nearest.dangerLevelM)} m)."
                        } else {
                            "All ${current.stations.size} monitored stations near $cityName are below their danger levels. " +
                                "Nearest: ${current.nearest.name} on the ${current.nearest.river} River, " +
                                "${formatKm(current.nearest.distanceKm)} km away at ${formatMetres(current.nearest.latestLevelM)} m " +
                                "(danger level ${formatMetres(current.nearest.dangerLevelM)} m)."
                        },
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Latest observation ${formatBdTime(current.latestObservedAtMillis)} (Bangladesh time) · FFWC",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                FloodMapSection(current.stations, city, cityName)
                StationSection(current.stations, current.range, cityName)
            }

            is FloodState.WarningPresent -> {
                val colors = WeatherAlertColors.forWarningType(WeatherWarningType.ADVISORY)
                FloodColorCard(cardBg = colors.cardBg, contentColor = colors.contentColor) {
                    Text(
                        text = "🌊 River nearing danger level",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stationSummaryLine(current.worst),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Latest observation ${formatBdTime(current.latestObservedAtMillis)} (Bangladesh time) · FFWC",
                        fontSize = 12.sp,
                        color = colors.contentColor.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                FloodMapSection(current.stations, city, cityName)
                StationSection(current.stations, current.range, cityName)
            }

            is FloodState.AboveDangerPresent -> {
                val colors = WeatherAlertColors.forWarningType(WeatherWarningType.SPECIAL_WARNING)
                FloodColorCard(cardBg = colors.cardBg, contentColor = colors.contentColor) {
                    Text(
                        text = "🌊 River above danger level",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stationSummaryLine(current.worst),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.contentColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Latest observation ${formatBdTime(current.latestObservedAtMillis)} (Bangladesh time) · FFWC",
                        fontSize = 12.sp,
                        color = colors.contentColor.copy(alpha = 0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                FloodMapSection(current.stations, city, cityName)
                StationSection(current.stations, current.range, cityName)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        FloodAttributionCard()
    }
}

/**
 * Real street/satellite map of the listed stations (coloured by status)
 * and the selected city. If the map fails to load it is omitted — the
 * station list below carries the same information in text.
 */
@Composable
private fun FloodMapSection(
    stations: List<FloodStation>,
    city: City,
    cityName: String
) {
    if (stations.isEmpty()) return
    val overlay = remember(stations, city) { WatchMapData.floodOverlay(stations, city) }
    var mapFailed by remember { mutableStateOf(false) }
    if (mapFailed) return
    FloodInfoCard {
        SectionTitle("Station map")
        WatchMap(
            overlay = overlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(14.dp)),
            onError = { mapFailed = true }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Stations: green = normal, orange = near danger level, red = above danger level. " +
                "Blue = $cityName. Switch between street and satellite views with the toggle on the map.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun StationSection(
    stations: List<FloodStation>,
    range: FloodStationRange,
    cityName: String
) {
    if (range == FloodStationRange.FALLBACK) {
        FloodInfoCard {
            SectionTitle("Nearest reporting stations")
            Text(
                text = "No FFWC station within 75 km of $cityName is reporting right now, so the " +
                    "closest stations with live data are shown instead. Each station's distance " +
                    "from $cityName is listed below.",
                fontSize = 13.sp,
                lineHeight = 18.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
    StationListCard(stations, range)
}

@Composable
private fun StationListCard(stations: List<FloodStation>, range: FloodStationRange) {
    FloodInfoCard {
        SectionTitle(
            if (range == FloodStationRange.FALLBACK) {
                "Nearest reporting stations"
            } else {
                "Nearby stations (within 75 km)"
            }
        )
        stations.forEachIndexed { index, station ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
            StationRow(station)
        }
    }
}

@Composable
private fun StationRow(station: FloodStation) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = station.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            FloodStatusChip(station.status)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${station.river} River · ${station.district} · ${formatKm(station.distanceKm)} km away",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StationStat(label = "Water level", value = "${formatMetres(station.latestLevelM)} m")
            StationStat(label = "Danger level", value = "${formatMetres(station.dangerLevelM)} m")
            StationStat(label = "Margin", value = signedMetres(station.marginM))
            StationStat(
                label = "Trend (24h)",
                value = when (station.trend) {
                    FloodTrend.RISING -> "↑ Rising"
                    FloodTrend.FALLING -> "↓ Falling"
                    FloodTrend.STEADY -> "→ Steady"
                    FloodTrend.UNKNOWN -> "—"
                }
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Observed ${formatBdTime(station.latestObservedAtMillis)} (Bangladesh time)",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StationStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FloodStatusChip(status: FloodStatus) {
    val (label, warningType) = when (status) {
        FloodStatus.ABOVE_DANGER -> "Above Danger" to WeatherWarningType.SPECIAL_WARNING
        FloodStatus.WARNING -> "Warning" to WeatherWarningType.ADVISORY
        FloodStatus.NORMAL -> "Normal" to null
    }
    if (warningType != null) {
        val colors = WeatherAlertColors.forWarningType(warningType)
        Surface(
            shape = RoundedCornerShape(50),
            color = colors.cardBg,
            contentColor = colors.contentColor
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
private fun FloodInfoCard(content: @Composable ColumnScope.() -> Unit) {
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
private fun FloodColorCard(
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
private fun FloodAttributionCard() {
    FloodInfoCard {
        SectionTitle("About this data")
        Text(
            text = "Data: Flood Forecasting & Warning Centre (FFWC), Bangladesh Water Development Board (BWDB), " +
                "Government of Bangladesh. FFWC is the official flood forecasting authority for Bangladesh; " +
                "official weather forecasts and warnings are issued by the Bangladesh Meteorological Department (BMD).",
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Water levels are in metres above mean sea level (MSL). A station enters the warning band when its " +
                "river comes within 0.50 m of the danger level. FFWC observations are updated about every 3 hours " +
                "during the monsoon and less often in the dry season.",
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatKm(km: Double): String = String.format(Locale.US, "%.1f", km)

private fun signedMetres(value: Double): String =
    String.format(Locale.US, "%+.2f m", value)

private fun formatLocalTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
