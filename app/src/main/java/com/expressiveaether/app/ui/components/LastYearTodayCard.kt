package com.expressiveaether.app.ui.components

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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.LastYearWeather
import com.expressiveaether.app.data.LastYearWeatherRepository
import com.expressiveaether.app.data.TemperatureUnit
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.lastYearComparisonLine

/**
 * Expressive Aether — "Last year today" comparison card.
 *
 * Shows the high/low recorded on this date last year (Open-Meteo
 * Archive) next to a one-line comparison with today's forecast high.
 * Hides silently while loading and on any failure/offline.
 */
@Composable
fun LastYearTodayCard(
    city: City,
    weather: WeatherData,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var lastYear by remember(city.id) { mutableStateOf<LastYearWeather?>(null) }

    LaunchedEffect(city.id, city.latitude, city.longitude) {
        lastYear = LastYearWeatherRepository.getLastYearWeather(context, city)
    }

    val data = lastYear ?: return // stay invisible until (and unless) data arrives
    val contentColor = MaterialTheme.colorScheme.onSurface

    Card(
        modifier = modifier.fillMaxWidth(),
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
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Last Year Today",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "H ${temperatureUnit.convert(data.highC)}${temperatureUnit.symbol} / " +
                        "L ${temperatureUnit.convert(data.lowC)}${temperatureUnit.symbol}" +
                        " · ${data.dateLabel}",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = contentColor.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lastYearComparisonLine(weather.maxTempC, data.highC, temperatureUnit),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor.copy(alpha = 0.95f)
                )
            }
        }
    }
}
