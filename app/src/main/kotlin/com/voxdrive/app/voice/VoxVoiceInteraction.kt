package com.voxdrive.app.voice

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import dagger.hilt.android.AndroidEntryPoint

/**
 * Session d'interaction vocale : se contente de réveiller le service
 * d'écoute existant (VoxVoiceService) puis se referme immédiatement.
 * Aucune interface n'est dessinée : l'assistant reste entièrement vocal.
 */
class VoxVoiceInteractionSession(sessionContext: android.content.Context) :
    VoiceInteractionSession(sessionContext) {

    override fun onPrepareShow(args: Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        getContext().startService(
            Intent(getContext(), VoxVoiceService::class.java).setAction(VoxVoiceService.ACTION_LISTEN),
        )
        hide()
    }
}

@AndroidEntryPoint
class VoxVoiceInteractionSessionService : VoiceInteractionSessionService() {

    override fun onNewSession(args: Bundle?): VoiceInteractionSession =
        VoxVoiceInteractionSession(this)
}

/**
 * Point d'entrée du rôle d'assistant vocal par défaut (ROLE_VOICE_INTERACTION).
 * L'activation reste entièrement sous le contrôle de l'utilisateur via les
 * réglages système ; l'application ne modifie jamais ce réglage seule.
 */
@AndroidEntryPoint
class VoxVoiceInteractionService : android.service.voice.VoiceInteractionService()
