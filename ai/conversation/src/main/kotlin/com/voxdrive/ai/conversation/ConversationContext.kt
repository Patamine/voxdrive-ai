package com.voxdrive.ai.conversation

import com.voxdrive.core.model.Channel

data class ConversationContext(
    val driving: Boolean = false,
    val vehicleStopped: Boolean = true,
    val lastSender: String? = null,
    val lastChannel: Channel? = null,
    val contactSuggestions: Map<String, List<String>> = emptyMap(),
    val lastReceivedText: String? = null,
    val cloudAllowed: Boolean = false,
)
