# VoxDrive AI

Assistant vocal Android intelligent, conçu pour la conduite et l'accessibilité.
Contrôlez votre téléphone par la voix en français : appels, SMS, applications,
volume, notifications, mode conduite — sans jamais toucher l'écran pour les
opérations compatibles.

> « Hey Vox, appelle maman. » — « J'appelle maman sur son mobile. »

## Périmètre réel (version 0.1.0 — Phase 1 / MVP)

Cette version contient **uniquement des fonctionnalités réellement implémentées**,
avec les API publiques Android. Les limites sont documentées honnêtement, à la
fois dans ce README, dans l'écran Diagnostic de l'application et dans
[docs/FEASIBILITY.md](docs/FEASIBILITY.md).

### Fonctionnel dès l'installation

| Fonction | API utilisée | Condition |
|---|---|---|
| Reconnaissance vocale française (continue, partielle) | `SpeechRecognizer` | Permission micro |
| Synthèse vocale française, barge-in (interrompre l'assistant en parlant) | `TextToSpeech` | Moteur TTS installé |
| Appels : contact, numéro, dernier numéro | `TelecomManager.placeCall` / `ACTION_DIAL` | Permission téléphone |
| Décrocher / refuser / raccrocher / haut-parleur | `InCallService` | Être téléphone par défaut (rôle `ROLE_DIALER`) |
| Annonce des appels entrants | `InCallService` + TTS | Être téléphone par défaut |
| SMS dictés avec confirmation vocale | `SmsManager` + `PendingIntent` | Permission SMS |
| SMS préparé à l'écran (sans permission) | `ACTION_SENDTO` | — |
| Lecture des messages via notifications | `NotificationListenerService` | Accès spécial « Notifications » |
| Réponse aux notifications compatibles | `RemoteInput` | Notification avec réponse rapide |
| Ouverture d'applications par la voix | `PackageManager` + intents lanceurs | Application installée |
| Volume (up/down/%) | `AudioManager` | — |
| Lampe torche | `CameraManager.setTorchMode` | Permission caméra |
| Heure, date, batterie | API système | — |
| Alarmes / minuteurs | intents `AlarmClock` | Application horloge compatible |
| Navigation GPS | intent `geo:` | Google Maps / Waze installé |
| Contrôle musique (play/pause/suivant/précédent) | touches médias `AudioManager` | Lecteur compatible |
| Mode conduite (auto à la connexion Bluetooth enregistrée) | `BroadcastReceiver` ACL + `DataStore` | Permission Bluetooth |
| Commandes multi-tours, confirmations, corrections (« annule le dernier mot », « remplace X par Y ») | moteur de conversation local | — |
| Historique des commandes (facultatif, supprimable) | Room | — |
| 100 % local et hors connexion pour le chemin principal | règle NLU locale | — |

### Non inclus (et pourquoi)

- **Mot-clé « Hey Vox » toujours à l'écoute** : nécessite un moteur embarqué
  (Picovoice Porcupine, clé personnelle). L'interface est prête, l'activation se
  fait par notification, bouton, Bluetooth ou mode conduite. Voir [docs/COSTS.md](docs/COSTS.md).
- **Envoi vocal WhatsApp/Telegram/Signal** : ces applications n'exposent pas
  d'API publique d'envoi fiable. L'assistant l'explique et propose l'alternative
  (préparation à l'écran, réponse via notification quand possible).
- **Contrôle d'applications tierces (clics, saisie)** : `AccessibilityService`
  est prévu en Phase 4, conformément aux règles Google Play ; il n'est pas
  activé dans cette version.
- **IA conversationnelle distante** : interface `LlmGateway` prête, désactivée
  par défaut, activable uniquement avec consentement explicite.

## Architecture

16 modules Gradle indépendants, Clean Architecture, MVVM, Kotlin 2.0,
Jetpack Compose + Material 3, Hilt, Room, DataStore, Coroutines/StateFlow.

```
app                      UI Compose, services Android, DI, orchestrateur vocal
core/model               modèle de domaine (intentions, canaux, états)
core/common              résultats, erreurs, dispatchers
core/security            politique de confirmation, restrictions conduite, assainissement
core/permissions         permissions, explications, diagnostic de capacités
core/data                Room (historique), DataStore (réglages)
core/designsystem        thème bleu nuit/turquoise, bouton micro, onde sonore
voice/engine             reconnaissance vocale, synthèse, interface mot-clé
ai/nlu                   parseur d'intentions français local (règles, hors connexion)
ai/conversation          moteur multi-tours, confirmations, corrections, références
feature/contacts         recherche contacts, surnoms, homonymes
feature/telephony        appels, InCallService, annonceurs d'appels
feature/messaging        SMS, NotificationListener, RemoteInput
feature/device           volume, torche, batterie, alarmes, ouverture d'apps
feature/media            contrôles multimédia
feature/driving          mode conduite
testing                  doublures de test (fakes)
```

Le cœur de sécurité : **le moteur d'IA ne peut jamais exécuter une action**.
Le parseur produit des `VoxIntent` typés, validés par `ConfirmationPolicy`
et exécutés uniquement par `IntentRouter` (moteur déterministe). Le contenu
des messages reçus est traité comme des données non fiables et n'est jamais
réinterprété comme une commande.

## Compilation

Voir [docs/INSTALL.md](docs/INSTALL.md) (guide détaillé) et
[docs/BUILD_AAB.md](docs/BUILD_AAB.md) (génération de l'AAB de production).

```bash
./gradlew assembleDebug        # APK : app/build/outputs/apk/debug/app-debug.apk
./gradlew test                 # tests unitaires
./gradlew connectedDebugAndroidTest   # tests instrumentés (appareil requis)
```

Configuration requise : JDK 17+, Android Studio Ladybug ou Gradle 8.9,
SDK Android 35, `minSdk 29` (Android 10), `targetSdk 35`.

## Sécurité et confidentialité

- Aucune conversation enregistrée par défaut ; historique désactivable et supprimable.
- Les contacts ne quittent jamais le téléphone dans le chemin principal.
- Chaque permission est expliquée dans l'écran Diagnostic.
- Confirmations vocales explicites avant tout envoi ou appel ambigu.
- Aucune clé API dans le code source ; l'IA distante est opt-in.
- Voir [docs/PRIVACY.md](docs/PRIVACY.md) (projet de politique de confidentialité RGPD).

## Avertissement

Le mode mains libres réduit les manipulations de l'écran mais **ne garantit
pas l'absence de distraction ni la conformité à toutes les réglementations
routières locales**. Restez attentif : la sécurité routière reste votre
responsabilité.
