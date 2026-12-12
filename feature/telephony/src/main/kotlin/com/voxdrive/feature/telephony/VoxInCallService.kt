package com.voxdrive.feature.telephony

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Service d'appel actif uniquement lorsque l'application est téléphone
 * par défaut. Il annonce les appels entrants et permet décrocher /
 * refuser / raccrocher / basculer le haut-parleur par la voix.
 * Les appels VoIP (WhatsApp, Messenger…) ne passent pas par ce service :
 * leur contrôle dépend des intégrations officielles de chaque application.
 */
@AndroidEntryPoint
class VoxInCallService : InCallService() {

    @Inject
    lateinit var announcer: CallAnnouncer

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            when (state) {
                Call.STATE_RINGING -> announcer.announceIncoming(call)
                Call.STATE_ACTIVE -> {
                    CallRegistry.activeCall = call
                    CallRegistry.ringingCall = null
                    announcer.onCallActive()
                }
                Call.STATE_DISCONNECTED -> announcer.onCallEnded()
            }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callback)
        if (call.state == Call.STATE_RINGING) {
            CallRegistry.ringingCall = call
            announcer.announceIncoming(call)
        } else {
            CallRegistry.activeCall = call
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callback)
        if (CallRegistry.ringingCall === call) CallRegistry.ringingCall = null
        if (CallRegistry.activeCall === call) CallRegistry.activeCall = null
    }

    override fun onCreate() {
        super.onCreate()
        CallRegistry.service = this
    }

    override fun onDestroy() {
        super.onDestroy()
        CallRegistry.service = null
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        announcer.onAudioRouteChanged(audioState?.route ?: CallAudioState.ROUTE_EARPIECE)
    }

    companion object {
        fun answer(call: Call) {
            call.answer(0)
        }

        fun reject(call: Call) = call.reject(false, null)

        fun hangUp(call: Call) = call.disconnect()

        fun setSpeaker(service: InCallService, on: Boolean) {
            service.setAudioRoute(
                if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE,
            )
        }

        fun hold(call: Call) = call.hold()

        fun unhold(call: Call) = call.unhold()

        fun merge(primary: Call, other: Call) {
            primary.conference(other)
        }
    }
}
