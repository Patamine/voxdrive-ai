package com.voxdrive.voice.engine

import android.content.Context
import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adaptateur Picovoice Porcupine pour la détection locale du mot-clé.
 *
 * La clé d'accès Porcupine n'est jamais stockée dans le dépôt : elle est
 * injectée à la compilation via la propriété Gradle `voxPorcupineAccessKey`
 * (voir docs/COSTS.md). Sans clé, le détecteur reste indisponible et
 * l'assistant s'active par la notification, le bouton ou le Bluetooth.
 *
 * « Hey Vox » est un mot-clé personnalisé : Porcupine ne le reconnaît qu'avec
 * un fichier `.ppn` entraîné (console Picovoice). Le fichier, s'il existe, est
 * lu depuis `assets/keywords/<nom>.ppn`. À défaut, un mot-clé intégré peut
 * être utilisé pour les tests.
 */
@Singleton
class PorcupineWakeWordDetector @Inject constructor(
    @ApplicationContext private val context: Context,
) : WakeWordDetector {

    private val _detected = MutableStateFlow<String?>(null)
    override val detected: StateFlow<String?> = _detected.asStateFlow()

    override val isAvailable: Boolean
        get() = accessKey.isNotBlank()

    private val accessKey: String = BuildConfig.VOX_PORCUPINE_ACCESS_KEY.trim()

    private var manager: PorcupineManager? = null

    @Synchronized
    override fun start(keyword: String) {
        _detected.value = null
        if (!isAvailable) return
        if (manager != null) return
        val built = runCatching {
            val builder = PorcupineManager.Builder()
                .setAccessKey(accessKey)
            val withKeyword = builtinKeyword(keyword)?.let { builder.setKeyword(it) }
                ?: customKeywordPath(keyword)?.let { builder.setKeywordPath(it) }
                ?: return
            withKeyword.build(context, callback)
        }.getOrNull()
        built?.let { m ->
            runCatching { m.start() }.onSuccess { manager = m }
        }
    }

    @Synchronized
    override fun stop() {
        _detected.value = null
        manager?.let { m ->
            runCatching { m.stop() }
            runCatching { m.delete() }
        }
        manager = null
    }

    private val callback = object : PorcupineManagerCallback {
        override fun invoke(keywordIndex: Int) {
            _detected.value = WAKE_WORD_DETECTED
        }
    }

    private fun builtinKeyword(keyword: String): Porcupine.BuiltInKeyword? = when (keyword.lowercase()) {
        "porcupine" -> Porcupine.BuiltInKeyword.PORCUPINE
        "computer" -> Porcupine.BuiltInKeyword.COMPUTER
        "alexa" -> Porcupine.BuiltInKeyword.ALEXA
        "hey siri" -> Porcupine.BuiltInKeyword.HEY_SIRI
        "ok google" -> Porcupine.BuiltInKeyword.OK_GOOGLE
        "hey google" -> Porcupine.BuiltInKeyword.HEY_GOOGLE
        "jarvis" -> Porcupine.BuiltInKeyword.JARVIS
        "picovoice" -> Porcupine.BuiltInKeyword.PICOVOICE
        "americano" -> Porcupine.BuiltInKeyword.AMERICANO
        "blueberry" -> Porcupine.BuiltInKeyword.BLUEBERRY
        "bumblebee" -> Porcupine.BuiltInKeyword.BUMBLEBEE
        "grapefruit" -> Porcupine.BuiltInKeyword.GRAPEFRUIT
        "grasshopper" -> Porcupine.BuiltInKeyword.GRASSHOPPER
        "terminator" -> Porcupine.BuiltInKeyword.TERMINATOR
        else -> null
    }

    private fun customKeywordPath(keyword: String): String? {
        val slug = keyword.lowercase().replace(" ", "_").replace("'", "")
        return runCatching {
            context.assets.list("keywords")?.firstOrNull { it.equals("$slug.ppn", ignoreCase = true) }
        }.getOrNull()?.let { "keywords/$it" }
    }

    private companion object {
        const val WAKE_WORD_DETECTED = "wake_word"
    }
}
