package com.voxdrive.voice.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidTtsEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : TtsEngine {

    private val ready = AtomicBoolean(false)
    private var tts: TextToSpeech? = null
    private var rate: Float = 1.0f
    private val pendingDone = mutableMapOf<String, () -> Unit>()

    private val initListener = TextToSpeech.OnInitListener { status ->
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.FRENCH
            ready.set(true)
        }
    }

    init {
        tts = TextToSpeech(context, initListener)
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                utteranceId?.let { id -> pendingDone.remove(id)?.invoke() }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                utteranceId?.let { id -> pendingDone.remove(id)?.invoke() }
            }
        })
    }

    override fun speak(text: String, onDone: (() -> Unit)?) {
        if (!ready.get()) {
            onDone?.invoke()
            return
        }
        tts?.setSpeechRate(rate)
        val id = UUID.randomUUID().toString()
        if (onDone != null) {
            synchronized(pendingDone) { pendingDone[id] = onDone }
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    override fun stop() {
        tts?.stop()
        synchronized(pendingDone) { pendingDone.clear() }
    }

    override fun setRate(rate: Float) {
        this.rate = rate.coerceIn(0.5f, 2.0f)
    }

    override fun isSpeaking(): Boolean = tts?.isSpeaking == true

    override fun shutdown() {
        tts?.shutdown()
        tts = null
        ready.set(false)
    }
}
