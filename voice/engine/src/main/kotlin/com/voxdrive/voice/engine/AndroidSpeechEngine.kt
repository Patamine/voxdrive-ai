package com.voxdrive.voice.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidSpeechEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeechEngine {

    private val _events = MutableStateFlow<SpeechEvent?>(null)
    override val events: StateFlow<SpeechEvent?> = _events.asStateFlow()

    private val _listening = MutableStateFlow(false)
    override val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private var recognizer: SpeechRecognizer? = null

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _listening.value = true
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _events.value = SpeechEvent.EndOfSpeech
        }

        override fun onError(error: Int) {
            _listening.value = false
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Je ne vous ai pas entendu."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Je n'ai pas la permission d'utiliser le microphone."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "Je suis déjà en train d'écouter."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "La reconnaissance en ligne est indisponible. Vérifiez votre connexion ou activez la reconnaissance embarquée."
                else -> "La reconnaissance vocale a rencontré une erreur."
            }
            _events.value = SpeechEvent.Error(message, "error=$error")
        }

        override fun onResults(results: Bundle?) {
            _listening.value = false
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
            val confidence = scores?.firstOrNull() ?: 0f
            if (text.isNullOrBlank()) {
                _events.value = SpeechEvent.Error("Je ne vous ai pas entendu.", "empty results")
            } else {
                _events.value = SpeechEvent.FinalTranscript(text, confidence)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!text.isNullOrBlank()) {
                _events.value = SpeechEvent.PartialTranscript(text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    override fun startListening(languageTag: String) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _events.value = SpeechEvent.Error(
                "Aucun moteur de reconnaissance vocale n'est disponible sur ce téléphone.",
                "recognition unavailable",
            )
            return
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer?.setRecognitionListener(listener)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        _listening.value = true
        recognizer?.startListening(intent)
    }

    override fun stopListening() {
        recognizer?.stopListening()
        _listening.value = false
    }

    override fun destroy() {
        recognizer?.destroy()
        recognizer = null
        _listening.value = false
    }
}
