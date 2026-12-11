package com.voxdrive.feature.telephony

import android.telecom.Call
import com.voxdrive.voice.engine.TtsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveCallInfo(
    val callerName: String,
    val number: String,
    val state: Int,
)

@Singleton
class CallAnnouncer @Inject constructor(
    private val tts: TtsEngine,
) {
    private val _incoming = MutableStateFlow<ActiveCallInfo?>(null)
    val incoming: StateFlow<ActiveCallInfo?> = _incoming.asStateFlow()

    private val _active = MutableStateFlow<ActiveCallInfo?>(null)
    val active: StateFlow<ActiveCallInfo?> = _active.asStateFlow()

    private val _audioRoute = MutableStateFlow(CallAudioRoute.EARPIECE)
    val audioRoute: StateFlow<CallAudioRoute> = _audioRoute.asStateFlow()

    fun announceIncoming(call: Call) {
        val name = call.details?.let { details ->
            details.gatewayInfo?.originalAddress?.schemeSpecificPart
                ?: details.handle?.schemeSpecificPart
        } ?: "un numéro inconnu"
        val displayName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() } ?: name
        val info = ActiveCallInfo(displayName, name, call.state)
        _incoming.value = info
        tts.speak("$displayName vous appelle. Dites : réponds, ou refuse.")
    }

    fun onCallActive() {
        _incoming.value = null
    }

    fun onCallEnded() {
        _incoming.value = null
        _active.value = null
        tts.speak("Appel terminé.")
    }

    fun onAudioRouteChanged(route: Int) {
        _audioRoute.value = when (route) {
            4 -> CallAudioRoute.SPEAKER
            2 -> CallAudioRoute.BLUETOOTH
            else -> CallAudioRoute.EARPIECE
        }
    }
}

enum class CallAudioRoute { EARPIECE, BLUETOOTH, SPEAKER }
