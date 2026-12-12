package com.voxdrive.ai.nlu

import com.voxdrive.core.common.normalizeForMatch
import kotlin.text.MatchNamedGroupCollection
import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.MediaAction
import com.voxdrive.core.model.VoxIntent

/**
 * Parseur d'intentions local, déterministe, hors connexion, pour le français.
 * Aucune donnée ne quitte l'appareil dans ce chemin.
 */
class RuleBasedFrenchParser @javax.inject.Inject constructor() : IntentParser {

    override fun parse(utterance: String): NluResult {
        val t = utterance.normalizeForMatch().trim()

        if (CONFIRMATION.any { t == it }) return confirm(utterance)
        if (CANCELLATION.any { t == it }) return cancel(utterance)
        if (t == "stop" || t == "silence" || t == "tais-toi") {
            return NluResult(utterance, UtteranceType.COMMAND, VoxIntent.Stop, 0.95f)
        }
        if ("aide" in t || "que sais-tu faire" in t) {
            return NluResult(utterance, UtteranceType.QUESTION, VoxIntent.Help, 0.9f)
        }

        parseCall(t, utterance)?.let { return it }
        parseCallHold(t, utterance)?.let { return it }
        parseCallResume(t, utterance)?.let { return it }
        parseCallMerge(t, utterance)?.let { return it }
        parseSendFile(t, utterance)?.let { return it }
        parseMessage(t, utterance)?.let { return it }
        parseReply(t, utterance)?.let { return it }
        parseAccessibility(t, utterance)?.let { return it }
        parseTextAi(t, utterance)?.let { return it }
        parseAppointments(t, utterance)?.let { return it }
        parseRead(t, utterance)?.let { return it }
        parseOpenApp(t, utterance)?.let { return it }
        parseVolume(t, utterance)?.let { return it }
        parseTorch(t, utterance)?.let { return it }
        parseStatus(t, utterance)?.let { return it }
        parseAlarm(t, utterance)?.let { return it }
        parseNavigation(t, utterance)?.let { return it }
        parseMedia(t, utterance)?.let { return it }
        parseDriving(t, utterance)?.let { return it }
        parseCorrection(t, utterance)?.let { return it }

        return NluResult(utterance, UtteranceType.COMMAND, VoxIntent.Unknown(utterance), 0.2f)
    }

    private fun confirm(u: String) = NluResult(u, UtteranceType.CONFIRMATION, VoxIntent.Stop, 0.99f)

    private fun cancel(u: String) = NluResult(u, UtteranceType.CANCELLATION, VoxIntent.Stop, 0.99f)

