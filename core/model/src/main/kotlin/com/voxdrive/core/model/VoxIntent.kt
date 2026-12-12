package com.voxdrive.core.model

sealed interface VoxIntent {
    data class CallContact(val name: String) : VoxIntent
    data class CallNumber(val number: String) : VoxIntent
    data object Redial : VoxIntent
    data object AnswerCall : VoxIntent
    data object RejectCall : VoxIntent
    data object HangUp : VoxIntent
    data object ToggleSpeaker : VoxIntent
    data object HoldCall : VoxIntent
    data object ResumeCall : VoxIntent
    data object MergeCalls : VoxIntent
    data class SendFile(val kind: FileKind, val recipient: String? = null) : VoxIntent
    data class SendMessage(
        val channel: Channel? = null,
        val recipient: String? = null,
        val content: String? = null,
    ) : VoxIntent
    data class ReplyLast(val content: String? = null) : VoxIntent
    data class ReadMessages(val channel: Channel? = null) : VoxIntent
    data class OpenApp(val appName: String) : VoxIntent
    data class SetVolume(val up: Boolean? = null, val percent: Int? = null) : VoxIntent
    data class Torch(val on: Boolean? = null) : VoxIntent
    data object Battery : VoxIntent
    data object CurrentTime : VoxIntent
    data object CurrentDate : VoxIntent
    data class SetAlarm(val hour: Int? = null, val minute: Int? = null) : VoxIntent
    data class SetTimer(val seconds: Int? = null) : VoxIntent
    data class Navigate(val destination: String? = null) : VoxIntent
    data object NavigateNextAppointment : VoxIntent
    data object ReadAppointments : VoxIntent
    data class MediaControl(val action: MediaAction) : VoxIntent
    data class Reformulate(val style: String? = null) : VoxIntent
    data class TranslateDraft(val language: String, val content: String? = null) : VoxIntent
    data object SummarizeMessages : VoxIntent
    data object ReadNotifications : VoxIntent
    data class ReplyNotification(val content: String? = null) : VoxIntent
    data class DrivingMode(val on: Boolean) : VoxIntent
    data object ReadScreen : VoxIntent
    data class TapElement(val label: String) : VoxIntent
    data class ScrollScreen(val down: Boolean) : VoxIntent
    data object Stop : VoxIntent
    data object Help : VoxIntent
    data class Unknown(val text: String) : VoxIntent
}

enum class MediaAction { PLAY, PAUSE, NEXT, PREVIOUS, VOLUME_UP, VOLUME_DOWN }

enum class FileKind(val displayName: String) {
    PHOTO("photo"),
    DOCUMENT("document"),
    POSITION("position"),
}
