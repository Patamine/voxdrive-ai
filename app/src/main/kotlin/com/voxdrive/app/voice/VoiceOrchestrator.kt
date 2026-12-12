package com.voxdrive.app.voice

import com.voxdrive.ai.conversation.ConversationContext
import com.voxdrive.ai.conversation.ConversationEngine
import com.voxdrive.ai.conversation.ConversationStep
import com.voxdrive.app.intents.IntentRouter
import com.voxdrive.core.data.HistoryRepository
import com.voxdrive.core.data.SettingsRepository
import com.voxdrive.core.model.AssistantState
import com.voxdrive.feature.driving.DrivingModeManager
import com.voxdrive.voice.engine.SpeechEngine
import com.voxdrive.voice.engine.SpeechEvent
import com.voxdrive.voice.engine.TtsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Boucle principale : écoute → transcription → conversation → confirmation
 * → exécution déterministe → synthèse. L'interruption par l'utilisateur
 * coupe immédiatement la synthèse (barge-in).
 */
@Singleton
class VoiceOrchestrator @Inject constructor(
    private val speechEngine: SpeechEngine,
    private val tts: TtsEngine,
    private val conversation: ConversationEngine,
    private val router: IntentRouter,
    private val settings: SettingsRepository,
    private val history: HistoryRepository,
    private val driving: DrivingModeManager,
) {
    private val _state = MutableStateFlow(AssistantState.IDLE)
    val state: StateFlow<AssistantState> = _state.asStateFlow()

    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _response = MutableStateFlow("")
    val response: StateFlow<String> = _response.asStateFlow()

    fun start(scope: CoroutineScope) {
        driving.start(scope)
        scope.launch {
            settings.settings.first().let { tts.setRate(it.speechRate) }
        }
        scope.launch {
            speechEngine.events.collect { event -> onSpeechEvent(event, scope) }
        }
    }

    fun startListening() {
        if (tts.isSpeaking()) {
            tts.stop()
        }
        val language = kotlinx.coroutines.runBlocking { settings.settings.first().languageTag }
        _state.value = AssistantState.LISTENING
        speechEngine.startListening(language)
    }

    fun stopListening() {
        speechEngine.stopListening()
        _state.value = AssistantState.IDLE
    }

    fun stopEverything() {
        tts.stop()
        speechEngine.stopListening()
        conversation.reset()
        _state.value = AssistantState.IDLE
    }

    private fun onSpeechEvent(event: SpeechEvent?, scope: CoroutineScope) {
        when (event) {
            is SpeechEvent.PartialTranscript -> _transcript.value = event.text
            is SpeechEvent.FinalTranscript -> handleUtterance(event.text, scope)
            is SpeechEvent.Error -> {
                _state.value = AssistantState.UNAVAILABLE
                _response.value = event.spokenMessage
                tts.speak(event.spokenMessage)
                _state.value = AssistantState.IDLE
            }
            else -> Unit
        }
    }

    fun handleUtterance(utterance: String, scope: CoroutineScope) {
        _state.value = AssistantState.PROCESSING
        _transcript.value = utterance
        scope.launch {
            val userSettings = settings.settings.first()
            val effective = userSettings.customCommands[utterance.trim().lowercase()] ?: utterance
            val context = ConversationContext(
                driving = driving.driving.value,
                vehicleStopped = driving.vehicleStopped.value,
                lastReceivedText = com.voxdrive.feature.messaging.NotificationRegistry.lastMessageText,
                cloudAllowed = userSettings.cloudAiConsent,
            )
            val step = conversation.handle(effective, context)
            render(step, effective, scope)
        }
    }

    private suspend fun render(step: ConversationStep, utterance: String, scope: CoroutineScope) {
        when (step) {
            is ConversationStep.Speak -> {
                speak(step.text)
            }
            is ConversationStep.AskInput -> {
                _state.value = AssistantState.LISTENING
                val language = settings.settings.first().languageTag
                tts.speak(step.question) {
                    speechEngine.startListening(language)
                }
            }
            is ConversationStep.Confirm -> {
                _state.value = AssistantState.AWAITING_CONFIRMATION
                val language = settings.settings.first().languageTag
                tts.speak("${step.summary}. Est-ce que je le fais ?") {
                    speechEngine.startListening(language)
                }
            }
            is ConversationStep.Execute -> {
                _state.value = AssistantState.ACTING
                val outcome = runCatching { router.execute(step.intent) }
                    .getOrElse { "Une erreur est survenue pendant l'action." }
                history.record(utterance, step.intent::class.simpleName ?: "Unknown", outcome)
                speak(outcome)
            }
            ConversationStep.Rejected -> speak("Très bien, je n'ai rien fait.")
        }
    }

    private suspend fun speak(text: String) {
        _response.value = text
        tts.speak(text) {
            _state.value = AssistantState.IDLE
        }
        _state.value = AssistantState.DONE
    }

}
