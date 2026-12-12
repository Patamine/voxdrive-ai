package com.voxdrive.core.security

import com.voxdrive.core.model.VoxIntent

/**
 * Décide, de façon déterministe, si une intention exige une confirmation
 * vocale explicite avant exécution. Le moteur d'IA ne peut jamais
 * contourner cette validation : elle est appliquée avant tout effet de bord.
 */
object ConfirmationPolicy {

    fun requiresConfirmation(intent: VoxIntent): Boolean = when (intent) {
        is VoxIntent.SendMessage -> true
        is VoxIntent.ReplyLast -> true
        is VoxIntent.ReplyNotification -> true
        is VoxIntent.CallNumber -> true
        is VoxIntent.CallContact -> true
        is VoxIntent.Navigate -> true
        is VoxIntent.SendFile -> true
        is VoxIntent.SetAlarm -> true
        is VoxIntent.SetTimer -> true
        is VoxIntent.ReadNotifications -> false
        is VoxIntent.ReadMessages -> false
        is VoxIntent.Battery, VoxIntent.CurrentTime, VoxIntent.CurrentDate -> false
        is VoxIntent.SetVolume -> false
        is VoxIntent.Torch -> false
        is VoxIntent.MediaControl -> false
        is VoxIntent.OpenApp -> false
        is VoxIntent.DrivingMode -> false
        VoxIntent.AnswerCall, VoxIntent.RejectCall, VoxIntent.HangUp, VoxIntent.ToggleSpeaker,
        VoxIntent.HoldCall, VoxIntent.ResumeCall, VoxIntent.MergeCalls,
        VoxIntent.NavigateNextAppointment, VoxIntent.ReadAppointments,
        VoxIntent.SummarizeMessages, is VoxIntent.Reformulate, is VoxIntent.TranslateDraft,
        VoxIntent.ReadScreen, is VoxIntent.TapElement, is VoxIntent.ScrollScreen,
        VoxIntent.Redial, VoxIntent.Stop, VoxIntent.Help,
        -> false
        is VoxIntent.Unknown -> true
    }

    fun describe(intent: VoxIntent): String = when (intent) {
        is VoxIntent.SendMessage ->
            "Envoyer ${intent.channel?.displayName ?: "un message"} à ${intent.recipient ?: "?"} : « ${intent.content ?: "?"} »"
        is VoxIntent.ReplyLast -> "Répondre au dernier message : « ${intent.content ?: "?"} »"
        is VoxIntent.ReplyNotification -> "Répondre au dernier message reçu : « ${intent.content ?: "?"} »"
        is VoxIntent.CallNumber -> "Appeler le numéro ${intent.number}"
        is VoxIntent.CallContact -> "Appeler ${intent.name}"
        is VoxIntent.Navigate -> "Lancer la navigation vers ${intent.destination ?: "?"}"
        is VoxIntent.SendFile -> "Envoyer ${intent.kind.displayName}${intent.recipient?.let { " à $it" } ?: ""}"
        is VoxIntent.SetAlarm -> "Créer une alarme"
        is VoxIntent.SetTimer -> "Créer un minuteur"
        else -> "Exécuter cette action"
    }
}
