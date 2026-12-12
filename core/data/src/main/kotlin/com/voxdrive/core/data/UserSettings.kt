package com.voxdrive.core.data

data class UserSettings(
    val wakeWord: String = "Hey Vox",
    val wakeWordEnabled: Boolean = false,
    val drivingModeEnabled: Boolean = false,
    val autoReplyEnabled: Boolean = false,
    val autoReplyText: String = "Je suis actuellement au volant. Je vous répondrai dès que possible.",
    val cloudAiConsent: Boolean = false,
    val keepHistory: Boolean = true,
    val speechRate: Float = 1.0f,
    val priorityContacts: Set<String> = emptySet(),
    val favoriteContacts: Set<String> = emptySet(),
    val nicknames: Map<String, String> = emptyMap(),
    val registeredBluetoothDevices: Set<String> = emptySet(),
    val languageTag: String = "fr-FR",
    val homeAddress: String = "",
    val workAddress: String = "",
    val customCommands: Map<String, String> = emptyMap(),
)
