package com.voxdrive.ai.conversation

/**
 * Reformulation locale, déterministe, hors connexion. Aucune donnée ne quitte
 * l'appareil. Les styles sont volontairement simples et explicites ;
 * une reformulation par modèle de langage (opt-in) pourra les enrichir.
 */
object TextRefiner {

    fun refine(content: String, style: String?): String {
        val normalized = style?.lowercase().orEmpty()
        return when {
            "court" in normalized -> shorter(content)
            "poli" in normalized -> polite(content)
            "professionnel" in normalized || "pro" == normalized -> professional(content)
            else -> withPunctuation(content)
        }
    }

    private fun professional(content: String): String {
        val stripped = content.trim().removePrefix("salut ").removePrefix("coucou ").trim()
        return "Bonjour, ${withPunctuation(stripped)} Cordialement."
    }

    private fun polite(content: String): String {
        val body = withPunctuation(content)
        return if (body.endsWith(".")) "$body Merci d'avance." else "$body, s'il vous plaît."
    }

    private fun shorter(content: String): String {
        val firstSentence = content.trim().split(Regex("[.!?]"), limit = 2).first().trim()
        return if (firstSentence.isEmpty()) withPunctuation(content) else withPunctuation(firstSentence)
    }

    private fun withPunctuation(content: String): String {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return trimmed
        val capitalized = trimmed.replaceFirstChar { it.uppercase() }
        return if (capitalized.last() in listOf('.', '!', '?', ',')) capitalized else "$capitalized."
    }
}
