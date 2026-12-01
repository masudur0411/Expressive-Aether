package com.expressiveaether.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.expressiveaether.app.data.WeatherCondition

/**
 * Expressive Aether: animated weather icon (Lottie).
 *
 * Animations are the Meteocons set by Bas Milius (MIT License, see
 * assets/lottie/METEOCONS-LICENSE.txt), bundled under assets/lottie/.
 * One looping animation is shown for the current condition — sun rays
 * turning, rain falling, snow drifting, lightning flashing.
 */
@Composable
fun AnimatedWeatherIcon(
    condition: WeatherCondition,
    isDay: Boolean,
    modifier: Modifier = Modifier
) {
    val asset = when (condition) {
        WeatherCondition.CLEAR ->
            if (isDay) "lottie/clear-day.json" else "lottie/clear-night.json"
        WeatherCondition.FEW_CLOUDS ->
            if (isDay) "lottie/partly-cloudy-day.json" else "lottie/partly-cloudy-night.json"
        WeatherCondition.CLOUDY -> "lottie/overcast.json"
        WeatherCondition.RAIN -> "lottie/rain.json"
        WeatherCondition.HEAVY_RAIN -> "lottie/extreme-rain.json"
        WeatherCondition.THUNDERSTORM -> "lottie/thunderstorms.json"
        WeatherCondition.SNOW -> "lottie/snow.json"
        WeatherCondition.FOG -> "lottie/fog.json"
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        // Lag fix: don't burn frames on the hero animation while scrolling.
        isPlaying = !LocalScrollInProgress.current,
        modifier = modifier
    )
}
