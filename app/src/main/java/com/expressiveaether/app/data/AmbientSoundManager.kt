package com.expressiveaether.app.data

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Keeps [AmbientSoundService] in sync with the user's on/off choice and
 * the weather currently shown in the app.
 */
object AmbientSoundManager {

    /** Called whenever fresh weather arrives while the app is open. */
    fun sync(context: Context, weather: WeatherData?) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(
            AmbientSoundService.PREFS_NAME, Context.MODE_PRIVATE
        )
        if (!prefs.getBoolean(AmbientSoundService.KEY_ENABLED, false)) return
        val sound = weather?.let { AmbientSound.forWeather(it) }
        prefs.edit()
            .putString(AmbientSoundService.KEY_LAST_SOUND, sound?.name)
            .apply()
        if (sound == null) {
            appContext.stopService(Intent(appContext, AmbientSoundService::class.java))
        } else {
            startPlaying(appContext, sound)
        }
    }

    /** Called from the Settings toggle. */
    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(
            AmbientSoundService.PREFS_NAME, Context.MODE_PRIVATE
        )
        prefs.edit()
            .putBoolean(AmbientSoundService.KEY_ENABLED, enabled)
            .apply()
        if (!enabled) {
            appContext.stopService(Intent(appContext, AmbientSoundService::class.java))
        } else {
            // Resume with the most recent weather sound, if one is known;
            // otherwise the next weather refresh starts playback.
            val last = AmbientSound.fromName(
                prefs.getString(AmbientSoundService.KEY_LAST_SOUND, null)
            )
            if (last != null) startPlaying(appContext, last)
        }
    }

    private fun startPlaying(appContext: Context, sound: AmbientSound) {
        val intent = Intent(appContext, AmbientSoundService::class.java).apply {
            action = AmbientSoundService.ACTION_PLAY
            putExtra(AmbientSoundService.EXTRA_SOUND, sound.name)
        }
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (e: Exception) {
            Log.w("AmbientSoundManager", "Unable to start AmbientSoundService: ${e.message}")
        }
    }
}
