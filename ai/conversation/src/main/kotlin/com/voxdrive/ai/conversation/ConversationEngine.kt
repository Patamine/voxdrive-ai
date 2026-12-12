package com.voxdrive.ai.conversation

import com.voxdrive.ai.nlu.IntentParser
import com.voxdrive.ai.nlu.UtteranceType
import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.FileKind
import com.voxdrive.core.model.VoxIntent
import com.voxdrive.core.security.ConfirmationPolicy
import com.voxdrive.core.security.DrivingRestrictions
import com.voxdrive.core.security.InputSanitizer

/**
 * Moteur de conversation déterministe : gère les tours multiples,
 * les confirmations, les corrections et les références contextuelles
 * (« lui », « le dernier message »). Toute exécution passe par [ConversationStep.Execute]
 * et reste soumise à la ConfirmationPolicy côté application.
 */
class ConversationEngine(
    private val parser: IntentParser,
    private val ambiguityResolver: ((String) -> String?)? = null,
    private val llmGateway: com.voxdrive.ai.nlu.LlmGateway? = null,
) {

    private var pending: VoxIntent? = null
    private var awaitingConfirmation = false
    private var lastSpokenContent: String? = null

    suspend fun handle(utterance: String, context: ConversationContext): ConversationStep {
        val clean = utterance.trim()
        if (clean.isEmpty()) {
            return ConversationStep.Speak("Je ne vous ai pas entendu. Pouvez-vous répéter ?")
        }

        if (awaitingConfirmation) {
            val step = handleWhileAwaiting(clean)
            if (step != null) return step
        }

        val resolvedContact = ambiguityResolver?.invoke(clean)
        val effectiveUtterance = if (resolvedContact != null) "appelle $resolvedContact" else clean
        var result = parser.parse(effectiveUtterance)
        if (result.intent is VoxIntent.Unknown && context.cloudAllowed && llmGateway != null) {
            llmGateway.parse(clean, contextHint(context))?.let { result = it }
        }

        val currentPending = pending
        if (currentPending != null && !awaitingConfirmation &&
            result.type == UtteranceType.COMMAND && result.intent is VoxIntent.Unknown
        ) {
            return fillPendingSlot(currentPending, InputSanitizer.sanitizeSlot(clean) ?: clean, context)
        }

        val intent = resolveReferences(result.intent, context)

        return when (result.type) {
            UtteranceType.CANCELLATION -> {
                pending = null
                awaitingConfirmation = false
                ConversationStep.Speak("Très bien, j'annule.")
            }
            UtteranceType.CORRECTION -> applyCorrection(clean)
            UtteranceType.CONFIRMATION -> {
                val target = pending
                if (target != null) {
                    awaitingConfirmation = false
                    ConversationStep.Execute(target, spokenResponse = "C'est parti.")
                } else {
                    ConversationStep.Speak("Que souhaitez-vous que je fasse exactement ?")
                }
            }
            UtteranceType.DICTATION, UtteranceType.CLARIFICATION ->
                ConversationStep.Speak("Que dois-je faire de ce texte ?")
            UtteranceType.COMMAND, UtteranceType.QUESTION -> route(intent, context)
        }
    }

    fun reset() {
        pending = null
        awaitingConfirmation = false
        lastSpokenContent = null
    }

    fun onExecuted(intent: VoxIntent) {
        pending = null
        awaitingConfirmation = false
    }

    private fun handleWhileAwaiting(clean: String): ConversationStep? {
        val normalized = clean.lowercase()
        val target = pending
        if (target == null) {
            awaitingConfirmation = false
            return null
        }
        return when {
            normalized in setOf("oui", "ouais", "vas-y", "vas y", "confirme", "je confirme", "d'accord", "d accord", "envoie", "envoie-le", "envoie le", "valide") -> {
                awaitingConfirmation = false
                ConversationStep.Execute(target, spokenResponse = "C'est parti.")
            }
            normalized in setOf("non", "annule", "stop", "n'envoie pas", "n envoie pas", "abandonne") -> {
                pending = null
                awaitingConfirmation = false
                ConversationStep.Speak("Annulé.")
            }
            else -> {
                awaitingConfirmation = false
                null
            }
        }
    }

    private fun resolveReferences(intent: VoxIntent, context: ConversationContext): VoxIntent = when (intent) {
        is VoxIntent.ReplyLast -> VoxIntent.SendMessage(
            channel = context.lastChannel ?: Channel.UNSPECIFIED,
            recipient = context.lastSender,
            content = intent.content,
        )
        else -> intent
    }

    private fun applyCorrection(rawUtterance: String): ConversationStep {
        val utterance = rawUtterance.lowercase()
        val target = pending
        if (target is VoxIntent.SendMessage) {
            val content = target.content
            val updated = when {
                utterance.contains("annule le dernier mot") || utterance.contains("supprime le dernier mot") ->
                    content?.trim()?.substringBeforeLast(' ', missingDelimiterValue = "")?.trim()
                utterance.startsWith("remplace ") -> {
                    val parts = utterance.removePrefix("remplace ").split(" par ", limit = 2)
                    if (parts.size == 2 && content != null) {
                        content.replace(parts[0].trim(), parts[1].trim())
                    } else {
                        content
                    }
                }
                else -> content
            }
            pending = target.copy(content = updated)
            return ConversationStep.Speak(
                if (updated.isNullOrEmpty()) "Il n'y a plus rien à envoyer." else "Le message devient : $updated. Voulez-vous l'envoyer ?",
            )
        }
        return ConversationStep.Speak("Il n'y a rien en cours à corriger.")
    }

    private fun fillPendingSlot(pendingIntent: VoxIntent, answer: String, context: ConversationContext): ConversationStep {
        if (pendingIntent is VoxIntent.SendMessage) {
            val updated = if (pendingIntent.recipient == null) {
                pendingIntent.copy(recipient = answer)
            } else {
                pendingIntent.copy(content = InputSanitizer.sanitizeContent(answer))
            }
            pending = updated
            return route(updated, context)
        }
        if (pendingIntent is VoxIntent.ReplyNotification && pendingIntent.content == null) {
            val updated = pendingIntent.copy(content = InputSanitizer.sanitizeContent(answer))
            pending = updated
            return route(updated, context)
        }
        pending = null
        return ConversationStep.Speak("J'ai perdu le fil. Que souhaitez-vous faire ?")
    }

    private fun route(intent: VoxIntent, context: ConversationContext): ConversationStep {
        if (intent is VoxIntent.Unknown) {
            return ConversationStep.Speak(
                "Je n'ai pas compris cette demande. Pour l'instant, je sais appeler, envoyer des messages, ouvrir des applications et contrôler le téléphone.",
            )
        }

        val restriction = DrivingRestrictions.decide(intent, context.driving, context.vehicleStopped)
        if (restriction == DrivingRestrictions.Decision.DEFER) {
            return ConversationStep.Speak(DrivingRestrictions.deferMessage())
        }

        if (intent is VoxIntent.Reformulate) return reformulateDraft(intent.style)
        if (intent is VoxIntent.TranslateDraft) return translateDraft(intent, context)

        val incomplete = completeSlots(intent)
        if (incomplete != null) {
            pending = incomplete.pending
            return ConversationStep.AskInput(incomplete.question, incomplete.pending)
        }

        if (ConfirmationPolicy.requiresConfirmation(intent)) {
            pending = intent
            awaitingConfirmation = true
            return ConversationStep.Confirm(ConfirmationPolicy.describe(intent), intent)
        }

        return ConversationStep.Execute(intent, spokenResponse = defaultResponse(intent))
    }

    private fun contextHint(context: ConversationContext): String =
        buildString {
            if (context.driving) append("mode conduite. ")
            context.lastSender?.let { append("dernier expediteur: $it. ") }
        }

    private fun reformulateDraft(style: String?): ConversationStep {
        val target = pending
        val content = when (target) {
            is VoxIntent.SendMessage -> target.content
            is VoxIntent.ReplyNotification -> target.content
            else -> null
        }
        if (content.isNullOrBlank()) {
            return ConversationStep.Speak("Il n'y a pas de message en cours. Dictez d'abord le message à reformuler.")
        }
        val refined = TextRefiner.refine(content, style)
        when (target) {
            is VoxIntent.SendMessage -> pending = target.copy(content = refined)
            is VoxIntent.ReplyNotification -> pending = target.copy(content = refined)
            else -> Unit
        }
        awaitingConfirmation = true
        return ConversationStep.Speak("Voici la nouvelle version : $refined. Voulez-vous l'envoyer ?")
    }

    private fun translateDraft(intent: VoxIntent.TranslateDraft, context: ConversationContext): ConversationStep {
        val content = intent.content
            ?: (pending as? VoxIntent.SendMessage)?.content
            ?: context.lastReceivedText
        if (content.isNullOrBlank()) {
            return ConversationStep.Speak("Je n'ai pas de message à traduire. Dictez d'abord le message, ou lisez un message reçu.")
        }
        return ConversationStep.Execute(
            intent.copy(content = content),
            spokenResponse = "Je traduis en ${intent.language}.",
        )
    }

    private fun completeSlots(intent: VoxIntent): Incomplete? = when (intent) {
        is VoxIntent.SendFile -> if (intent.recipient == null && intent.kind != FileKind.POSITION) {
            Incomplete(pending = intent, question = "À qui souhaitez-vous l'envoyer ?")
        } else {
            null
        }
        is VoxIntent.SendMessage -> when {
            intent.recipient == null -> Incomplete(
                pending = intent,
                question = "À qui souhaitez-vous envoyer ce message ?",
            )
            intent.content == null -> Incomplete(
                pending = intent,
                question = "Que souhaitez-vous lui dire ?",
            )
            else -> null
        }
        is VoxIntent.ReplyNotification -> if (intent.content == null) {
            Incomplete(pending = intent, question = "Que souhaitez-vous répondre ?")
        } else {
            null
        }
        is VoxIntent.CallNumber -> null
        else -> null
    }

    private fun defaultResponse(intent: VoxIntent): String = when (intent) {
        is VoxIntent.CallContact -> "J'appelle ${intent.name}."
        is VoxIntent.CallNumber -> "Je compose le ${intent.number}."
        VoxIntent.Redial -> "Je rappelle le dernier numéro."
        is VoxIntent.OpenApp -> "J'ouvre ${intent.appName}."
        is VoxIntent.ReadMessages -> "Je lis vos messages ${intent.channel?.displayName ?: ""}."
        is VoxIntent.DrivingMode -> if (intent.on) "Mode conduite activé." else "Mode conduite désactivé."
        VoxIntent.NavigateNextAppointment -> "Je lance la navigation vers votre prochain rendez-vous."
        VoxIntent.ReadAppointments -> "Je consulte vos prochains rendez-vous."
        VoxIntent.SummarizeMessages -> "Je résume vos messages récents."
        VoxIntent.ReadScreen -> "Je lis ce qui est affiché."
        is VoxIntent.TapElement -> "J'appuie sur ${intent.label}."
        is VoxIntent.ScrollScreen -> if (intent.down) "Je défile vers le bas." else "Je remonte."
        else -> "D'accord."
    }

    fun recordDictation(content: String) {
        lastSpokenContent = content
    }

    private data class Incomplete(val pending: VoxIntent, val question: String)
}
