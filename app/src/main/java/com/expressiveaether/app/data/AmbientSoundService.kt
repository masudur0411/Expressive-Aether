package com.expressiveaether.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.expressiveaether.app.MainActivity
import com.expressiveaether.app.R

/**
 * Foreground service that loops the ambient sound for the current weather.
 * Keeps playing in the background until the user turns Weather Sounds off
 * (Settings toggle) or taps Stop in the notification.
 */
class AmbientSoundService : Service() {

    private var player: MediaPlayer? = null
    private var currentSound: AmbientSound? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                // Stopping from the notification also turns the feature off,
                // so the next weather refresh does not restart it.
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY_ENABLED, false).apply()
                stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                val sound = AmbientSound.fromName(intent.getStringExtra(EXTRA_SOUND))
                if (sound == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, buildNotification(sound))
                play(sound)
            }
            else -> {
                // Restarted by the system after being killed: resume only
                // when the user left Weather Sounds switched on.
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val enabled = prefs.getBoolean(KEY_ENABLED, false)
                val last = AmbientSound.fromName(prefs.getString(KEY_LAST_SOUND, null))
                if (enabled && last != null) {
                    startForeground(NOTIFICATION_ID, buildNotification(last))
                    play(last)
                } else {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    private fun play(sound: AmbientSound) {
        if (currentSound == sound && player?.isPlaying == true) return
        stopPlayback()
        val mp = MediaPlayer()
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        val fd = resources.openRawResourceFd(sound.resId) ?: return
        fd.use {
            mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
        }
        mp.isLooping = true
        mp.setVolume(0.9f, 0.9f)
        mp.prepare()
        mp.start()
        player = mp
        currentSound = sound
    }

    private fun stopPlayback() {
        try {
            player?.stop()
        } catch (_: IllegalStateException) {
        }
        player?.release()
        player = null
        currentSound = null
    }

    private fun buildNotification(sound: AmbientSound): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Weather Sounds",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AmbientSoundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fluent_weather_rain_24)
            .setContentTitle("Expressive Aether — Weather Sounds")
            .setContentText("Playing: ${sound.label}")
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_PLAY = "com.expressiveaether.app.ambient.PLAY"
        const val ACTION_STOP = "com.expressiveaether.app.ambient.STOP"
        const val EXTRA_SOUND = "extra_sound"

        const val PREFS_NAME = "expressive_weather_prefs"
        const val KEY_ENABLED = "ambient_sound_enabled"
        const val KEY_LAST_SOUND = "ambient_sound_last"

        private const val CHANNEL_ID = "ambient_sound_channel"
        private const val NOTIFICATION_ID = 8801
    }
}
