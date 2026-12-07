package com.smartwheelchair.control.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.MainThread

/** The foreground screen owns this manager and must stop it when it leaves the screen. */
class VoiceCommandManager(
    context: Context,
    private val onResult: (VoiceResult) -> Unit,
    private val onState: (String) -> Unit
) {
    private enum class Mode { STOPPED, ONE_SHOT, FOREGROUND }

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val restart = Runnable { beginListening() }
    private var recognizer: SpeechRecognizer? = null
    private var mode = Mode.STOPPED
    private var attemptStartedAt = 0L
    private var failures = 0

    @MainThread
    fun isContinuousAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) }.getOrDefault(false)

    @MainThread
    fun start() {
        if (mode != Mode.STOPPED) return
        mode = Mode.ONE_SHOT
        beginListening()
    }

    @MainThread
    fun startContinuous() {
        if (mode != Mode.STOPPED) return
        mode = Mode.FOREGROUND
        failures = 0
        beginListening()
    }

    @MainThread
    fun stop() {
        val wasForeground = mode == Mode.FOREGROUND
        reset()
        if (wasForeground) onState("Voice paused")
    }

    private fun beginListening() {
        if (mode == Mode.STOPPED || recognizer != null) return
        try {
            val instance = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isContinuousAvailable() ->
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                mode == Mode.FOREGROUND -> {
                    pause("On-device voice setup needed")
                    return
                }
                SpeechRecognizer.isRecognitionAvailable(appContext) ->
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                else -> {
                    pause("Speech recognition unavailable")
                    return
                }
            }
            recognizer = instance
            instance.setRecognitionListener(listener(instance))
            attemptStartedAt = SystemClock.elapsedRealtime()
            instance.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
            onState("Listening…")
        } catch (_: SecurityException) {
            pause("Microphone permission required")
        } catch (_: RuntimeException) {
            releaseRecognizer(cancel = true)
            if (mode == Mode.FOREGROUND) retryAfterFailure()
            else pause("Could not start recognition")
        }
    }

    private fun reset() {
        mode = Mode.STOPPED
        failures = 0
        handler.removeCallbacks(restart)
        releaseRecognizer(cancel = true)
    }

    private fun pause(message: String) {
        reset()
        onState(message)
    }

    private fun releaseRecognizer(cancel: Boolean) {
        val instance = recognizer
        recognizer = null
        if (instance == null) return
        if (cancel) runCatching { instance.cancel() }
        runCatching { instance.destroy() }
    }

    private fun scheduleRestart(delayMillis: Long) {
        if (mode != Mode.FOREGROUND || recognizer != null) return
        handler.removeCallbacks(restart)
        handler.postDelayed(restart, delayMillis)
    }

    private fun retryAfterFailure() {
        if (failures >= RETRY_DELAYS_MS.size) {
            pause("Voice paused · try again")
            return
        }
        val delayMillis = RETRY_DELAYS_MS[failures++]
        onState("Voice reconnecting…")
        scheduleRestart(delayMillis)
    }

    private fun listener(instance: SpeechRecognizer) = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            if (recognizer === instance) onState("Processing…")
        }
        override fun onPartialResults(results: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onError(error: Int) {
            if (recognizer !== instance) return
            val silence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            releaseRecognizer(cancel = false)
            when {
                error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> pause("Microphone permission required")
                mode == Mode.ONE_SHOT -> pause(if (silence) "No command heard" else "Speech recognition unavailable")
                error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                    error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> pause("On-device voice setup needed")
                silence && SystemClock.elapsedRealtime() - attemptStartedAt >= MIN_NORMAL_ATTEMPT_MS -> {
                    failures = 0
                    onState("Waiting for a command…")
                    scheduleRestart(NEXT_ATTEMPT_MS)
                }
                else -> retryAfterFailure()
            }
        }

        override fun onResults(results: Bundle?) {
            if (recognizer !== instance) return
            releaseRecognizer(cancel = false)
            if (mode == Mode.ONE_SHOT) mode = Mode.STOPPED
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                ?.firstOrNull()?.takeIf { it in 0f..1f }
            val command = parseVoiceCommand(text, confidence)
            onState(if (command != null) "Command heard" else "No matching command")
            onResult(VoiceResult(command, text, confidence))
            failures = 0
            scheduleRestart(NEXT_ATTEMPT_MS)
        }
    }

    private companion object {
        const val NEXT_ATTEMPT_MS = 450L
        const val MIN_NORMAL_ATTEMPT_MS = 1_000L
        val RETRY_DELAYS_MS = longArrayOf(750, 1_500, 3_000, 6_000)
    }
}
