package com.voxdrive.core.model

data class CapturedMessage(
    val id: Long,
    val channel: Channel,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val hasReplyAction: Boolean,
    val replied: Boolean = false,
)
