package com.voxdrive.core.security

import com.voxdrive.core.model.VoxIntent

/**
 * En mode conduite, les interactions longues ou nécessitant une vérification
 * visuelle sont reportées jusqu'à l'arrêt du véhicule.
 */
object DrivingRestrictions {

    enum class Decision { ALLOW, DEFER, DENY }

    fun decide(intent: VoxIntent, driving: Boolean, vehicleStopped: Boolean): Decision {
        if (!driving) return Decision.ALLOW
        return when (intent) {
            is VoxIntent.SendMessage -> if (vehicleStopped || intent.content?.length?.let { it <= 160 } == true) {
                Decision.ALLOW
            } else {
                Decision.DEFER
            }
            is VoxIntent.ReplyLast, is VoxIntent.ReplyNotification ->
                if (vehicleStopped) Decision.ALLOW else Decision.DEFER
            is VoxIntent.ReadMessages, is VoxIntent.ReadNotifications -> Decision.ALLOW
            is VoxIntent.CallContact, is VoxIntent.CallNumber, VoxIntent.AnswerCall,
            VoxIntent.RejectCall, VoxIntent.HangUp, VoxIntent.Redial, VoxIntent.ToggleSpeaker,
            VoxIntent.HoldCall, VoxIntent.ResumeCall, VoxIntent.MergeCalls,
            VoxIntent.NavigateNextAppointment, VoxIntent.ReadAppointments,
            VoxIntent.SummarizeMessages,
            -> Decision.ALLOW
            is VoxIntent.OpenApp, is VoxIntent.Navigate -> Decision.ALLOW
            is VoxIntent.SetVolume, is VoxIntent.Torch, VoxIntent.Battery,
            VoxIntent.CurrentTime, VoxIntent.CurrentDate,
            is VoxIntent.MediaControl, is VoxIntent.DrivingMode,
            VoxIntent.Stop, VoxIntent.Help,
            -> Decision.ALLOW
            is VoxIntent.Reformulate, is VoxIntent.TranslateDraft -> Decision.ALLOW
            VoxIntent.ReadScreen -> Decision.ALLOW
            is VoxIntent.TapElement, is VoxIntent.ScrollScreen ->
                if (driving) Decision.DEFER else Decision.ALLOW
            is VoxIntent.SendFile -> if (vehicleStopped) Decision.ALLOW else Decision.DEFER
            is VoxIntent.SetAlarm, is VoxIntent.SetTimer ->
                if (vehicleStopped) Decision.ALLOW else Decision.DEFER
            is VoxIntent.Unknown -> Decision.ALLOW
        }
    }

    fun deferMessage(): String =
        "Je reporterai cette action lorsque vous serez à l'arrêt, pour votre sécurité."
}
