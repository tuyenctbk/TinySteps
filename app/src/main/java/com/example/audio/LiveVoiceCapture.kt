package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Lightweight, zero-dependency live speech-to-text controller backed by Android's
 * built-in [SpeechRecognizer]. Streams partial hypotheses directly into the Home
 * brain-dump field so users can speak freely with instant visual feedback.
 */
class LiveVoiceCapture(
    private val context: Context,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onRmsLevel: (Float) -> Unit,
    private val onError: (String) -> Unit,
    private val onUnavailable: () -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isDestroyed = false

    fun start(promptHint: String) {
        isDestroyed = false
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onUnavailable()
            return
        }
        stop()
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null

        val recognizer = runCatching {
            SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        }.getOrNull()

        if (recognizer == null) {
            onUnavailable()
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isDestroyed) return
                isListening = true
                onListeningChanged(true)
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                if (isDestroyed) return
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onRmsLevel(normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (isDestroyed) return
                isListening = false
                onRmsLevel(0f)
                onListeningChanged(false)
            }

            override fun onError(error: Int) {
                if (isDestroyed) return
                isListening = false
                onRmsLevel(0f)
                onListeningChanged(false)
                // Don't bother the user with a noisy message when they simply didn't speak or canceled.
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        onError("Didn't catch anything — tap the mic whenever you're ready.")
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        onError("Microphone access is off — you can still type freely anytime.")
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        onError("Voice capture is busy — wait a moment and try again.")
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        onError("Speech service needs a brief connection — try typing or retry in a moment.")
                    }
                    SpeechRecognizer.ERROR_AUDIO -> {
                        onError("Couldn't read audio right now — try again or type instead.")
                    }
                    SpeechRecognizer.ERROR_CLIENT -> Unit
                    else -> {
                        onError("Voice capture stopped — type freely or tap the mic again.")
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (isDestroyed) return
                isListening = false
                onRmsLevel(0f)
                onListeningChanged(false)
                val finalMatch = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (finalMatch.isNotEmpty()) {
                    onFinalText(finalMatch)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isDestroyed) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    onPartialText(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptHint)
        }

        val started = runCatching {
            recognizer.startListening(intent)
        }.isSuccess

        if (started) {
            isListening = true
            onListeningChanged(true)
        } else {
            destroy()
            onUnavailable()
        }
    }

    fun stop() {
        if (isListening) {
            runCatching { speechRecognizer?.stopListening() }
            isListening = false
            onRmsLevel(0f)
            onListeningChanged(false)
        }
    }

    fun destroy() {
        isDestroyed = true
        isListening = false
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }
}
