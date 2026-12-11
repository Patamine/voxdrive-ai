package com.voxdrive.feature.contacts

import com.voxdrive.core.common.normalizeForMatch
import com.voxdrive.core.model.Contact

sealed interface ContactMatch {
    data class Unique(val contact: Contact, val number: String) : ContactMatch
    data class Ambiguous(val candidates: List<Contact>) : ContactMatch
    data object NotFound : ContactMatch
}

/**
 * Recherche intelligente : nom exact, préfixe, surnoms (« papa », « épouse »),
 * homonymes renvoyés pour désambiguïsation vocale.
 */
object ContactMatcher {

    fun match(
        spoken: String,
        contacts: List<Contact>,
        nicknames: Map<String, String> = emptyMap(),
    ): ContactMatch {
        val query = spoken.normalizeForMatch().trim()
        if (query.isEmpty()) return ContactMatch.NotFound

        val resolvedNick = nicknames.entries
            .firstOrNull { query == it.key.normalizeForMatch() }
            ?.value
        val effectiveQuery = (resolvedNick ?: query).normalizeForMatch()

        val candidates = contacts.filter { contact ->
            val name = contact.displayName.normalizeForMatch()
            name == effectiveQuery ||
                name.startsWith(effectiveQuery) ||
                name.split(' ').any { it == effectiveQuery } ||
                contact.nicknames.any { it.normalizeForMatch() == effectiveQuery }
        }

        return when {
            candidates.isEmpty() -> ContactMatch.NotFound
            candidates.size == 1 -> pickNumber(candidates.first())
            else -> ContactMatch.Ambiguous(candidates)
        }
    }

    private fun pickNumber(contact: Contact): ContactMatch {
        val number = contact.numbers.firstOrNull { it.isMobile }?.number
            ?: contact.numbers.firstOrNull()?.number
        return if (number != null) {
            ContactMatch.Unique(contact, number)
        } else {
            ContactMatch.NotFound
        }
    }
}
