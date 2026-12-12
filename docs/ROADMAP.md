# Feuille de route

## Phase 1 — MVP fonctionnel ✅ (livré, v0.1.0)
- [x] Interface principale (accueil, états, micro, onde sonore)
- [x] Reconnaissance vocale française + synthèse + barge-in
- [x] Moteur de commandes local (NLU règles) + moteur conversation multi-tours
- [x] Recherche contacts (surnoms, homonymes) + appels (Telecom)
- [x] SMS dictés avec confirmation + états préparé/transmis/envoyé/livré
- [x] Ouverture d'applications, volume, torche, heure/date/batterie, alarmes
- [x] Lecture des notifications + réponse RemoteInput
- [x] Mode conduite + activation Bluetooth enregistrée
- [x] Gestion des permissions + écran Diagnostic honnête
- [x] Historique facultatif (Room), réglages (DataStore)
- [x] Tests unitaires (48) + tests instrumentés
- [x] Workflow CI GitHub Actions (build + tests à chaque push/PR)

## Phase 2 — Fonctions avancées
- [x] Adaptateur mot-clé Porcupine (clé via propriété Gradle `voxPorcupineAccessKey`, jamais dans le dépôt ; `.ppn` personnalisé depuis assets/keywords)
- [x] Téléphone par défaut (demande assistée ROLE_DIALER dans l'écran Diagnostic)
- [x] Double appel : attente, reprise, fusion (Call.hold/unhold/conference) + commandes vocales françaises
- [x] Partage de fichiers vocal (MediaStore, ACTION_SEND, position geo:) avec annonce et confirmation
- [x] Intents de navigation avancés : favoris maison/travail (DataStore) + prochains rendez-vous (CalendarContract, READ_CALENDAR)
- [x] Assistant vocal par défaut (VoxVoiceInteractionService ROLE_VOICE_INTERACTION + session minimale, sélection utilisateur dans les réglages système)
- [ ] Android Auto : reporté — nécessite un MediaBrowserService complet et la validation de Google (catégories conductor) ; les commandes multimédias fonctionnent déjà via MediaSession

## Phase 3 — Intelligence artificielle
- [x] Cloud opt-in via LlmGateway : CloudLlmGateway (API Mistral, clé via propriété Gradle `voxMistralApiKey` jamais dans le dépôt, consentement Réglages, seul le texte de la demande est transmis, exécution toujours locale et validée)
- [ ] LLM local embarqué (modèle léger) — reporté : nécessite un runtime embarqué (llama.cpp) et un modèle lourd ; l'interface LlmGateway est prête
- [x] Reformulation (TextRefiner local : professionnel, plus court, plus poli) — enrichissement LLM possible plus tard
- [x] Traduction ML Kit embarquée (MlKitTranslator, détection de langue, modèles téléchargés une fois puis hors connexion)
- [x] Résumés des messages (MessageSummarizer local, groupement par expéditeur)
- [ ] Reconnaissance hors connexion améliorée (whisper.cpp/Vosk) — reporté, coût d'intégration élevé
- [x] Personnalisation des commandes utilisateur (phrase déclencheuse → commande, réglages + DataStore)
- [x] Gestion fine des ambiguïtés (AmbiguityRegistry : « le premier », « Sophie » après une liste de contacts)

## Phase 4 — Accessibilité et industrialisation
- [x] AccessibilityService encadré (lecture d'écran, appui par libellé, défilement ; une commande = une action, jamais d'actions autonomes ; champs sensibles exclus ; activation par l'utilisateur dans les réglages)
- [ ] Optimisation énergétique (Doze, politiques de service) — en partie couverte par le service premier plan type microphone ; mesure réelle à faire sur appareil
- [ ] Batterie de tests multi-constructeurs (Samsung, Xiaomi, Pixel…) — nécessite des appareils physiques
- [ ] Tests Bluetooth en conditions réelles automobile — nécessite un véhicule
- [ ] Audit sécurité + conformité Google Play + publication — à faire avant toute mise en ligne
