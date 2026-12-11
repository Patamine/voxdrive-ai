# Documentation des API internes

## ai:nlu

```kotlin
interface IntentParser { fun parse(utterance: String): NluResult }

data class NluResult(
    val utterance: String,
    val type: UtteranceType,      // COMMAND, QUESTION, DICTATION, CORRECTION,
                                  // CONFIRMATION, CANCELLATION, CLARIFICATION
    val intent: VoxIntent,        // intention typée (voir core:model)
    val confidence: Float,
)
```

`RuleBasedFrenchParser` : 13 familles de règles (appels, messages, lectures,
ouverture, volume, torche, statuts, alarmes, navigation, médias, conduite,
corrections, confirmations). Normalisation des accents, reconnaissance des
formulations multiples (« appelle / passe-moi / je voudrais parler à »).

`LlmGateway` (interface, opt-in) : `suspend fun parse(utterance, contextHint): NluResult?`
— ne peut jamais exécuter une action ; retourne uniquement une intention structurée.

## ai:conversation

```kotlin
class ConversationEngine(parser: IntentParser) {
    fun handle(utterance: String, context: ConversationContext): ConversationStep
    fun reset()
}

sealed interface ConversationStep {
    Speak(text)                     // réponse simple
    AskInput(question, pending)     // slot manquant → relance vocale
    Confirm(summary, pending)       // confirmation explicite requise
    Execute(intent, spokenResponse) // exécution autorisée
    Rejected
}
```

Gère : slots manquants (destinataire, contenu, canal), confirmations
(« Oui / Non »), corrections (« annule le dernier mot », « remplace X par Y »),
références contextuelles (« réponds-lui » → dernier expéditeur),
restrictions mode conduite.

## core:security

- `ConfirmationPolicy.requiresConfirmation(intent): Boolean` — validation
  obligatoire avant tout effet de bord ; les intentions inconnues exigent confirmation.
- `DrivingRestrictions.decide(intent, driving, vehicleStopped)` — ALLOW / DEFER / DENY.
- `InputSanitizer` — tout texte (dicté, reçu) est une donnée, jamais une instruction.

## voice:engine

- `SpeechEngine` : `events: StateFlow<SpeechEvent?>` (PartialTranscript,
  FinalTranscript, EndOfSpeech, Error), `startListening(languageTag)`,
  `stopListening()`, `destroy()`. Implémentation : `AndroidSpeechRecognizer`
  avec `EXTRA_PREFER_OFFLINE`.
- `TtsEngine` : `speak(text, onDone)`, `stop()` (barge-in), `setRate()`.
- `WakeWordDetector` : interface + implémentation indisponible tant qu'aucun
  moteur embarqué (Porcupine/Vosk) n'est configuré.

## Exécution (app)

`IntentRouter.execute(intent): String` — moteur déterministe, seule voie
d'exécution. Aucune action pour `Unknown`/`Stop`. `VoiceOrchestrator`
enchaîne écoute → conversation → confirmation → exécution → synthèse,
avec interruption immédiate (barge-in) et journalisation facultative.

## Ajouter une intégration tierce

1. Créer (ou étendre) un contrôleur dans un module `feature/*`.
2. Déclarer l'intention correspondante dans `VoxIntent` (core:model).
3. Ajouter la règle NLU correspondante dans `RuleBasedFrenchParser`.
4. Brancher l'exécution dans `IntentRouter` (avec politique de confirmation).
Le cœur (`ai:*`, `core:*`) n'est jamais modifié pour une intégration.
