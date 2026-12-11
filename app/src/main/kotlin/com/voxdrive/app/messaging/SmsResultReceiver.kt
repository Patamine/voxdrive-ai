package com.voxdrive.app.messaging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import com.voxdrive.app.VoxApplication
import com.voxdrive.feature.messaging.SmsController
import com.voxdrive.voice.engine.TtsEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SmsResultReceiver : BroadcastReceiver() {

    @Inject
    lateinit var tts: TtsEngine

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SmsController.ACTION_SENT -> {
                when (resultCode) {
                    android.app.Activity.RESULT_OK -> tts.speak("Message envoyé.")
                    SmsManager.RESULT_ERROR_GENERIC_FAILURE -> tts.speak("L'envoi du message a échoué.")
                    SmsManager.RESULT_ERROR_NO_SERVICE -> tts.speak("Pas de réseau mobile pour envoyer le message.")
                    SmsManager.RESULT_ERROR_RADIO_OFF -> tts.speak("La radio mobile est désactivée.")
                    else -> tts.speak("Le message n'a pas pu être envoyé.")
                }
            }
            SmsController.ACTION_DELIVERED -> tts.speak("Message livré.")
        }
    }
}
