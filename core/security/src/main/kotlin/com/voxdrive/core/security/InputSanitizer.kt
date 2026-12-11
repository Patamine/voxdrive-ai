package com.voxdrive.core.security

/**
 * Toute entrée vocale et tout contenu de message reçu sont traités comme des
 * données non fiables. Le texte d'un message reçu n'est jamais réinterprété
 * comme une commande ; il est transmis uniquement comme contenu de données.
 */
object InputSanitizer {

    private val controlChars = Regex("[\\p{Cntrl}&&[^\\r\\n\\t]]")

    fun sanitizeContent(raw: String): String =
        raw.replace(controlChars, "").trim().take(2000)

    fun sanitizeSlot(raw: String?): String? =
        raw?.replace(controlChars, "")?.trim()?.take(200)?.ifEmpty { null }
}
