package com.voxdrive.voice.engine

import kotlinx.coroutines.flow.StateFlow

sealed interface SpeechEvent {
    data class PartialTranscript(val text: String) : SpeechEvent
    data class FinalTranscript(val text: String, val confidence: Float) : SpeechEvent
    data object EndOfSpeech : SpeechEvent
    data class Error(val spokenMessage: String, val technical: String) : SpeechEvent
}

interface SpeechEngine {
    val events: StateFlow<SpeechEvent?>
    val listening: StateFlow<Boolean>

    fun startListening(languageTag: String)
    fun stopListening()
    fun destroy()
}
