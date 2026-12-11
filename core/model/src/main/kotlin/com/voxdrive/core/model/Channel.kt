package com.voxdrive.core.model

enum class Channel(val displayName: String) {
    SMS("SMS"),
    WHATSAPP("WhatsApp"),
    TELEGRAM("Telegram"),
    SIGNAL("Signal"),
    MESSENGER("Messenger"),
    EMAIL("e-mail"),
    UNSPECIFIED("messagerie");

    companion object {
        fun fromSpoken(text: String): Channel? {
            val t = text.lowercase().trim()
            return when {
                "whatsapp" in t || "wasap" in t -> WHATSAPP
                "telegram" in t -> TELEGRAM
                "signal" in t -> SIGNAL
                "messenger" in t || "facebook" in t -> MESSENGER
                "mail" in t || "e-mail" in t || "email" in t -> EMAIL
                "sms" in t || "texto" in t || "message" in t -> SMS
                else -> null
            }
        }
    }
}
