package com.expressiveaether.app.ui.components

import android.app.ActivityManager
import android.content.Context

/**
 * Adaptive quality tier for the immersive weather FX, picked once from
 * the device's RAM class: strong phones get the full effects at the
 * display's full refresh rate, weaker phones automatically get lighter
 * particles and a capped frame rate — no setting needed.
 */
enum class FxQuality(
    /** Minimum ms between FX frame updates; 0 = every display frame. */
    val frameIntervalMs: Long,
    /** Multiplier for particle counts. */
    val particleScale: Float
) {
    HIGH(0L, 1.0f),
    MEDIUM(22L, 0.75f),
    LOW(33L, 0.55f)
}

object FxQualityDetector {
    fun detect(context: Context): FxQuality {
        val am = context.getSystemService(ActivityManager::class.java)
            ?: return FxQuality.MEDIUM
        if (am.isLowRamDevice) return FxQuality.LOW
        return when {
            am.memoryClass >= 256 -> FxQuality.HIGH
            am.memoryClass >= 192 -> FxQuality.MEDIUM
            else -> FxQuality.LOW
        }
    }
}
