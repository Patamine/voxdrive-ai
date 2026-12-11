package com.voxdrive.ai.conversation

import com.voxdrive.core.model.VoxIntent

sealed interface ConversationStep {
    data class Speak(val text: String) : ConversationStep
    data class AskInput(val question: String, val pending: VoxIntent) : ConversationStep
    data class Confirm(val summary: String, val pending: VoxIntent) : ConversationStep
    data class Execute(val intent: VoxIntent, val spokenResponse: String) : ConversationStep
    data object Rejected : ConversationStep
}
