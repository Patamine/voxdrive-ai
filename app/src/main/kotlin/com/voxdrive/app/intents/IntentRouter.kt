package com.voxdrive.app.intents

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.voxdrive.core.common.VoxResult
import com.voxdrive.core.model.CapturedMessage
import com.voxdrive.core.model.VoxIntent
import com.voxdrive.feature.contacts.ContactMatch
import com.voxdrive.feature.contacts.ContactMatcher
import com.voxdrive.feature.contacts.ContactRepository
import com.voxdrive.core.data.SettingsRepository
import com.voxdrive.feature.device.DeviceController
import com.voxdrive.feature.driving.DrivingModeManager
import com.voxdrive.feature.media.MediaCommandController
import com.voxdrive.feature.messaging.NotificationRegistry
import com.voxdrive.feature.messaging.SmsController
import com.voxdrive.feature.messaging.VoxNotificationListenerService
import com.voxdrive.feature.telephony.CallController
import com.voxdrive.feature.telephony.CallRegistry
import com.voxdrive.feature.telephony.VoxInCallService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Moteur déterministe d'exécution. Le modèle de langage ne touche jamais à
 * cette classe : il ne produit que des [VoxIntent], validés en amont par la
 * ConfirmationPolicy. Aucune action inconnue n'est exécutée.
 */
