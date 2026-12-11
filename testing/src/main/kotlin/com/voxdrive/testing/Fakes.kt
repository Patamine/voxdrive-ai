package com.voxdrive.testing

import com.voxdrive.voice.engine.SpeechEngine
import com.voxdrive.voice.engine.SpeechEvent
import com.voxdrive.voice.engine.TtsEngine
import com.voxdrive.voice.engine.WakeWordDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSpeechEngine : SpeechEngine {
    private val eventsInternal = MutableStateFlow<SpeechEvent?>(null)
    override val events: StateFlow<SpeechEvent?> get() = eventsInternal.asStateFlow()

    private val _listening = MutableStateFlow(false)
    override val listening: StateFlow<Boolean> = _listening.asStateFlow()

    private val finalQueue = ArrayDeque<String>()

    fun emitFinal(text: String) {
        finalQueue.addLast(text)
        eventsInternal.value = SpeechEvent.FinalTranscript(text, 0.95f)
    }

    override fun startListening(languageTag: String) {
        _listening.value = true
    }

    override fun stopListening() {
        _listening.value = false
    }

    override fun destroy() {
        _listening.value = false
    }
}

class FakeTtsEngine : TtsEngine {
    val spoken = mutableListOf<String>()
    var speaking = false

    override fun speak(text: String, onDone: (() -> Unit)?) {
        spoken.add(text)
        speaking = true
        onDone?.invoke()
        speaking = false
    }

    override fun stop() {
        speaking = false
    }

    override fun setRate(rate: Float) {}

    override fun isSpeaking(): Boolean = speaking

    override fun shutdown() {
        speaking = false
    }
}

class FakeWakeWordDetector : WakeWordDetector {
    private val _detected = MutableStateFlow<String?>(null)
    override val detected: StateFlow<String?> = _detected.asStateFlow()
    override val isAvailable: Boolean = true

    override fun start(keyword: String) {
        _detected.value = null
    }

    override fun stop() {
        _detected.value = null
    }

    fun simulateWake(keyword: String) {
        _detected.value = keyword
    }
}
