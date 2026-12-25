package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.random.Random

private const val TAG = "AmbientSoundscapeEngine"

enum class SoundscapeType(val label: String, val shortHint: String) {
    OFF("Off", "Silent focus"),
    BROWN_NOISE("Brown", "Deep warm hum"),
    PINK_NOISE("Pink", "Soft waterfall"),
    GENTLE_RAIN("Rain", "Cozy soft rain")
}

/**
 * Real-time synthesized ambient soundscapes (Brown Noise, Pink Noise, Gentle Rain)
 * using Android AudioTrack. Works 100% offline with zero bundled audio files.
 */
class AmbientSoundscapeEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var currentType: SoundscapeType = SoundscapeType.OFF

    fun play(type: SoundscapeType) {
        if (type == SoundscapeType.OFF) {
            stop()
            return
        }
        if (currentType == type && playJob?.isActive == true) return
        stop()
        currentType = type

        playJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "Unable to initialize AudioTrack for $type", e)
                currentType = SoundscapeType.OFF
                return@launch
            }

            audioTrack = track
            val buffer = ShortArray(2048)

            // Filter states
            var brownOut = 0.0
            // Paul Kellet pink noise filter states
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0
            // Gentle rain modulation & soft droplet envelope
            var rainBed = 0.0
            var dropletEnv = 0.0
            var rainWavePhase = 0.0
            var fadeGain = 0.0

            try {
                track.play()
                while (isActive && currentType == type) {
                    for (i in buffer.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        if (fadeGain < 1.0) {
                            fadeGain = (fadeGain + 0.00025).coerceAtMost(1.0)
                        }

                        val rawSample = when (type) {
                            SoundscapeType.BROWN_NOISE -> {
                                brownOut = ((brownOut + 0.024 * white) / 1.024).coerceIn(-1.0, 1.0)
                                brownOut * 3.1 * 0.24
                            }

                            SoundscapeType.PINK_NOISE -> {
                                b0 = 0.99886 * b0 + white * 0.0555179
                                b1 = 0.99332 * b1 + white * 0.0750759
                                b2 = 0.96900 * b2 + white * 0.1538520
                                b3 = 0.86650 * b3 + white * 0.3104856
                                b4 = 0.55000 * b4 + white * 0.5329522
                                b5 = -0.7616 * b5 - white * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.055
                                b6 = white * 0.115926
                                pink * 0.34
                            }

                            SoundscapeType.GENTLE_RAIN -> {
                                // Low-passed warm steady rain bed with slow natural swell
                                rainWavePhase += 0.00004
                                val swell = 0.85 + 0.15 * kotlin.math.sin(rainWavePhase)
                                rainBed = rainBed * 0.78 + white * 0.22
                                // Occasional soft raindrop patters
                                if (Random.nextDouble() < 0.0007) {
                                    dropletEnv = 0.45 + Random.nextDouble() * 0.35
                                }
                                val drop = dropletEnv * white * 0.5
                                dropletEnv *= exp(-0.009)
                                (rainBed * 0.42 * swell + drop * 0.28) * 0.55
                            }

                            SoundscapeType.OFF -> 0.0
                        }

                        val finalSample = (rawSample * fadeGain).coerceIn(-0.92, 0.92)
                        buffer[i] = (finalSample * Short.MAX_VALUE).toInt().toShort()
                    }
                    if (!isActive || currentType != type) break
                    track.write(buffer, 0, buffer.size)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Soundscape playback interrupted", e)
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
                if (audioTrack === track) {
                    audioTrack = null
                }
            }
        }
    }

    fun stop() {
        currentType = SoundscapeType.OFF
        playJob?.cancel()
        playJob = null
        audioTrack?.let { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                }
            }
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
