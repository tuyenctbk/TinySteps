package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "GentleAudioCoach"

/**
 * Synthesizes a soft harmonic singing-bowl chime using Android AudioTrack.
 * 100% offline, gentle volume envelope so it never startles an ADHD nervous system.
 */
class GentleChimePlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var chimeJob: Job? = null

    fun playTimerChime() {
        chimeJob?.cancel()
        chimeJob = scope.launch {
            val sampleRate = 22050
            val durationSeconds = 1.6
            val numSamples = (sampleRate * durationSeconds).toInt()
            val pcm = ShortArray(numSamples)

            // Warm singing-bowl chord: 528 Hz fundamental + gentle fifth (792 Hz) + soft octave (1056 Hz)
            val f1 = 528.0
            val f2 = 792.0
            val f3 = 1056.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate.toDouble()
                // Soft 25ms fade-in so there is never an abrupt click
                val attack = (t / 0.025).coerceAtMost(1.0)
                val env1 = exp(-2.4 * t)
                val env2 = exp(-3.6 * t)
                val env3 = exp(-5.0 * t)

                val sample = (
                    sin(2.0 * PI * f1 * t) * 0.55 * env1 +
                        sin(2.0 * PI * f2 * t) * 0.25 * env2 +
                        sin(2.0 * PI * f3 * t) * 0.14 * env3
                    ) * attack * 0.38

                pcm[i] = (sample.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "Unable to create AudioTrack for chime", e)
                return@launch
            }

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay((durationSeconds * 1000).toLong() + 120L)
            } catch (e: Exception) {
                Log.w(TAG, "Gentle chime playback interrupted", e)
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
        }
    }

    fun release() {
        chimeJob?.cancel()
        chimeJob = null
        scope.cancel()
    }
}

/**
 * Calm on-device TextToSpeech coach for optional step read-aloud inside Focus Shield.
 * Zero network calls, zero permissions, graceful fallback if TTS is unavailable.
 */
class StepVoiceCoach(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var pendingUtterance: String? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.let { engine ->
                        val result = engine.setLanguage(Locale.getDefault())
                        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine.setLanguage(Locale.US)
                        }
                        engine.setSpeechRate(0.94f)
                        engine.setPitch(1.0f)
                        isReady = true
                        pendingUtterance?.let { queued ->
                            pendingUtterance = null
                            speak(queued)
                        }
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init returned status=$status")
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "TextToSpeech unavailable on this device", e)
        }
    }

    fun speak(text: String) {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return
        if (!isReady) {
            pendingUtterance = cleaned
            return
        }
        runCatching {
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "tinysteps_step_${System.currentTimeMillis()}")
        }.onFailure { e ->
            Log.w(TAG, "Failed to speak step text", e)
        }
    }

    fun stop() {
        pendingUtterance = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        pendingUtterance = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }
}
