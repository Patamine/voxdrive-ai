package com.voxdrive.ai.nlu

interface IntentParser {
    fun parse(utterance: String): NluResult
}
