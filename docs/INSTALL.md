# Guide d'installation détaillé

## 1. Prérequis

- **Android Studio Ladybug (2024.2.1) ou plus récent** — ou JDK 17+ avec Gradle 8.9
- SDK Android : **platform 35**, build-tools 35 (installés automatiquement par Android Studio)
- Un téléphone **Android 10 (API 29) minimum**
- Câble USB pour l'installation directe, ou l'APK signé

## 2. Récupérer le projet

```bash
git clone https://github.com/Patamine/voxdrive-ai.git
cd voxdrive-ai
```

## 3. Ouvrir dans Android Studio

1. `File > Open` → sélectionnez le dossier `voxdrive-ai`.
2. Laissez Android Studio indexer et synchroniser Gradle (téléchargement des dépendances).
3. Vérifiez : `File > Settings > Build > Gradle` → Gradle JDK **17 ou 21**.

## 4. Compiler et installer

### Depuis Android Studio
1. Branchez le téléphone, activez le **développement USB** et le **débogage USB**.
2. Sélectionnez l'appareil dans la barre d'outils puis ▶ (Run).
3. L'application `VoxDrive AI` s'installe et se lance.

### En ligne de commande

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Sur Windows remplacez `./gradlew` par `gradlew.bat`.

## 5. Premier lancement

1. Ouvrez **VoxDrive AI** et appuyez sur le bouton micro : accordez le **micro**.
2. Écran **Diagnostic** → « Demander les permissions » : contacts, téléphone, SMS, notifications.
3. « Accès aux notifications » → activez VoxDrive AI dans les réglages système (lecture des messages).
4. (Optionnel) Réglages système → Applications par défaut → **Téléphone** → choisissez VoxDrive AI
   pour décrocher/raccrocher/haut-parleur à la voix.
5. Revenez sur l'écran Accueil et essayez :
   - « Ouvre WhatsApp »
   - « Appelle le dernier numéro » (si le journal d'appels est accessible)
   - « Monte le volume »
   - « Envoie un SMS à [contact] pour lui dire que j'arrive » → confirmation « Oui »
   - « Mode conduite » (active/désactive)
   - « Annule » / « Stop »

## 6. Tests

```bash
./gradlew test                        # tests unitaires (30 tests)
./gradlew connectedDebugAndroidTest   # tests instrumentés sur appareil
```

## 7. Dépannage

| Problème | Cause | Solution |
|---|---|---|
| « Aucun moteur de reconnaissance vocale » | Google app désactivée | Activez/réinstallez l'appli Google, ou installez un moteur (ex. recherche vocale) |
| La reconnaissance échoue hors connexion | Moteur embarqué absent | Le téléphone doit télécharger la reconnaissance hors connexion (Réglages Google → recherche) |
| « Je dois être le téléphone par défaut » | Rôle dialer non accordé | Réglages → Applications par défaut → Téléphone |
| Aucun message lu | Accès notifications refusé | Diagnostic → « Accès aux notifications » |
| SMS non envoyés | Permission SMS refusée | Diagnostic → demander les permissions |
