package com.voxdrive.ai.nlu

/**
 * Passerelle optionnelle vers un modèle de langage distant, activée
 * uniquement avec le consentement explicite de l'utilisateur et uniquement
 * pour les demandes que le parseur local ne comprend pas.
 *
 * Contrat de sécurité : la passerelle renvoie une [NluResult] structurée.
 * Elle ne peut jamais exécuter d'action, de code ou de commande système :
 * l'exécution reste exclusivement le fait du moteur déterministe local,
 * après validation par la ConfirmationPolicy.
 */
interface LlmGateway {
    suspend fun parse(utterance: String, contextHint: String?): NluResult?
}
