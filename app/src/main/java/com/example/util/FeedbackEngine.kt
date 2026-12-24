package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.AppPreferences

object FeedbackEngine {
    private var lastHapticMs = 0L

    fun tap(context: Context, prefs: AppPreferences, kind: String = "click") {
        if (prefs.hapticsEnabled) triggerHaptic(context, prefs.hapticIntensity, kind)
        if (prefs.soundEnabled) playTone(prefs.soundProfile, kind)
    }

    private fun triggerHaptic(context: Context, intensity: Float, kind: String) {
        val now = System.currentTimeMillis()
        if (now - lastHapticMs < 25L) return
        lastHapticMs = now
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            val duration = when (kind) {
                "confirm" -> 28L
                "toggle" -> 16L
                "keypad" -> 10L
                else -> 14L
            }
            val amp = (intensity.coerceIn(0.2f, 1f) * 180f).toInt().coerceIn(20, 255)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        } catch (_: Exception) { }
    }

    fun playTone(profile: String, kind: String) {
        try {
            val tone = when (profile) {
                "soft" -> when (kind) {
                    "confirm" -> ToneGenerator.TONE_PROP_ACK
                    else -> ToneGenerator.TONE_PROP_BEEP
                }
                "mechanical" -> ToneGenerator.TONE_DTMF_1
                "glass" -> ToneGenerator.TONE_PROP_BEEP2
                else -> when (kind) {
                    "confirm" -> ToneGenerator.TONE_PROP_ACK
                    "toggle" -> ToneGenerator.TONE_PROP_BEEP
                    else -> ToneGenerator.TONE_SUP_PIP
                }
            }
            val vol = when (profile) {
                "soft" -> 18
                "mechanical" -> 28
                else -> 22
            }
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, vol)
            tg.startTone(tone, 28)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try { tg.release() } catch (_: Exception) { }
            }, 80L)
        } catch (_: Exception) { }
    }
}