    private fun parseCall(t: String, u: String): NluResult? {
        if ("dernier numero" in t || "derniere numero" in t || "rappelle le dernier" in t) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.Redial, 0.9f)
        }
        val numberRegex = Regex("""\b(?:compose|appelle|appele|appeler)\s+(?:le\s+)?(?<num>[0-9\s()+.-]{6,})""")
        numberRegex.find(t)?.let { m ->
            val number = m.named("num").replace(Regex("[^0-9+]"), "")
            if (number.length >= 6) {
                return NluResult(u, UtteranceType.COMMAND, VoxIntent.CallNumber(number), 0.95f)
            }
        }
        val callRegex = Regex(
            """\b(?:appelle|appele|appeler|passe-moi|passe moi|mets-moi en communication avec|mets moi en communication avec|je voudrais parler a|je voudrais appeler|telephone a|telephone-moi)\s+(?:a\s+|au\s+|chez\s+)?(?<target>[a-z0-9' \-]{2,40})""",
        )
        callRegex.find(t)?.let { m ->
            val name = m.named("target").trim().ifEmpty { return null }
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.CallContact(name), 0.9f)
        }
        return null
    }

    private fun parseMessage(t: String, u: String): NluResult? {
        val sendRegex = Regex(
            """(?:envoie|envoyer|transmets|transmettre|ecris|ecrire|dicte)\s+(?:un\s+|le\s+|la\s+)?(?:(?<chan>sms|texto|message whatsapp|whatsapp|telegram|signal|messenger|mail|e-mail|message)\s+)?(?:a\s+|au\s+|chez\s+|vers\s+)?(?<rest>.+)$""",
        )
        sendRegex.find(t)?.let { m ->
            val channel = Channel.fromSpoken(m.named("chan"))
            val rest = m.named("rest").trim()
            if (rest.isEmpty()) return null
            var markerIndex = -1
            var markerLength = 0
            for (marker in CONTENT_MARKERS) {
                val idx = rest.indexOf(marker)
                if (idx >= 0 && (markerIndex < 0 || idx < markerIndex || (idx == markerIndex && marker.length > markerLength))) {
                    markerIndex = idx
                    markerLength = marker.length
                }
            }
            val recipient: String?
            val content: String?
            if (markerIndex >= 0) {
                recipient = rest.substring(0, markerIndex).trim().ifEmpty { null }
                content = rest.substring(markerIndex + markerLength).trim().ifEmpty { null }
            } else {
                recipient = rest.trim().ifEmpty { null }
                content = null
            }
            val cleanRecipient = recipient?.takeIf { Channel.fromSpoken(it) == null }
            val effectiveChannel = channel ?: if (cleanRecipient == null && recipient != null) {
                Channel.fromSpoken(recipient)
            } else {
                null
            }
            if (cleanRecipient == null && effectiveChannel == null) return null
            return NluResult(
                u,
                UtteranceType.COMMAND,
                VoxIntent.SendMessage(
                    channel = effectiveChannel ?: Channel.UNSPECIFIED,
                    recipient = cleanRecipient,
                    content = content,
                ),
                0.9f,
            )
        }
        return null
    }

    private fun parseReply(t: String, u: String): NluResult? {
        val replyRegex = Regex("""(?:reponds|repond|repondre)\s*(?:-lui|-leur)?\s*(?:que\s+|par\s+un\s+message\s+)?(?<rest>.*)$""")
        replyRegex.find(t)?.let { m ->
            return NluResult(
                u,
                UtteranceType.COMMAND,
                VoxIntent.ReplyLast(content = m.named("rest").trim().ifEmpty { null }),
                0.85f,
            )
        }
        return null
    }

    private fun parseRead(t: String, u: String): NluResult? {
        if ("lis" in t || "lire" in t || "resumes" in t || "resume" in t) {
            val channel = Channel.fromSpoken(t)
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ReadMessages(channel), 0.85f)
        }
        if ("notifications" in t && ("lis" in t || "affiche" in t)) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ReadNotifications, 0.85f)
        }
        return null
    }

    private fun parseOpenApp(t: String, u: String): NluResult? {
        val appRegex = Regex("""(?:ouvre|ouvrir|lance|lancer|demarre|demarrer)\s+(?:l'application\s+|l'app\s+|l'appli\s+)?(?<app>[a-z0-9 \-]{2,30})$""")
        appRegex.find(t)?.let { m ->
            val app = m.named("app").trim()
            if (app in setOf("la navigation", "un itineraire")) return null
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.OpenApp(app), 0.9f)
        }
        return null
    }

    private fun parseVolume(t: String, u: String): NluResult? {
        if ("volume" !in t && "son" !in t) return null
        Regex("""volume\s+a\s+(?<pct>\d{1,3})\s*(?:%|pourcents?|pour cent)?""").find(t)?.let { m ->
            val pct = m.named("pct").toIntOrNull()?.coerceIn(0, 100) ?: return null
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.SetVolume(percent = pct), 0.9f)
        }
        val up = when {
            "monte" in t || "augmente" in t || "plus fort" in t -> true
            "baisse" in t || "diminue" in t || "moins fort" in t -> false
            else -> return null
        }
        return NluResult(u, UtteranceType.COMMAND, VoxIntent.SetVolume(up = up), 0.9f)
    }

    private fun parseTorch(t: String, u: String): NluResult? {
        if (!("lampe" in t || "torche" in t || "flash" in t)) return null
        val on = when {
            "allume" in t || "active" in t -> true
            "eteins" in t || "eteint" in t || "desactive" in t || "coupe" in t -> false
            else -> null
        }
        return NluResult(u, UtteranceType.COMMAND, VoxIntent.Torch(on), 0.9f)
    }

    private fun parseStatus(t: String, u: String): NluResult? {
        if ("batterie" in t) return NluResult(u, UtteranceType.QUESTION, VoxIntent.Battery, 0.95f)
        if ("quelle heure" in t || "il est quelle heure" in t || "l'heure" in t) {
            return NluResult(u, UtteranceType.QUESTION, VoxIntent.CurrentTime, 0.95f)
        }
        if ("quel jour" in t || "quelle date" in t || "on est quel jour" in t) {
            return NluResult(u, UtteranceType.QUESTION, VoxIntent.CurrentDate, 0.95f)
        }
        if ("qui m'appelle" in t || "qui m appelle" in t || "c'est qui qui appelle" in t) {
            return NluResult(u, UtteranceType.QUESTION, VoxIntent.Help, 0.5f)
        }
        return null
    }

    private fun parseAlarm(t: String, u: String): NluResult? {
        if (!("alarme" in t || "minuteur" in t || "minuteur" in t || "reveil" in t)) return null
        val isTimer = "minuteur" in t || "minuteur" in t
        Regex("""(?<h>\d{1,2})\s*h(?:eures?|eure)?(?:\s*(?<m>\d{1,2}))?""").find(t)?.let { m ->
            val h = m.named("h").toIntOrNull()
            val min = m.named("m").toIntOrNull() ?: 0
            return if (isTimer) {
                NluResult(u, UtteranceType.COMMAND, VoxIntent.SetTimer(seconds = (h ?: 0) * 3600 + min * 60), 0.85f)
            } else {
                NluResult(u, UtteranceType.COMMAND, VoxIntent.SetAlarm(hour = h, minute = min), 0.85f)
            }
        }
        Regex("""(?<min>\d{1,3})\s*minutes?""").find(t)?.let { m ->
            val minutes = m.named("min").toIntOrNull() ?: return null
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.SetTimer(seconds = minutes * 60), 0.85f)
        }
        return if (isTimer) {
            NluResult(u, UtteranceType.COMMAND, VoxIntent.SetTimer(null), 0.8f)
        } else {
            NluResult(u, UtteranceType.COMMAND, VoxIntent.SetAlarm(null, null), 0.8f)
        }
    }

    private fun parseAccessibility(t: String, u: String): NluResult? {
        if ("ecran" in t && ("lis" in t || "lit" in t || "que voit" in t)) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ReadScreen, 0.9f)
        }
        Regex("""\b(?:appuie|appuyer)\s+sur\s+(?<label>[a-z0-9' \-\.]{2,40})$""").find(t)?.let { m ->
            val label = m.named("label").trim()
            if (label.isNotEmpty()) return NluResult(u, UtteranceType.COMMAND, VoxIntent.TapElement(label), 0.9f)
        }
        if (t == "descends" || "page suivante" in t || "defile vers le bas" in t) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ScrollScreen(down = true), 0.9f)
        }
        if (t == "remonte" || "page precedente" in t || "defile vers le haut" in t) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ScrollScreen(down = false), 0.9f)
        }
        return null
    }

    private fun parseTextAi(t: String, u: String): NluResult? {
        if ("reformule" in t || "reformule-moi" in t) {
            val style = Regex("""(?:de maniere|de facon)\s+(?<style>[a-z ]{3,20})$""").find(t)?.named("style")?.trim()
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.Reformulate(style), 0.9f)
        }
        if ("traduis" in t || "traduire" in t) {
            val lang = Regex("""\ben\s+(?<lang>anglais|espagnol|arabe|allemand|italien|francais|portugais)\b""").find(t)?.named("lang")
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.TranslateDraft(lang ?: "anglais"), 0.85f)
        }
        if ("resume" in t && ("message" in t || "messagerie" in t)) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.SummarizeMessages, 0.9f)
        }
        return null
    }

    private fun parseAppointments(t: String, u: String): NluResult? {
        if ("prochain rendez-vous" in t) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.NavigateNextAppointment, 0.9f)
        }
        if ("rendez-vous" in t) {
            return NluResult(u, UtteranceType.QUESTION, VoxIntent.ReadAppointments, 0.9f)
        }
        return null
    }

    private fun parseNavigation(t: String, u: String): NluResult? {
        val navRegex = Regex(
            """(?:emmene-moi|emmene moi|conduis-moi|conduis moi|navigation vers|navigate vers|itineraire vers|trouve le chemin vers|va)\s+(?:a\s+|au\s+|chez\s+|vers\s+)?(?<dest>[a-z0-9' \-\.]{2,50})$""",
        )
        navRegex.find(t)?.let { m ->
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.Navigate(m.named("dest").trim()), 0.9f)
        }
        if ("station-service" in t || "station service" in t || " essence " in " $t " || "garage" in t || "pharmacie" in t) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.Navigate(t), 0.7f)
        }
        return null
    }

    private fun parseMedia(t: String, u: String): NluResult? {
        val action = when {
            "pause" in t || "arrete la musique" in t -> MediaAction.PAUSE
            "reprends" in t || "reprend la musique" in t || "joue" in t || "lance la musique" in t -> MediaAction.PLAY
            "suivante" in t || "suivant" in t || "chanson d'apres" in t -> MediaAction.NEXT
            "precedente" in t || "precedent" in t || "chanson d'avant" in t -> MediaAction.PREVIOUS
            else -> return null
        }
        return NluResult(u, UtteranceType.COMMAND, VoxIntent.MediaControl(action), 0.9f)
    }

    private fun parseDriving(t: String, u: String): NluResult? {
        if (!("mode conduite" in t || "mode voiture" in t)) return null
        val on = !("desactive" in t || "desactive le" in t || "quitte" in t || "arrete" in t || "coupe" in t)
        return NluResult(u, UtteranceType.COMMAND, VoxIntent.DrivingMode(on), 0.95f)
    }

    private fun parseCorrection(t: String, u: String): NluResult? {
        if ("annule le dernier mot" in t || "supprime le dernier mot" in t) {
            return NluResult(u, UtteranceType.CORRECTION, VoxIntent.Unknown(u), 0.95f)
        }
        if (t.startsWith("remplace ") && " par " in t) {
            return NluResult(u, UtteranceType.CORRECTION, VoxIntent.Unknown(u), 0.9f)
        }
        if ("relis" in t || "repete le message" in t) {
            return NluResult(u, UtteranceType.CLARIFICATION, VoxIntent.Unknown(u), 0.9f)
        }
        return null
    }

    private fun parseCallHold(t: String, u: String): NluResult? {
        if (Regex("""\b(?:mets?|mettez|mise)\s+(?:l'?appel\s+)?en\s+attente\b""").containsMatchIn(t) ||
            "mets le premier appel en attente" in t
        ) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.HoldCall, 0.9f)
        }
        return null
    }

    private fun parseCallResume(t: String, u: String): NluResult? {
        if (Regex("""\b(?:reprend|reprenez)\s+(?:l'?appel|le premier appel|l'appel en attente)\b""").containsMatchIn(t) ||
            "reprends l'appel" in t
        ) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.ResumeCall, 0.9f)
        }
        return null
    }

    private fun parseCallMerge(t: String, u: String): NluResult? {
        if (Regex("""\b(?:fusionne|fusionner|merge)\b.*\b(?:appels?|appell?es|les deux)\b""").containsMatchIn(t) ||
            "conferenc" in t
        ) {
            return NluResult(u, UtteranceType.COMMAND, VoxIntent.MergeCalls, 0.9f)
        }
        return null
    }

    private fun parseSendFile(t: String, u: String): NluResult? {
        val shareRegex = Regex(
            """\b(?:envoie|envoyer|partage|partager|transfere|transférer)\s+"""
                + """(?:(?:ma|mon|le|la|l')\s+)?"""
                + """(?:(?<kind>derniere photo|dernier fichier|dernier pdf|dernier document|derniere video|position actuelle|ma position|position))\b"""
                + """(?<rest>.*)$""",
        )
        val m = shareRegex.find(t) ?: return null
        val kindText = m.named("kind").trim()
        val kind = when {
            "photo" in kindText -> com.voxdrive.core.model.FileKind.PHOTO
            "pdf" in kindText || "document" in kindText || "fichier" in kindText -> com.voxdrive.core.model.FileKind.DOCUMENT
            "position" in kindText -> com.voxdrive.core.model.FileKind.POSITION
            else -> return null
        }
        val rest = m.named("rest").trim().substringBefore(" sur ").trim()
        val recipient = Regex(
            """\b(?:a|au|aux|chez|vers)\s+(?<r>[a-z0-9' \-]{2,40})$""",
        ).find(rest)?.named("r")?.trim()?.ifEmpty { null }
        return NluResult(u, UtteranceType.COMMAND, VoxIntent.SendFile(kind, recipient), 0.85f)
    }

    private fun MatchResult.named(name: String): String =
        (groups as? MatchNamedGroupCollection)?.get(name)?.value ?: ""

    private val CONTENT_MARKERS = listOf(
        " afin de lui dire que ", " pour lui dire que ", " pour leur dire que ",
        " pour dire que ", " afin de lui dire ", " pour lui dire ", " pour leur dire ",
        " pour dire ", " afin de ", " pour ",
    )

    private companion object {
        val CONFIRMATION = listOf(
            "oui", "ouais", "vas-y", "vas y", "confirme", "envoie-le", "envoie le",
            "valide", "d'accord", "d accord", "c'est parti", "je confirme", "go",
        )
        val CANCELLATION = listOf(
            "non", "annule", "abandonne", "stop", "arrete", "n'envoie pas", "n envoie pas",
            "jamais", "oublie", "pas maintenant", "annule tout",
        )
    }
}
