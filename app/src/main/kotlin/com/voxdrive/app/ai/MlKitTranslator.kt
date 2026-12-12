package com.voxdrive.app.ai

import android.content.Context
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.voxdrive.ai.conversation.TranslationGateway
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Traduction embarquée ML Kit : modèles téléchargés une fois sur l'appareil,
 * exécution locale, gratuite, sans envoi des textes vers un serveur.
 * La langue source est détectée automatiquement ; la cible doit faire
 * partie des langues supportées par ML Kit.
 */
@Singleton
class MlKitTranslator @Inject constructor(
    @ApplicationContext private val context: Context,
) : TranslationGateway {

    override val supportedLanguages: Set<String> = TranslateLanguage.getAllLanguages()
        .map { it } // ML Kit uses BCP-47-ish tags like "en", "es", "ar"
        .toSet()

    override suspend fun translate(text: String, targetLanguageCode: String): Result<String> {
        val sourceTag = identify(text)
            ?: return Result.failure(IllegalStateException("Langue source non détectée."))
        val source = TranslateLanguage.fromLanguageTag(sourceTag)
        val target = TranslateLanguage.fromLanguageTag(targetLanguageCode)
        if (source == null || target == null) {
            return Result.failure(
                IllegalArgumentException("La traduction vers « $targetLanguageCode » n'est pas disponible hors connexion."),
            )
        }
        if (source == target) return Result.success(text)
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source)
            .setTargetLanguage(target)
            .build()
        val translator = Translation.getClient(options)
        return try {
            suspendCancellableCoroutine { continuation ->
                translator.downloadModelIfNeeded()
                    .addOnSuccessListener {
                        translator.translate(text)
                            .addOnSuccessListener { translated ->
                                if (continuation.isActive) continuation.resume(Result.success(translated))
                            }
                            .addOnFailureListener { error ->
                                if (continuation.isActive) continuation.resume(Result.failure(error))
                            }
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) continuation.resume(Result.failure(error))
                    }
            }
        } finally {
            translator.close()
        }
    }

    private suspend fun identify(text: String): String? =
        suspendCancellableCoroutine { continuation ->
            val identifier = com.google.mlkit.nl.languageid.LanguageIdentification.getClient()
            identifier.identifyLanguage(text)
                .addOnSuccessListener { tag ->
                    if (continuation.isActive) {
                        continuation.resume(if (tag == com.google.mlkit.nl.languageid.LanguageIdentifier.UNDETERMINED_LANGUAGE_TAG) null else tag)
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }
}
