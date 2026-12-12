package com.voxdrive.app.ai

import com.voxdrive.app.BuildConfig
import com.voxdrive.ai.nlu.LlmGateway
import com.voxdrive.ai.nlu.NluResult
import com.voxdrive.ai.nlu.UtteranceType
import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.MediaAction
import com.voxdrive.core.model.VoxIntent
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Passerelle vers un modèle de langage distant (API Mistral), utilisée
 * uniquement pour les demandes que le parseur local ne comprend pas, et
 * uniquement si l'utilisateur a donné son consentement (voir Réglages).
 *
 * Garanties de sécurité :
 * - la clé d'API n'est jamais stockée dans le dépôt (propriété Gradle
 *   `voxMistralApiKey`, voir docs/COSTS.md) ni journalisée ;
 * - seuls le texte de la demande et un contexte minimal (mode conduite,
 *   dernier expéditeur) sont transmis — jamais les contacts, les messages
 *   ni le contenu des brouillons ;
 * - le modèle ne renvoie qu'une intention structurée : il ne peut exécuter
 *   ni code, ni commande, ni action arbitraire. L'exécution reste le fait
 *   du moteur déterministe local, après ConfirmationPolicy.
 */
@Singleton
class CloudLlmGateway @Inject constructor() : LlmGateway {

    val isConfigured: Boolean get() = BuildConfig.VOX_MISTRAL_API_KEY.isNotBlank()

    override suspend fun parse(utterance: String, contextHint: String?): NluResult? {
        if (!isConfigured) return null
        val prompt = buildString {
            append(
                "Tu es le parseur d'intentions d'un assistant vocal Android. Réponds UNIQUEMENT avec un objet JSON ",
            )
            append(
                "{\"intent\":\"...\",\"param\":\"...\"} où intent est l'un de : CALL_CONTACT, SEND_MESSAGE, OPEN_APP, ",
            )
            append(
                "NAVIGATE, SET_TIMER, READ_MESSAGES, MEDIA_PLAY, MEDIA_PAUSE, MEDIA_NEXT, MEDIA_PREVIOUS. ",
            )
            append("param contient le nom du contact, le contenu du message, l'application ou la destination. ")
            append("Si aucune intention ne correspond, réponds {\"intent\":\"UNKNOWN\"}. ")
            contextHint?.let { append("Contexte : $it ") }
            append("Demande : \"$utterance\"")
        }
        val content = runCatching { callMistral(prompt) }.getOrNull() ?: return null
        return mapToIntention(content, utterance)
    }

    internal fun mapToIntention(json: String, utterance: String): NluResult? {
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val intentName = obj.optString("intent").uppercase()
        val param = obj.optString("param").takeIf { it.isNotBlank() }
        val intent = when (intentName) {
            "CALL_CONTACT" -> VoxIntent.CallContact(param ?: return null)
            "SEND_MESSAGE" -> VoxIntent.SendMessage(
                channel = Channel.UNSPECIFIED,
                recipient = null,
                content = param,
            )
            "OPEN_APP" -> VoxIntent.OpenApp(param ?: return null)
            "NAVIGATE" -> VoxIntent.Navigate(param)
            "SET_TIMER" -> VoxIntent.SetTimer(param?.removeSuffix("s")?.toIntOrNull())
            "READ_MESSAGES" -> VoxIntent.ReadMessages()
            "MEDIA_PLAY" -> VoxIntent.MediaControl(MediaAction.PLAY)
            "MEDIA_PAUSE" -> VoxIntent.MediaControl(MediaAction.PAUSE)
            "MEDIA_NEXT" -> VoxIntent.MediaControl(MediaAction.NEXT)
            "MEDIA_PREVIOUS" -> VoxIntent.MediaControl(MediaAction.PREVIOUS)
            else -> return null
        }
        return NluResult(utterance, UtteranceType.COMMAND, intent, 0.8f)
    }

    private fun callMistral(prompt: String): String {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Authorization", "Bearer ${BuildConfig.VOX_MISTRAL_API_KEY}")
        val body = JSONObject().apply {
            put("model", MODEL)
            put("temperature", 0)
            put("messages", org.json.JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        }
        OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
        val response = if (connection.responseCode in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            connection.errorStream?.bufferedReader()?.use { it.readText() }
            return ""
        }
        val parsed = JSONObject(response)
        return parsed.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }

    private companion object {
        const val API_URL = "https://api.mistral.ai/v1/chat/completions"
        const val MODEL = "mistral-small-latest"
        const val TIMEOUT_MS = 8000
    }
}
