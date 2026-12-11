# Génération de l'AAB de production

## 1. Créer une clé de signature

```bash
keytool -genkeypair -v -keystore voxdrive-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias voxdrive
```

Conservez la clé en lieu sûr : elle signe toutes les mises à jour.
Ne la commitez jamais dans le dépôt.

## 2. Configurer la signature

Créez `keystore.properties` à la racine (hors dépôt via .gitignore — déjà ignoré) :

```properties
storeFile=/chemin/vers/voxdrive-release.jks
storePassword=********
keyAlias=voxdrive
keyPassword=********
```

Ajoutez dans `app/build.gradle.kts` :

```kotlin
import java.util.Properties

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    signingConfigs {
        create("release") {
            storeFile = keystoreProps["storeFile"]?.let { file(it) }
            storePassword = keystoreProps["storePassword"] as String?
            keyAlias = keystoreProps["keyAlias"] as String?
            keyPassword = keystoreProps["keyPassword"] as String?
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

## 3. Générer l'AAB

```bash
./gradlew bundleRelease
# → app/build/outputs/bundle/release/app-release.aab
```

Vérifier l'APK universel localement si besoin :

```bash
bundletool build-apks --bundle=app/build/outputs/bundle/release/app-release.aab \
  --output=voxdrive.apks --mode=universal
```

## 4. Publier sur Google Play

1. Play Console → créer l'application « VoxDrive AI ».
2. Renseigner la fiche, la politique de confidentialité ([docs/PRIVACY.md](PRIVACY.md)),
   le questionnaire de données sensibles (contacts, micro, SMS, journal d'appels).
3. Importer l'AAB dans un canal de test (interne → fermé → production).
4. Audits attendus : permissions sensibles (SMS/appels — déclaration d'usage),
   politique Accessibility (non utilisé en Phase 1), contenu.

Coûts : compte Google Play **25 $** une fois. Aucun autre coût obligatoire
(voir [COSTS.md](COSTS.md) pour les services optionnels).
