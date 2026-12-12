package com.voxdrive.ai.conversation

/**
 * Passerelle de traduction embarquée. L'implémentation de référence utilise
 * ML Kit (modèles téléchargés sur l'appareil, traduction locale, gratuite).
 * Le contrat reste pur JVM pour que le moteur de conversation reste testable.
 */
interface TranslationGateway {
    /** Codes ISO 639-1 (en, es, ar, de, it…). */
    val supportedLanguages: Set<String>

    suspend fun translate(text: String, targetLanguageCode: String): Result<String>
}
