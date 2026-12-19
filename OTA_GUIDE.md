# Guide du système de mise à jour OTA (GitHub) — SNTF Algérie

## 1. Analyse réelle de l'architecture du projet

L'application **SNTF Algérie** (`com.aistudio.sntfalgerie.rzkmqv`) est une application Android **100 % native** :

- **Langage** : Kotlin
- **Interface** : Jetpack Compose + Material Design 3 (bilingue FR/AR + RTL + mode Clair/Sombre)
- **Données locales utilisateur** : Room (`sntf_db` pour les favoris) + `SharedPreferences` (`sntf_prefs` pour langue/thème)
- **Réseau** : OkHttp 4 (`ConnectionSpec.MODERN_TLS` — HTTPS uniquement)
- **Aucune WebView / React / HTML / CSS / JavaScript**

Par conséquent, la solution OTA la plus professionnelle, sûre et conforme à **Google Play** consiste à mettre à jour de manière différentielle **les fichiers de données JSON des horaires** (gares, lignes, trains banlieue Est/Ouest/Aéroport, grandes lignes, suggestions et date d'effet), sans jamais télécharger ni exécuter de code (`.dex`, `.jar`, `.so`, scripts).

---

## 2. Limitations Android natives (important)

Ce système **peut mettre à jour sans réinstaller l'APK** :
- Toutes les **gares** (noms FR/AR, codes, branches)
- Toutes les **lignes** et leurs sous-titres FR/AR
- Tous les **horaires de trains** (banlieue Est/Tizi-Ouzou, Ouest/Zéralda/Aéroport, Grandes lignes, jours de circulation, notes)
- Les **trajets suggérés** et la **date d'effet du programme**

Ce système **ne peut PAS modifier sans compiler/publier un nouvel APK** :
- Le code Kotlin / Jetpack Compose (nouveaux écrans, design, logique du moteur de correspondance)
- Les icônes, polices, animations ou ressources compilées
- Les permissions Android ou les dépendances Gradle

> Toute tentative de mise à jour de code natif à distance viole la sécurité Android et la politique *Dynamic Code Loading (DCL)* de Google Play.

---

## 3. Structure des fichiers sur GitHub

```text
<racine-du-depot>/
├── ota/
│   ├── version.json                   # Manifeste signé / haché lu par l'app
│   └── data/
│       ├── metadata.json              # Dates d'effet FR/AR & site officiel
│       ├── stations.json              # Gares (banlieue + grandes lignes)
│       ├── lines.json                 # Lignes et sens inverses
│       ├── suggestions.json           # Trajets suggérés
│       ├── trains_east.json           # Alger–Thénia & Thénia–Oued Aissi
│       ├── trains_west.json           # Ouest, Zéralda, Aéroport, Transversales
│       └── trains_long_distance.json  # Touggourt, Batna, Oran, Annaba, Béjaïa, Tébessa, Béchar
├── scripts/
│   └── generate_ota_manifest.py       # Script de validation JSON + SHA-256 + signature optionnelle
└── .github/
    └── workflows/
        └── ota-manifest.yml           # Automatisation GitHub Actions optionnelle
```

---

## 4. Architecture Android implémentée

Tous les nouveaux composants sont dans `app/src/main/java/com/example/data/ota/` :

| Fichier | Rôle |
| --- | --- |
| `OtaConfig.kt` | URL par défaut, liste blanche HTTPS GitHub (`raw.githubusercontent.com`, `*.github.io`), limites de taille, clé publique ECDSA optionnelle |
| `OtaModels.kt` | Modèles `OtaManifest`, `OtaFileEntry`, `OtaScheduleBundle`, `OtaUiState`, comparateur de versions |
| `OtaValidator.kt` | Validation HTTPS/liste blanche, anti path-traversal (`canonicalPath`), calcul SHA-256, vérification de signature `SHA256withECDSA`, validation sémantique complète avant installation |
| `OtaBundleCodec.kt` | Encodage / décodage `org.json` propre (zéro dépendance supplémentaire) |
| `OtaStorageManager.kt` | Stockage isolé dans `filesDir/ota/` : `current/`, `previous/`, `staging/`, `cache/` (par SHA-256), `partial/` (reprise HTTP `Range`) + préférences `sntf_ota_prefs` séparées de Room et `sntf_prefs` |
| `OtaUpdater.kt` | Vérification distante, téléchargement **différentiel** (ne télécharge que les fichiers nouveaux/modifiés), reprise sur coupure, cache SHA-256, installation **atomique** et **rollback automatique** |

### Intégration non destructive
- `SntfScheduleData.kt` conserve les horaires compilés comme **base de secours intégrée**.
- L'application charge le bundle OTA validé au démarrage (`SntfViewModel`), invalide automatiquement le cache de `SntfTransferEngine`, et rafraîchit l'interface immédiatement via `scheduleVersion: StateFlow<Int>`.
- **Les favoris Room (`sntf_db`), la langue (FR/AR) et le thème (Clair/Sombre) ne sont jamais touchés.**
- Le bouton **Paramètres** (icône engrenage dans l'en-tête avec pastille rouge lorsqu'une mise à jour est disponible) ouvre `OtaSettingsSheet.kt`.

---

## 5. Sécurité intégrée

- **HTTPS obligatoire** (TLS 1.2/1.3 uniquement via `ConnectionSpec.MODERN_TLS`).
- **Liste blanche stricte d'hôtes GitHub** (`raw.githubusercontent.com`, `github.com`, `objects.githubusercontent.com`, `*.github.io`) vérifiée aussi sur chaque redirection HTTP.
- **Aucun token / secret GitHub** dans le code Android (dépôt public en lecture seule).
- **Chemins confinés** : seuls les fichiers `data/<nom>.json` sont acceptés.
- **Empreintes SHA-256 vérifiées** pour chaque fichier téléchargé et une seconde fois avant le remplacement atomique.
- **Signature numérique optionnelle** `SHA256withECDSA` (P-256) : si vous renseignez `PUBLIC_SIGNING_KEY_BASE64` dans `OtaConfig.kt` et le secret GitHub Actions `OTA_SIGNING_PRIVATE_KEY`, tout manifeste non signé ou altéré est bloqué.

---

## 6. Publier une mise à jour d'horaires sur GitHub

1. **Modifiez** uniquement le ou les fichiers JSON concernés dans `ota/data/` (ex. `ota/data/trains_long_distance.json`).
2. **Régénérez `ota/version.json`** :
   ```bash
   python3 scripts/generate_ota_manifest.py \
     --version 1.0.1 \
     --base-url https://raw.githubusercontent.com/<VOTRE_COMPTE>/<VOTRE_REPO>/main/ota \
     --notes-fr "Mise à jour des horaires Alger - Tébessa" \
     --notes-ar "تحديث مواقيت قطار الجزائر - تبسة"
   ```
   *(Vous pouvez aussi utiliser GitHub Pages : `https://<VOTRE_COMPTE>.github.io/<VOTRE_REPO>/ota`.)*
3. **Poussez sur GitHub** :
   ```bash
   git add ota/
   git commit -m "chore(ota): publish timetable v1.0.1"
   git push origin main
   ```
4. **Côté application** :
   - Définissez l'URL par défaut dans `OtaConfig.DEFAULT_MANIFEST_URL` (pour les futurs APK), **OU** saisissez-la directement dans **Paramètres → URL HTTPS du manifeste GitHub**.
   - Les utilisateurs recevront la notification automatiquement au démarrage (toutes les 6 h si la vérification automatique est activée) ou via **« Vérifier les mises à jour »**.
   - **Seul `trains_long_distance.json` sera téléchargé** (les 6 autres fichiers inchangés sont réutilisés localement).

---

## 7. Comment tester le système

### A. Tests unitaires automatisés (déjà inclus)
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.OtaUpdaterTest"
```
Vérifie :
- Validation SHA-256 (valide et fichier corrompu rejeté)
- Blocage des URL HTTP, hôtes non-GitHub, IP privées et `..` (path traversal)
- Téléchargement **différentiel** (les fichiers inchangés ne sont PAS retéléchargés)
- Réutilisation du cache SHA-256
- Installation atomique + sauvegarde + **rollback automatique** en cas d'échec ou de fichier corrompu
- Validation sémantique rejetant des horaires non monotones ou une gare inconnue
- Mise à jour live de `SntfScheduleData.findJourneys()` puis restauration via `resetToBuiltIn()`

### B. Test de bout en bout avec votre dépôt GitHub
1. Publiez `ota/` sur votre dépôt public GitHub.
2. Dans l'app, ouvrez **Paramètres** (icône engrenage) → saisissez `https://raw.githubusercontent.com/<VOTRE_COMPTE>/<VOTRE_REPO>/main/ota/version.json` → **Enregistrer**.
3. Appuyez sur **« Vérifier les mises à jour »** : le statut affiche `Vos horaires sont à jour` si `dataVersion == "1.0.0"`.
4. Modifiez un horaire dans `ota/data/trains_long_distance.json`, lancez `scripts/generate_ota_manifest.py --version 1.0.1 ...`, puis poussez sur GitHub.
5. Relancez **« Vérifier les mises à jour »** : l'app affiche la pastille de mise à jour, indique `1 fichier(s) à télécharger • 6 inchangé(s)`, télécharge le fichier avec la barre de progression, vérifie le SHA-256, installe et rafraîchit instantanément les horaires.
6. Testez le bouton **« Restaurer la version précédente »** pour vérifier le retour instantané à la version sauvegardée.

---

## 8. (Optionnel) Activer la signature ECDSA P-256

```bash
# 1. Générer la paire de clés ECDSA P-256 (gardez la clé privée secrète !)
openssl ecparam -name prime256v1 -genkey -noout -out ota_private.pem
openssl ec -in ota_private.pem -pubout -outform DER | base64 -w 0
```
- Copiez la sortie Base64 de la **clé publique** dans `OtaConfig.PUBLIC_SIGNING_KEY_BASE64`.
- Ajoutez le contenu de `ota_private.pem` dans les **Secrets GitHub Actions** sous le nom `OTA_SIGNING_PRIVATE_KEY` (ne commitez **jamais** `ota_private.pem`).
