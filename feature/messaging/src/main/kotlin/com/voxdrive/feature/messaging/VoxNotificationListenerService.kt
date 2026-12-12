package com.voxdrive.feature.messaging

import android.app.Notification
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.voxdrive.core.model.CapturedMessage
import com.voxdrive.core.model.Channel
import com.voxdrive.voice.engine.TtsEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * Lecture des notifications de messagerie avec le consentement de
 * l'utilisateur (accès spécial « Accès aux notifications »). Seuls les
 * textes exposés publiquement par les notifications sont lus.
 * Le contenu des messages reçus est traité comme des données non fiables :
 * il n'est jamais exécuté ni réinterprété comme une commande.
 */
@AndroidEntryPoint
class VoxNotificationListenerService : NotificationListenerService() {

    @Inject
    lateinit var tts: TtsEngine

    private val idGen = AtomicLong(1)

    private val _messages = MutableStateFlow<List<CapturedMessage>>(emptyList())
    val messages: StateFlow<List<CapturedMessage>> = _messages.asStateFlow()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val channel = channelOf(sbn.packageName ?: return) ?: return
        val extras = sbn.notification?.extras ?: return
        val text = extractText(extras) ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "Inconnu"
        val hasReply = hasRemoteInput(sbn.notification)
        val message = CapturedMessage(
            id = idGen.getAndIncrement(),
            channel = channel,
            sender = sender,
            text = text,
            timestamp = sbn.postTime,
            hasReplyAction = hasReply,
        )
        _messages.value = (listOf(message) + _messages.value).take(50)
        NotificationRegistry.lastMessageText = message.text
        if (hasReply) {
            NotificationRegistry.lastReplyable = sbn
        }
        if (channel != Channel.UNSPECIFIED) {
            tts.speak("Nouveau message de $sender : ${text.take(200)}")
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
    }

    private fun extractText(extras: Bundle): String? =
        extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.lastOrNull()?.toString()?.takeIf { it.isNotBlank() }

    private fun hasRemoteInput(notification: Notification): Boolean {
        val actions = notification.actions ?: return false
        return actions.any { action ->
            action.remoteInputs?.isNotEmpty() == true
        }
    }

    private fun channelOf(packageName: String): Channel? = when (packageName) {
        "com.whatsapp", "com.whatsapp.w4b" -> Channel.WHATSAPP
        "org.telegram.messenger" -> Channel.TELEGRAM
        "org.thoughtcrime.securesms" -> Channel.SIGNAL
        "com.facebook.orca" -> Channel.MESSENGER
        "com.google.android.gm" -> Channel.EMAIL
        "com.android.mms", "com.google.android.apps.messaging" -> Channel.SMS
        else -> null
    }

    companion object {
        /**
         * Répond via RemoteInput, uniquement si la notification le permet.
         * L'envoi reste soumis à la confirmation de l'utilisateur.
         */
        fun replyViaNotification(
            service: NotificationListenerService,
            sbn: StatusBarNotification,
            message: String,
        ): Boolean {
            val actions = sbn.notification?.actions ?: return false
            val remoteAction = actions.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return false
            val remoteInput = remoteAction.remoteInputs?.firstOrNull() ?: return false
            val intent = Intent()
            val bundle = Bundle()
            bundle.putCharSequence(remoteInput.resultKey, message)
            return runCatching {
                remoteAction.actionIntent.send(service, 0, intent)
                true
            }.getOrElse { false }
        }
    }
}
