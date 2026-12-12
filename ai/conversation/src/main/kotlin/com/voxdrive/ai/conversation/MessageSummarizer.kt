package com.voxdrive.ai.conversation

/**
 * Résumé local, déterministe, hors connexion des messages récents :
 * regroupement par expéditeur et extraction de la dernière phrase utile.
 * Aucun contenu n'est transmis au cloud.
 */
object MessageSummarizer {

    data class Message(val sender: String, val text: String)

    fun summarize(messages: List<Message>): String {
        if (messages.isEmpty()) return "Je n'ai aucun message récent."
        val bySender = messages.groupBy { it.sender }
        val sendersPart = bySender.entries.joinToString(", ") { (sender, list) ->
            if (list.size == 1) sender else "$sender (${list.size} messages)"
        }
        val latest = messages.last()
        val excerpt = latest.text.take(120)
        return "Vous avez ${messages.size} message${if (messages.size > 1) "s" else ""} : $sendersPart. " +
            "Le dernier vient de ${latest.sender} : $excerpt"
    }
}
