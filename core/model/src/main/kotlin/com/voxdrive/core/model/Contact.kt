package com.voxdrive.core.model

data class Contact(
    val id: Long,
    val displayName: String,
    val nicknames: List<String> = emptyList(),
    val numbers: List<PhoneNumber> = emptyList(),
    val favorite: Boolean = false,
)

data class PhoneNumber(
    val number: String,
    val kind: String,
    val isMobile: Boolean = kind.equals("mobile", ignoreCase = true),
)
