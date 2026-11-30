package com.expressiveaether.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The weather currently shown on the main screen, shared with the
 * app-wide immersive weather FX overlay (rain / frost / heat / shake).
 * Updated by MainScreenViewModel whenever fresh weather arrives.
 */
object WeatherFxState {
    private val _current = MutableStateFlow<WeatherData?>(null)
    val current: StateFlow<WeatherData?> = _current.asStateFlow()

    fun update(weather: WeatherData?) {
        _current.value = weather
    }
}