@Singleton
class IntentRouter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val callController: CallController,
    private val contacts: ContactRepository,
    private val settings: SettingsRepository,
    private val sms: SmsController,
    private val device: DeviceController,
    private val media: MediaCommandController,
    private val driving: DrivingModeManager,
    private val sendFileController: com.voxdrive.feature.messaging.SendFileController,
    private val calendar: com.voxdrive.feature.device.CalendarController,
    private val translator: com.voxdrive.ai.conversation.TranslationGateway,
    private val ambiguity: AmbiguityRegistry,
) {

    suspend fun execute(intent: VoxIntent): String = when (intent) {
        is VoxIntent.CallContact -> callContact(intent.name)
        is VoxIntent.CallNumber -> when (val r = callController.placeCall(intent.number)) {
            is VoxResult.Success -> "J'appelle le ${intent.number}."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        VoxIntent.Redial -> {
            val number = contacts.lastDialedNumber()
            if (number == null) {
                "Je n'ai pas accès au journal d'appels. Je peux ouvrir le clavier à la place."
            } else {
                when (val r = callController.placeCall(number)) {
                    is VoxResult.Success -> "Je rappelle le $number."
                    is VoxResult.Failure -> r.error.spokenMessage
                }
            }
        }
        VoxIntent.AnswerCall -> {
            val call = CallRegistry.ringingCall
            if (call != null && CallRegistry.service != null) {
                VoxInCallService.answer(call)
                "J'ai décroché."
            } else {
                "Pour décrocher par la voix, je dois être le téléphone par défaut. Vous pouvez décrocher depuis votre kit Bluetooth."
            }
        }
        VoxIntent.RejectCall -> {
            val call = CallRegistry.ringingCall
            if (call != null) {
                VoxInCallService.reject(call)
                "Appel refusé."
            } else {
                "Aucun appel en attente."
            }
        }
        VoxIntent.HangUp -> {
            val call = CallRegistry.activeCall
            if (call != null) {
                VoxInCallService.hangUp(call)
                "J'ai raccroché."
            } else {
                "Aucun appel en cours."
            }
        }
        VoxIntent.ToggleSpeaker -> {
            val call = CallRegistry.activeCall
            val service = CallRegistry.service
            if (call != null && service != null) {
                VoxInCallService.setSpeaker(service, true)
                "Haut-parleur activé."
            } else {
                "La bascule du haut-parleur nécessite le rôle de téléphone par défaut."
            }
        }
        VoxIntent.HoldCall -> {
            val call = CallRegistry.activeCall
            if (call != null) {
                VoxInCallService.hold(call)
                CallRegistry.heldCall = call
                CallRegistry.activeCall = null
                "Appel mis en attente."
            } else {
                "Aucun appel actif à mettre en attente."
            }
        }
        VoxIntent.ResumeCall -> {
            val call = CallRegistry.heldCall
            if (call != null) {
                VoxInCallService.unhold(call)
                CallRegistry.heldCall = null
                CallRegistry.activeCall = call
                "Je reprends l'appel en attente."
            } else {
                "Aucun appel en attente."
            }
        }
        VoxIntent.MergeCalls -> {
            val service = CallRegistry.service
            val active = CallRegistry.activeCall
            val held = CallRegistry.heldCall
            if (service != null && active != null && held != null) {
                VoxInCallService.merge(active, held)
                "Je fusionne les deux appels en conférence."
            } else {
                "La fusion nécessite deux appels simultanés et le rôle de téléphone par défaut."
            }
        }
        is VoxIntent.SendFile -> sendFile(intent)
        is VoxIntent.SendMessage -> sendMessage(intent)
        is VoxIntent.ReplyLast -> sendMessage(
            VoxIntent.SendMessage(
                channel = com.voxdrive.core.model.Channel.UNSPECIFIED,
                recipient = null,
                content = intent.content,
            ),
        )
        is VoxIntent.ReplyNotification -> replyToLast(intent.content ?: "")
        is VoxIntent.ReadMessages -> readMessages(intent.channelName())
        VoxIntent.ReadNotifications -> readNotifications()
        is VoxIntent.OpenApp -> when (val r = device.openApp(intent.appName)) {
            is VoxResult.Success -> "J'ouvre ${r.value}."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        is VoxIntent.SetVolume -> when (val r = device.setVolume(intent.up, intent.percent)) {
            is VoxResult.Success -> "Volume à ${r.value} pour cent."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        is VoxIntent.Torch -> when (val r = device.setTorch(intent.on)) {
            is VoxResult.Success -> if (r.value) "Lampe torche allumée." else "Lampe torche éteinte."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        VoxIntent.Battery -> device.batteryPercent()?.let { "Batterie à $it pour cent." }
            ?: "Je n'arrive pas à lire le niveau de batterie."
        VoxIntent.CurrentTime -> "Il est ${device.currentTime()}."
        VoxIntent.CurrentDate -> "Nous sommes le ${device.currentDate()}."
        is VoxIntent.SetAlarm -> when (val r = device.setAlarm(intent.hour, intent.minute)) {
            is VoxResult.Success -> "Alarme créée."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        is VoxIntent.SetTimer -> when (val r = device.setTimer(intent.seconds)) {
            is VoxResult.Success -> "Minuteur lancé."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        is VoxIntent.Navigate -> navigate(intent.destination ?: "")
        VoxIntent.NavigateNextAppointment -> navigateToNextAppointment()
        VoxIntent.ReadAppointments -> readAppointments()
        is VoxIntent.Reformulate -> "La reformulation est gérée dans la conversation en cours."
        VoxIntent.ReadScreen -> {
            val text = com.voxdrive.app.accessibility.VoxAccessibilityService.readScreenText()
            text ?: "Je ne peux pas lire l'écran. Activez VoxDrive dans les réglages d'accessibilité."
        }
        is VoxIntent.TapElement -> {
            if (com.voxdrive.app.accessibility.VoxAccessibilityService.tapByLabel(intent.label)) {
                "J'ai appuyé sur ${intent.label}."
            } else {
                "Je n'ai pas trouvé « ${intent.label} » à l'écran, ou le service d'accessibilité est désactivé."
            }
        }
        is VoxIntent.ScrollScreen -> {
            if (com.voxdrive.app.accessibility.VoxAccessibilityService.scroll(intent.down)) {
                if (intent.down) "J'ai défilé vers le bas." else "J'ai remonté la page."
            } else {
                "Le défilement n'est pas possible ici, ou le service d'accessibilité est désactivé."
            }
        }
        is VoxIntent.TranslateDraft -> translateDraft(intent)
        VoxIntent.SummarizeMessages -> summarizeMessages()
        is VoxIntent.MediaControl -> when (val r = media.execute(intent.action)) {
            is VoxResult.Success -> "C'est fait."
            is VoxResult.Failure -> r.error.spokenMessage
        }
        is VoxIntent.DrivingMode -> {
            driving.setDriving(intent.on)
            settings.setDrivingMode(intent.on)
            if (intent.on) "Mode conduite activé. Je suis à votre écoute." else "Mode conduite désactivé."
        }
        VoxIntent.Help ->
            "Je sais appeler un contact ou un numéro, envoyer des SMS, ouvrir des applications, lire les notifications, régler le volume, la lampe torche, donner l'heure et la batterie, créer des alarmes, lancer la navigation et contrôler la musique."
        VoxIntent.Stop, is VoxIntent.Unknown -> "Je ne peux pas exécuter cette demande."
    }

    private fun sendFile(intent: VoxIntent.SendFile): String {
        val controller = sendFileController
        return when (intent.kind) {
            com.voxdrive.core.model.FileKind.POSITION -> {
                runCatching {
                    context.startActivity(controller.buildLocationIntent())
                    "J'ai ouvert le partage de position. Choisissez la durée d'écran, puis confirmez l'envoi${intent.recipient?.let { " à $it" } ?: ""}."
                }.getOrElse {
                    "Aucune application de cartographie compatible n'est installée."
                }
            }
            com.voxdrive.core.model.FileKind.DOCUMENT -> when (val r = controller.recentDocument(null)) {
                is VoxResult.Success -> {
                    runCatching {
                        context.startActivity(controller.buildShareIntent(r.value, "application/pdf"))
                        "J'ai préparé l'envoi du dernier document${intent.recipient?.let { " à $it" } ?: ""}. Validez l'envoi à l'écran."
                    }.getOrElse {
                        "Aucune application compatible pour partager ce document."
                    }
                }
                is VoxResult.Failure -> r.error.spokenMessage
            }
            else -> when (val r = controller.latestMedia(intent.kind)) {
                is VoxResult.Success -> {
                    runCatching {
                        context.startActivity(
                            controller.buildShareIntent(
                                r.value,
                                if (intent.kind == com.voxdrive.core.model.FileKind.PHOTO) "image/*" else "video/*",
                            ),
                        )
                        "J'ai préparé l'envoi de la dernière ${intent.kind.displayName}${intent.recipient?.let { " à $it" } ?: ""}. Validez l'envoi à l'écran."
                    }.getOrElse {
                        "Aucune application compatible pour partager ce fichier."
                    }
                }
                is VoxResult.Failure -> r.error.spokenMessage
            }
        }
    }

    private suspend fun callContact(name: String): String {        val contactList = contacts.loadContacts()
        val userSettings = settings.settings.first()
        val match = ContactMatcher.match(name, contactList, nicknames = userSettings.nicknames)
        return when (match) {
            is ContactMatch.Unique -> {
                ambiguity.clear()
                when (val r = callController.placeCall(match.number)) {
                    is VoxResult.Success -> "J'appelle ${match.contact.displayName} sur son ${match.contact.numbers.firstOrNull { it.number == match.number }?.kind ?: "numéro"}."
                    is VoxResult.Failure -> r.error.spokenMessage
                }
            }
            is ContactMatch.Ambiguous -> {
                val names = match.candidates.take(3).map { it.displayName }
                ambiguity.store(names)
                "Plusieurs contacts correspondent : ${names.joinToString(", ")}. Lequel voulez-vous ?"
            }
            ContactMatch.NotFound -> {
                ambiguity.clear()
                "Je n'ai pas trouvé de contact pour $name."
            }
        }
    }

    private suspend fun sendMessage(intent: VoxIntent.SendMessage): String {
        val content = com.voxdrive.core.security.InputSanitizer.sanitizeContent(intent.content ?: "")
        return when (intent.channel) {
            com.voxdrive.core.model.Channel.SMS -> sendSmsTo(intent.recipient ?: "", content)
            null, com.voxdrive.core.model.Channel.UNSPECIFIED -> {
                val number = resolveNumber(intent.recipient ?: "")
                if (number != null) {
                    openSmsApp(number, content)
                } else {
                    "Pour l'instant, j'envoie les SMS. Les envois via les autres applications seront disponibles avec leurs intégrations officielles."
                }
            }
            else -> "${intent.channel!!.displayName} ne propose pas d'API publique d'envoi vocal fiable. Je peux préparer le message à l'écran dans l'application."
        }
    }

    private suspend fun sendSmsTo(recipient: String, content: String): String {
        val number = resolveNumber(recipient)
            ?: return "Je n'ai pas trouvé de contact pour $recipient."
        return when (val r = sms.send(number, content) {}) {
            is VoxResult.Success -> "SMS envoyé à $recipient."
            is VoxResult.Failure -> r.error.spokenMessage
        }
    }

    private fun openSmsApp(number: String, content: String): String {
        context.startActivity(sms.prepareIntent(number, content))
        return "J'ai préparé votre message dans l'application SMS. Cette version nécessite une validation à l'écran."
    }

    private suspend fun resolveNumber(name: String): String? {
        if (name.isEmpty()) return null
        val contactList = contacts.loadContacts()
        val userSettings = settings.settings.first()
        return when (val match = ContactMatcher.match(name, contactList, userSettings.nicknames)) {
            is ContactMatch.Unique -> match.number
            else -> null
        }
    }

    private fun replyToLast(content: String): String {
        val sbn = NotificationRegistry.lastReplyable
        if (sbn == null) {
            return "Je n'ai pas de message récent auquel répondre."
        }
        val answered = VoxNotificationListenerService.replyViaNotification(
            getNotificationService(),
            sbn,
            content,
        )
        return if (answered) "Réponse transmise." else "Cette application n'accepte pas la réponse par notification. Je peux ouvrir l'application à la place."
    }

    private fun getNotificationService(): android.service.notification.NotificationListenerService {
        val instance = notificationServiceInstance
        if (instance != null) return instance
        throw IllegalStateException("NotificationListener non connecté")
    }

    @Volatile
    private var notificationServiceInstance: VoxNotificationListenerService? = null

    fun bindNotificationService(service: VoxNotificationListenerService) {
        notificationServiceInstance = service
    }

    fun unbindNotificationService() {
        notificationServiceInstance = null
    }

    private suspend fun readMessages(channel: String?): String {
        val messages = notificationServiceInstance?.messages?.value ?: emptyList()
        if (messages.isEmpty()) {
            return "Je n'ai aucun message récent. Vérifiez que l'accès aux notifications est activé."
        }
        val filtered = channel?.let { c -> messages.filter { it.channel.name.equals(c, true) } } ?: messages
        if (filtered.isEmpty()) return "Aucun message $channel récent."
        return filtered.take(3).joinToString(". ") { "${it.sender} dit : ${it.text.take(120)}" }
    }

    private suspend fun readNotifications(): String {
        val messages = notificationServiceInstance?.messages?.value ?: emptyList()
        if (messages.isEmpty()) {
            return "Aucune notification de messagerie récente."
        }
        return messages.take(3).joinToString(". ") { "${it.sender} : ${it.text.take(100)}" }
    }

    private suspend fun navigate(rawDestination: String): String {
        val destination = resolveFavorite(rawDestination)
        if (destination == null) {
            return "Je ne connais pas encore cette adresse. Enregistrez-la dans les paramètres, puis réessayez."
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(destination)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            "Je lance la navigation vers $destination."
        }.getOrElse {
            "Aucune application de navigation compatible n'est installée."
        }
    }

    private suspend fun resolveFavorite(rawDestination: String): String? {
        val t = rawDestination.lowercase()
        val userSettings = settings.settings.first()
        return when {
            ("maison" in t || "domicile" in t || "chez moi" in t) ->
                userSettings.homeAddress.ifBlank { null }
            ("travail" in t || "bureau" in t) ->
                userSettings.workAddress.ifBlank { null }
            else -> rawDestination
        }
    }

    private suspend fun translateDraft(intent: VoxIntent.TranslateDraft): String {
        val content = intent.content ?: return "Je n'ai pas de message à traduire."
        val code = SPOKEN_LANGUAGE_CODES[intent.language.lowercase()] ?: intent.language.lowercase()
        return translator.translate(content, code).fold(
            onSuccess = { "En ${intent.language} : $it" },
            onFailure = {
                "La traduction a échoué. Les modèles de langue se téléchargent une première " +
                    "fois en ligne, puis fonctionnent hors connexion. Réessayez."
            },
        )
    }

    private fun summarizeMessages(): String {
        val messages = notificationServiceInstance?.messages?.value ?: emptyList()
        if (messages.isEmpty()) {
            return "Je n'ai aucun message récent. Vérifiez que l'accès aux notifications est activé."
        }
        return com.voxdrive.ai.conversation.MessageSummarizer.summarize(
            messages.map { com.voxdrive.ai.conversation.MessageSummarizer.Message(it.sender, it.text) },
        )
    }

    private fun navigateToNextAppointment(): String {
        return when (val r = calendar.nextWithLocation()) {
            is VoxResult.Success -> {
                val appointment = r.value
                val intent = Intent(Intent.ACTION_VIEW, calendar.geoUri(appointment.location!!))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching {
                    context.startActivity(intent)
                    "Navigation vers ${appointment.title} à ${appointment.location}."
                }.getOrElse {
                    "Aucune application de navigation compatible n'est installée."
                }
            }
            is VoxResult.Failure -> r.error.spokenMessage
        }
    }

    private fun readAppointments(): String {
        return when (val r = calendar.nextAppointments()) {
            is VoxResult.Success ->
                r.value.take(3).joinToString(". ") { calendar.spokenSummary(it) }
            is VoxResult.Failure -> r.error.spokenMessage
        }
    }

    private companion object {
        val SPOKEN_LANGUAGE_CODES = mapOf(
            "anglais" to "en",
            "espagnol" to "es",
            "arabe" to "ar",
            "allemand" to "de",
            "italien" to "it",
            "francais" to "fr",
            "français" to "fr",
            "portugais" to "pt",
        )
    }

    private fun VoxIntent.ReadMessages.channelName(): String? = this.channel?.name

    private fun VoxIntent.SendMessage.channelName(): String? = this.channel?.name
}
