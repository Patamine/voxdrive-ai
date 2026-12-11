# Étude de faisabilité technique

Classification des fonctionnalités demandées sur Android 10 → 15 (API 29 → 35),
avec les API publiques à jour. Légende :

- **A** — réalisable avec les API Android standards
- **B** — réalisable avec des autorisations particulières (permissions sensibles, accès spéciaux)
- **C** — réalisable avec un rôle système spécifique (RoleManager)
- **D** — dépendante d'une application tierce (intégrations officielles)
- **E** — partiellement réalisable (limites documentées)
- **F** — impossible avec les API publiques

## Activation de l'assistant

| Fonction | Cat. | Détail |
|---|---|---|
| Activation par bouton / notification permanente | A | Foreground Service (type `microphone`) + notification d'action |
| Mot-clé vocal « Hey Vox » | E | Aucune API système. Nécessite Porcupine/Vosk (E). Le stub et l'UI sont prêts |
| Activation kit mains libres / écouteurs Bluetooth | E | Android n'expose pas les boutons du kit à une app classique ; média via MediaButton possible. Activation ACL à la connexion : A |
| Commandes du véhicule | F | Aucune API publique générique |
| Assistant numérique par défaut | C | Rôle `ROLE_VOICE_INTERACTION` + `VoiceInteractionService` (prévu Phase 2) |
| Écran éteint | B | Service au premier plan ; lecture/notification selon restrictions constructeur |
| Reconnaissance en environnement bruité, anti-écho | E | Selon le moteur de reconnaissance du téléphone ; `EXTRA_PREFER_OFFLINE` proposé |

## Appels

| Fonction | Cat. | Détail |
|---|---|---|
| Appeler contact / numéro / dernier numéro | A/B | `TelecomManager.placeCall` (B: `CALL_PHONE`), repli `ACTION_DIAL` (A) |
| Décrocher / refuser / raccrocher | C | `InCallService` avec rôle `ROLE_DIALER` |
| Réponse par bouton du casque | A | Session multimédia / InCallService |
| Haut-parleur, route audio | C | `InCallService.setAudioRoute` |
| Double appel, fusion, attente | C/E | `Call.conference/hold/unhold` avec rôle dialer ; dépend aussi de l'opérateur |
| « Qui m'appelle ? » | C | `InCallService` + TTS |
| Double SIM | E | `PhoneAccountHandle` listables ; choix par défaut du système |
| Contrôle des appels VoIP (WhatsApp…) | D | Aucune API générique ; `ConnectionService` uniquement si l'app tierce l'expose |
| Reconnaissance vocale simultanée à un appel | F/E | Le micro est capté par l'appel ; impossibilité matérielle souvent. L'app le signale |

## Messages

| Fonction | Cat. | Détail |
|---|---|---|
| SMS dictés + confirmation | B | `SmsManager` (`SEND_SMS`) ; étapes préparé/transmis/envoyé/livré via `PendingIntent` |
| SMS/MMS lus | B | `NotificationListenerService` ou fournisseurs SMS ( lecture: `READ_SMS`) |
| Réponse aux messages (WhatsApp, Telegram…) | B/D | `RemoteInput` sur les notifications compatibles (B) ; API tierces inexistantes pour l'envoi direct (D) |
| Messages vocaux WhatsApp : lecture, pause, transcription | E/F | Aucune API publique ; transcription seulement si fichier accessible (non garanti) |
| Traduction / reformulation / résumé | D | Nécessite un modèle distant (opt-in) ou local (Phase 3) |
| Programmation d'envoi | D/E | SMS : non standard ; messageries : selon fonctionnalités natives |

## Fichiers et partage

| Fonction | Cat. | Détail |
|---|---|---|
| Envoyer photo/document par app tierce | E | `ACTION_SEND` + `FileProvider` ouvre l'app avec la pièce jointe ; l'envoi final exige souvent un appui |
| Photo Picker / MediaStore | A | Sélection vocale par date/heure limitée aux métadonnées |
| Partage de position | A | `geo:` / extra `EXTRA_TEXT` via `ACTION_SEND` |

## Contrôle du téléphone

| Fonction | Cat. | Détail |
|---|---|---|
| Volume | A | `AudioManager` |
| Lampe torche | B | `CameraManager.setTorchMode` + `CAMERA` |
| Luminosité | B | `Settings.System` + permission `WRITE_SETTINGS` (Phase 2) |
| Ne pas déranger | B | `NotificationManager` + accès spécial |
| Alarmes / minuteurs | A | Intents `AlarmClock` |
| Calendrier | A/B | Intents ou `CalendarContract` |
| Verrouiller l'écran | F/E | Aucune API publique ; Device Admin est une piste mais lourde (non retenu) |
| Ouvrir réglages Wi-Fi/BT | A | `Settings.Panel` |

## Intelligence artificielle

| Fonction | Cat. | Détail |
|---|---|---|
| NLU local déterministe (commandes fréquentes) | A | Règles françaises — implémenté |
| Multi-tours, confirmations, corrections | A | Moteur de conversation — implémenté |
| Compréhension libre (LLM) | D | Cloud opt-in (`LlmGateway`) ou modèle embarqué (Phase 3, contraintes RAM) |
| Reconnaissance hors connexion | E | `EXTRA_PREFER_OFFLINE` + reconnaissance embarquée (selon appareil) ; Vosk/whisper.cpp en Phase 3 |

## Navigation / multimédia

| Fonction | Cat. | Détail |
|---|---|---|
| Lancer navigation | A | Intent `geo:` (Maps/Waze) |
| Temps d'arrivée | D | Aucune API publique Maps/Waze générique |
| Contrôles musique | A | Touches médias / MediaController |
| Android Auto | E | Catégories d'app dédiées ; conductor-apps soumises à revue Google |

## Conclusion

Le MVP livré couvre toutes les fonctions A/B/C essentielles avec un chemin
100 % local. Les fonctions D/E sont indiquées à l'utilisateur avec des
alternatives officielles, jamais avec une promesse non tenue.
