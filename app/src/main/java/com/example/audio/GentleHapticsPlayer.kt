package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Provides calm, low-amplitude tactile cues for timer finishes and gentle grounding transitions.
 * Respects user preferences and gracefully no-ops on devices without a vibrator.
 */
class GentleHapticsPlayer(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playTimerCompletePulse() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Two soft, unhurried pulses — gentle nudge, never startling
                val timings = longArrayOf(0L, 45L, 110L, 55L)
                val amplitudes = intArrayOf(0, 72, 0, 96)
                if (v.hasAmplitudeControl()) {
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    v.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0L, 45L, 110L, 55L), -1)
            }
        }
    }

    fun playSoftStepTick() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (v.hasAmplitudeControl()) 64 else VibrationEffect.DEFAULT_AMPLITUDE
                v.vibrate(VibrationEffect.createOneShot(28L, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(28L)
            }
        }
    }
}
