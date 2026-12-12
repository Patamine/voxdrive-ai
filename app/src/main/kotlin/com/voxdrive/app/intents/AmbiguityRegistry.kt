package com.voxdrive.app.intents

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mémorise les contacts homonymes proposés à l'utilisateur afin que la
 * réponse suivante (« le premier », « Sophie ») soit comprise sans
 * répéter la commande. Les candidats ne quittent jamais l'appareil.
 */
@Singleton
class AmbiguityRegistry @Inject constructor() {

    @Volatile
    private var candidates: List<String> = emptyList()

    private val ordinals = mapOf(
        "premier" to 0, "premiere" to 0, "1" to 0,
        "deuxieme" to 1, "deux" to 1, "2" to 1,
        "troisieme" to 2, "trois" to 2, "3" to 2,
        "quatrieme" to 3, "4" to 3,
    )

    fun store(names: List<String>) {
        candidates = names
    }

    fun clear() {
        candidates = emptyList()
    }

    fun match(utterance: String): String? {
        val current = candidates
        if (current.isEmpty()) return null
        val normalized = utterance.lowercase().trim()
        for ((ordinal, index) in ordinals) {
            if (normalized == ordinal || normalized == "le $ordinal" || normalized == "la $ordinal") {
                return current.getOrNull(index)
            }
        }
        val direct = current.firstOrNull { candidate ->
            normalized == candidate.lowercase() ||
                normalized.contains(candidate.lowercase()) ||
                candidate.lowercase().contains(normalized)
        }
        if (direct != null) return direct
        if (normalized in setOf("dernier", "la derniere", "le dernier")) return current.lastOrNull()
        return null
    }
}
