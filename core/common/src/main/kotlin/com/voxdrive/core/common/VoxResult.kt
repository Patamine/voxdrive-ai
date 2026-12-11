package com.voxdrive.core.common

sealed interface VoxResult<out T> {
    data class Success<T>(val value: T) : VoxResult<T>
    data class Failure(val error: VoxError) : VoxResult<Nothing>

    fun getOrNull(): T? = (this as? Success<T>)?.value
}

enum class VoxErrorKind {
    MICROPHONE_UNAVAILABLE,
    SPEECH_NOT_RECOGNIZED,
    NO_INTERNET,
    PERMISSION_DENIED,
    CONTACT_NOT_FOUND,
    AMBIGUOUS_CONTACT,
    APP_NOT_INSTALLED,
    PHONE_LOCKED,
    INTEGRATION_INCOMPATIBLE,
    CALL_IN_PROGRESS,
    NOT_SUPPORTED,
    UNKNOWN,
}

data class VoxError(
    val kind: VoxErrorKind,
    val spokenMessage: String,
    val technicalMessage: String? = null,
    val cause: Throwable? = null,
)
