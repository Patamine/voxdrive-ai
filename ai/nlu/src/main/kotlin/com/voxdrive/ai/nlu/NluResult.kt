package com.voxdrive.ai.nlu

import com.voxdrive.core.model.VoxIntent

enum class UtteranceType {
    COMMAND,
    QUESTION,
    DICTATION,
    CORRECTION,
    CONFIRMATION,
    CANCELLATION,
    CLARIFICATION,
}

data class NluResult(
    val utterance: String,
    val type: UtteranceType,
    val intent: VoxIntent,
    val confidence: Float,
)
