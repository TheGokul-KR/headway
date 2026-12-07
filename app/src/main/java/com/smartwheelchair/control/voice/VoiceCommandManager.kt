package com.smartwheelchair.control.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** One user-initiated recognition request. The demo owns this lifecycle. */
class VoiceCommandManager(
    context: Context,
    private val onResult: (VoiceResult) -> Unit,
    private val onState: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        if (recognizer != null) return
        try {
            val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            val instance = when {
                onDevice -> SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                SpeechRecognizer.isRecognitionAvailable(appContext) ->
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                else -> {
                    onState("Speech recognition unavailable")
                    return
                }
            }
            recognizer = instance
            instance.setRecognitionListener(listener(instance))
            instance.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
            onState("Listening…")
        } catch (_: RuntimeException) {
            stop()
            onState("Could not start recognition")
        }
    }

    fun stop() {
        val instance = recognizer
        recognizer = null
        instance?.destroy()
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
            stop()
            onState(when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No command heard"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                else -> "Speech recognition unavailable"
            })
        }

        override fun onResults(results: Bundle?) {
            if (recognizer !== instance) return
            stop()
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                ?.firstOrNull()?.takeIf { it in 0f..1f }
            val command = parseVoiceCommand(text, confidence)
            onState(if (command != null) "Command heard" else "No matching command")
            onResult(VoiceResult(command, text, confidence))
        }
    }
}
