package com.voxdrive.voice.engine

interface TtsEngine {
    fun speak(text: String, onDone: (() -> Unit)? = null)
    fun stop()
    fun setRate(rate: Float)
    fun isSpeaking(): Boolean
    fun shutdown()
}
