# Coûts des services externes

## Inclus dans la version actuelle — 0 €

| Service | Coût |
|---|---|
| Reconnaissance vocale Android (locale ou Google) | 0 € |
| Synthèse vocale Android | 0 € |
| API Telecom / SMS / Contacts / Notifications | 0 € |
| Hébergement du code (GitHub) | 0 € (dépôt privé/public gratuit) |
| Compte Google Play (publication) | 25 $ une seule fois |

## Services optionnels (Phases 2-3)

| Service | Usage | Tarif public indicatif |
|---|---|---|
| **Picovoice Porcupine** | Mot-clé « Hey Vox » personnalisable, embarqué | Gratuit pour 1 utilisateur / 3 mots-clés (clef développeur personnelle) ; offres Pro à partir de ~325 $/mois pour usage commercial étendu |
| **Vosk** (alternative mot-clé + STT embarqué) | Modèles français embarqués | 0 € — Apache 2.0, modèles libres |
| **whisper.cpp** (STT embarqué) | Transcription locale de qualité | 0 € — MIT, modèles OpenAI libres |
| **API LLM** (Mistral, GPT…) pour l'IA distante opt-in | Compréhension avancée, résumés, traduction | À l'usage, quelques euros par million de tokens ; désactivée par défaut |
| **Traduction on-device** (ML Kit) | Traduction de messages | 0 € (SDK Google, usage local) |

## Recommandations

- Phase 2/3 hors connexion : Vosk (STT + mot-clé) = 0 € de licence.
- Porcupine seulement si l'expérience « Hey Vox » doit rivaliser avec
  les assistants natifs ; la clef développeur est personnelle et **ne doit
  jamais être intégrée en dur dans un APK public**. L'adaptateur
  `PorcupineWakeWordDetector` la lit depuis la propriété Gradle
  `voxPorcupineAccessKey` (ex. `gradle assembleDebug -PvoxPorcupineAccessKey=...`,
  ou `voxPorcupineAccessKey=...` dans `~/.gradle/gradle.properties`). Sans clé,
  la détection reste indisponible sans rien casser.
- L'API LLM (optionnelle) est implémentée via `CloudLlmGateway` : clé injectée
  par la propriété Gradle `voxMistralApiKey` (jamais dans le dépôt), activée
  uniquement avec le consentement utilisateur dans les Réglages, et utilisée
  seulement pour les demandes incomprises en local.
- L'API LLM n'est activée qu'avec le consentement utilisateur ; prévoir un
  proxy serveur (clé jamais embarquée dans l'APK) et plafonner le coût par
  utilisateur.
