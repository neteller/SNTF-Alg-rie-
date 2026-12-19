# Guide de mise à jour complète par APK via GitHub Releases — SNTF Algérie

## 1. Analyse de l'architecture réelle de l'application

Le projet **SNTF Algérie** (`com.aistudio.sntfalgerie.rzkmqv`) est une application Android **100 % native en Kotlin + Jetpack Compose + Material 3** (base Room `sntf_db` pour les favoris et `SharedPreferences` `sntf_prefs` pour le thème et la langue).

- Il n'y a **ni React, ni HTML/CSS/JS, ni WebView**.
- Une mise à jour de fichiers JSON ou web seuls ne peut donc **jamais** modifier le code compilé, les écrans Compose, les algorithmes ni les ressources Android.
- La solution implémentée met à jour **l'intégralité de l'application Android via un nouvel APK** publié sur **GitHub Releases**, tout en conservant les données locales (favoris, thème, langue et configuration).

*(Remarque : si une application utilisait une WebView hybride, il faudrait mettre à jour ses ressources locales ou son wrapper natif ; ici tout est natif et remplacé proprement par l'APK complet.)*

---

## 2. Architecture du système de mise à jour implémenté

### Composants principaux (`app/src/main/java/com/example/data/update/`)
1. **`AppUpdateConfig.kt` & `AppUpdateModels.kt`** :
   - Définit l'état complet (`AppUpdateUiState`, `GitHubReleaseInfo`, `DownloadProgress`, `AppUpdateStatus`, `AppUpdateError`) et la comparaison des versions (`versionCode` prioritaire, puis comparaison sémantique de `versionName`).
2. **`AppUpdateValidator.kt`** :
   - Normalise le dépôt saisi (`proprietaire/depot` ou URL HTTPS GitHub).
   - Impose **HTTPS uniquement** sur une liste stricte d'hôtes GitHub (`api.github.com`, `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com`, `raw.githubusercontent.com`).
   - Récupère le numéro de version, le lien direct de l'APK, la date de publication, les notes de version, la taille exacte et le **hash SHA-256** (depuis `update-metadata.json`, `*.apk.sha256`, le champ `digest` de l'API GitHub, ou `SHA256: <hex>` dans les notes de release).
3. **`GitHubReleaseClient.kt`** :
   - `OkHttpAppUpdateTransport` (TLS 1.2/1.3, vérification de chaque redirection HTTPS, reprise de téléchargement HTTP `Range: bytes=...`).
   - `GitHubReleaseRepository` : contrôle l'intégrité SHA-256 avant de valider l'APK téléchargé et réutilise un APK déjà vérifié en cache sans retéléchargement inutile.
4. **`ApkPackageVerifier.kt`** :
   - Contrôle l'archive APK téléchargée avant de lancer l'installateur Android :
     - même `packageName` (`com.aistudio.sntfalgerie.rzkmqv`) ;
     - `versionCode` strictement supérieur à la version installée ;
     - compatibilité `minSdk <= Build.VERSION.SDK_INT` ;
     - correspondance exacte du certificat de signature **SHA-256** avec l'application déjà installée.
5. **`ApkInstaller.kt` & `AppUpdateNotifier`** :
   - Vérifie l'autorisation système « Sources inconnues » (`canRequestPackageInstalls()` / `ACTION_MANAGE_UNKNOWN_APP_SOURCES`).
   - Utilise l'API officielle **`PackageInstaller` (`PackageInstaller.Session`)** pour installer la nouvelle version **sur place** sans désinstallation manuelle et sans perte de données.
   - Affiche une notification système Android (`POST_NOTIFICATIONS` sur Android 13+) lorsque une mise à jour automatique est détectée, et ouvre directement l'écran de mise à jour au clic.

### Permissions et manifeste (`app/src/main/AndroidManifest.xml`)
- `android.permission.REQUEST_INSTALL_PACKAGES` : requis par Android pour lancer la mise à jour d'un APK hors Play Store.
- `android.permission.POST_NOTIFICATIONS` : demandé uniquement sur Android 13+ lorsque la vérification automatique est activée.
- `androidx.core.content.FileProvider` (`res/xml/file_paths.xml`) configuré sur `files-path` (`updates/`).

---

## 3. Configuration du dépôt GitHub (IMPORTANT)

### A. Définir votre dépôt GitHub dans l'application
1. Dans `app/src/main/java/com/example/data/update/AppUpdateConfig.kt`, remplacez :
   ```kotlin
   const val DEFAULT_GITHUB_REPO = "<OWNER>/<REPO>"
   ```
   par votre dépôt réel, par exemple :
   ```kotlin
   const val DEFAULT_GITHUB_REPO = "votre-pseudo/sntf-algerie-android"
   ```
2. Vous pouvez aussi modifier ou tester un autre dépôt public directement depuis l'interface **Paramètres -> Mise à jour de l'application**.

*(Le système fonctionne sans aucun jeton ou clé secrète dans l'APK sur les dépôts GitHub publics.)*

### B. Règle critique de signature (Keystore identique obligatoire)
Pour qu'Android accepte de **remplacer l'application sans la désinstaller** (et conserve vos favoris Room + réglages), **l'ancien APK et le nouvel APK doivent obligatoirement être signés avec exactement le même certificat (keystore)** :

- **Option recommandée (Release dédiée)** :
  1. Générez une clé de signature dédiée une seule fois :
     ```bash
     keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
       -keyalg RSA -keysize 2048 -validity 10000
     ```
  2. Encodez le keystore en Base64 :
     ```bash
     base64 -w 0 my-upload-key.jks
     ```
  3. Dans **GitHub -> Settings -> Secrets and variables -> Actions**, ajoutez :
     - `KEYSTORE_BASE64` (contenu Base64 de `my-upload-key.jks`)
     - `STORE_PASSWORD` (mot de passe du keystore)
     - `KEY_PASSWORD` (mot de passe de l'alias `upload`)
  4. Le workflow `.github/workflows/blank.yml` détectera automatiquement ces secrets et compilera `:app:assembleRelease` avec ce certificat constant.

- **Option test / debug cohérente** :
  - Si vous n'ajoutez pas les secrets Release, le workflow utilise le fichier `debug.keystore.base64` du dépôt pour signer tous les builds avec la même clé debug (utilisez uniquement pour vos tests ou une distribution privée ; ne révoquez jamais ce fichier entre deux versions).

> ⚠️ **Attention** : si vous changez de keystore entre v1.0 et v1.1, Android refusera l'installation sur place (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

---

## 4. Publier une nouvelle version sur GitHub Releases

1. Ouvrez `app/build.gradle.kts` et incrémentez **obligatoirement** `versionCode` et `versionName` :
   ```kotlin
   versionCode = 2
   versionName = "1.1.0"
   ```
2. Validez et poussez un tag Git commençant par `v` :
   ```bash
   git add app/build.gradle.kts
   git commit -m "Release v1.1.0 (build 2)"
   git tag v1.1.0
   git push origin main --tags
   ```
3. GitHub Actions (`.github/workflows/blank.yml`) se lance automatiquement et attache 3 fichiers à la GitHub Release `v1.1.0` :
   - `SNTF-Algerie.apk`
   - `SNTF-Algerie.apk.sha256`
   - `update-metadata.json` (`versionName`, `versionCode`, `minSdk`, `sizeBytes`, `sha256`)

---

## 5. Limites système Android et règles Google Play

- **Confirmation utilisateur obligatoire sur Android standard** : sans privilèges système ou gestionnaire MDM/Device Owner, Android affiche toujours sa boîte de dialogue officielle « Voulez-vous mettre à jour cette application ? » via `PackageInstaller`. L'application ne promet jamais d'installation silencieuse cachée.
- **Distribution hors Google Play uniquement** : ce système d'auto-mise à jour par APK GitHub (`REQUEST_INSTALL_PACKAGES`) est conçu pour une distribution directe (GitHub Releases, site web, APK partagé). Si vous publiez un jour l'application sur le **Google Play Store**, retirez `REQUEST_INSTALL_PACKAGES` et utilisez les mises à jour natives de Google Play (ou Play In-App Updates), conformément au règlement Google Play.

---

## 6. Vérification et test de bout en bout

1. Configurez `DEFAULT_GITHUB_REPO` et publiez une première version (`versionCode = 1`, `versionName = "1.0"`, tag `v1.0`) installée sur votre téléphone.
2. Ajoutez un trajet favori dans SNTF Algérie pour vérifier la conservation des données.
3. Passez `versionCode = 2`, `versionName = "1.1"`, créez le tag `v1.1` et attendez la fin de l'action GitHub.
4. Ouvrez l'app v1.0 sur votre téléphone :
   - La vérification automatique (ou le bouton **Vérifier les mises à jour**) détecte `v1.1`.
   - Cliquez sur **Mettre à jour maintenant**.
   - Vérifiez la barre de progression, la demande éventuelle d'autorisation « Installer des applis inconnues », la fenêtre officielle Android de mise à jour, puis la bannière de confirmation au redémarrage.
   - Vérifiez que vos favoris, langue et thème sont toujours intacts.
