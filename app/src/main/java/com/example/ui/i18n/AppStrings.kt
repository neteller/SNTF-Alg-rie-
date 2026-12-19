package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.example.data.model.AppLanguage
import java.util.Locale

@Immutable
data class AppStrings(
    val language: AppLanguage,
    val appName: String,
    val effectiveDateShort: String,
    val effectiveDateFull: String,
    val programDatePrefix: String,

    // Language selector
    val languageLabel: String,
    val actionSelectLanguage: String,

    // Navigation tabs
    val tabRoutes: String,
    val tabFavorites: String,
    val tabLines: String,

    // Common actions & labels
    val labelDeparture: String,
    val labelArrival: String,
    val actionSwapStations: String,
    val actionFavoriteAdd: String,
    val actionFavoriteRemove: String,
    val actionSearchStation: String,
    val actionClose: String,
    val actionBack: String,
    val actionOpenWebsite: String,
    val actionViewTimetable: String,
    val switchDirection: String,
    val switchToLightMode: String,
    val switchToDarkMode: String,

    // Filters
    val filterUpcoming: String,
    val filterTransfers: String,
    val showAllDay: String,
    val includeTransfersAction: String,

    // Route & journey screen
    val noDeparture: String,
    val oneDeparture: String,
    val noTrainsFound: String,
    val noTrainsFoundHint: String,
    val allTrainsDeparted: String,
    val allTrainsDepartedHint: String,
    val directNoStop: String,
    val viewStops: String,
    val sectionDirectTrains: String,
    val sectionTransferOptions: String,

    // Favorites screen
    val favoritesSubtitle: String,
    val favoritesEmptyTitle: String,
    val favoritesEmptyBody: String,
    val sectionPopularRoutes: String,
    val noMoreDeparturesToday: String,
    val schedulesCta: String,

    // Lines screen & detail
    val heroBannerTitle: String,
    val heroBannerSubtitle: String,
    val sectionLegend: String,
    val legendDailyDesc: String,
    val legendNoFridayDesc: String,
    val legendFridayOnlyDesc: String,
    val infoOtherLines: String,
    val servedStationsHint: String,

    // Station picker sheet
    val pickerDepartureTitle: String,
    val pickerArrivalTitle: String,
    val groupCentral: String,
    val groupEast: String,
    val groupKabylie: String,
    val groupWest: String,
    val groupZeralda: String,
    val groupAirport: String,
    val groupLongDistanceEast: String,
    val groupLongDistanceWest: String,
    val transferBadgeShort: String,
    val willSwapLabel: String,

    // Journey & train detail sheets
    val timelineTitle: String,
    val depShortPrefix: String,
    val arrShortPrefix: String,
    val tightConnectionLabel: String,
    val tightConnectionHint: String,

    // Accessibility
    val cdHeroTrain: String,

    // Snackbar messages
    val favoriteRemoved: String,

    // Settings & GitHub Releases APK updates
    val settingsTitle: String,
    val actionOpenSettings: String,
    val updateSectionTitle: String,
    val updateCurrentVersionLabel: String,
    val updateLatestVersionLabel: String,
    val updateNotCheckedYet: String,
    val updatePublishedAtLabel: String,
    val updateFileSizeLabel: String,
    val updateSha256Label: String,
    val updateNotesTitle: String,
    val updateActionCheck: String,
    val updateActionDownloadInstall: String,
    val updateActionInstallNow: String,
    val updateActionGrantPermission: String,
    val updateActionSaveRepo: String,
    val updateActionResetRepo: String,
    val updateActionOpenReleases: String,
    val updateAutoCheckTitle: String,
    val updateAutoCheckSubtitle: String,
    val updateRepoInputLabel: String,
    val updateRepoInputHelper: String,
    val updateStatusNotConfigured: String,
    val updateStatusChecking: String,
    val updateStatusUpToDate: String,
    val updateStatusAvailable: String,
    val updateStatusDownloading: String,
    val updateStatusVerifying: String,
    val updateStatusPermissionRequired: String,
    val updateStatusReadyToInstall: String,
    val updateStatusInstalling: String,
    val updateStatusUpdated: String,
    val updateRequirementsTitle: String,
    val updateRequirementsBody: String,
    val updateErrorOffline: String,
    val updateErrorInvalidRepo: String,
    val updateErrorHttp: String,
    val updateErrorRateLimited: String,
    val updateErrorRepoNotFound: String,
    val updateErrorNoReleasesPublished: String,
    val updateErrorNoApkAsset: String,
    val updateErrorNoRelease: String,
    val updateErrorMissingSha256: String,
    val updateErrorNetwork: String,
    val updateErrorIntegrity: String,
    val updateErrorPackage: String,
    val updateErrorVersion: String,
    val updateErrorSdk: String,
    val updateErrorSignature: String,
    val updateErrorPermissionDenied: String,
    val updateErrorCancelled: String,
    val updateErrorInstallFailed: String,
    val updateErrorStorage: String
) {
    val isArabic: Boolean
        get() = language == AppLanguage.ARABIC

    fun departuresCount(count: Int): String = when {
        count == 0 -> noDeparture
        count == 1 -> oneDeparture
        language == AppLanguage.ARABIC -> when {
            count == 2 -> "رحلتان"
            count in 3..10 -> "$count رحلات"
            else -> "$count رحلة"
        }
        language == AppLanguage.ENGLISH -> "$count departures"
        else -> "$count départs"
    }

    fun journeysBreakdown(directCount: Int, transferCount: Int): String = when {
        directCount == 0 && transferCount == 0 -> noDeparture
        transferCount == 0 -> departuresCount(directCount)
        directCount == 0 -> when (language) {
            AppLanguage.ARABIC -> if (transferCount == 1) "تحويل واحد" else "$transferCount بالتحويل"
            AppLanguage.ENGLISH -> if (transferCount == 1) "1 transfer" else "$transferCount transfers"
            AppLanguage.FRENCH -> if (transferCount == 1) "1 correspondance" else "$transferCount corresp."
        }
        language == AppLanguage.ARABIC -> "$directCount مباشر • $transferCount بتحويل"
        language == AppLanguage.ENGLISH -> {
            val dLabel = if (directCount == 1) "1 direct" else "$directCount direct"
            val tLabel = if (transferCount == 1) "1 transfer" else "$transferCount transfers"
            "$dLabel • $tLabel"
        }
        else -> {
            val dLabel = if (directCount == 1) "1 direct" else "$directCount directs"
            val tLabel = if (transferCount == 1) "1 corresp." else "$transferCount corresp."
            "$dLabel • $tLabel"
        }
    }

    fun directWithStops(interStops: Int): String = when {
        interStops <= 0 -> directNoStop
        language == AppLanguage.ARABIC -> when {
            interStops == 1 -> "مباشر • توقف واحد"
            interStops == 2 -> "مباشر • توقفان"
            interStops in 3..10 -> "مباشر • $interStops توقفات"
            else -> "مباشر • $interStops توقفاً"
        }
        language == AppLanguage.ENGLISH ->
            if (interStops == 1) "Direct • 1 stop" else "Direct • $interStops stops"
        else -> "Direct • $interStops arrêts"
    }

    fun transferSummary(hub: String, waitMin: Int): String {
        val w = formatDurationLocalized(waitMin, language)
        return when (language) {
            AppLanguage.ARABIC -> "تحويل $hub • $w"
            AppLanguage.ENGLISH -> "Transfer $hub • $w"
            AppLanguage.FRENCH -> "Corresp. $hub • $w"
        }
    }

    fun transferLegTiming(hub: String, arr: String, dep: String): String = when (language) {
        AppLanguage.ARABIC -> "$hub • وصول $arr ← انطلاق $dep"
        AppLanguage.ENGLISH -> "$hub • arr. $arr → dep. $dep"
        AppLanguage.FRENCH -> "$hub • arr. $arr → dép. $dep"
    }

    fun lineSubtitleWithCount(trainCount: Int, subtitle: String): String = when (language) {
        AppLanguage.ARABIC -> "$trainCount قطاراً • $subtitle"
        AppLanguage.ENGLISH ->
            if (trainCount == 1) "1 train • $subtitle" else "$trainCount trains • $subtitle"
        AppLanguage.FRENCH -> "$trainCount trains • $subtitle"
    }

    fun scheduledTrainsCount(count: Int): String = when (language) {
        AppLanguage.ARABIC -> "$count قطاراً مبرمجاً"
        AppLanguage.ENGLISH ->
            if (count == 1) "1 scheduled train" else "$count scheduled trains"
        AppLanguage.FRENCH -> "$count trains programmés"
    }

    fun totalDuration(minutes: Int): String {
        val d = formatDurationLocalized(minutes, language)
        return when (language) {
            AppLanguage.ARABIC -> "المدة الإجمالية: $d"
            AppLanguage.ENGLISH -> "Total duration: $d"
            AppLanguage.FRENCH -> "Durée totale : $d"
        }
    }

    fun transferAt(hub: String): String = when (language) {
        AppLanguage.ARABIC -> "تحويل في $hub"
        AppLanguage.ENGLISH -> "Transfer at $hub"
        AppLanguage.FRENCH -> "Correspondance à $hub"
    }

    fun waitTime(waitMin: Int): String {
        val w = formatDurationLocalized(waitMin, language)
        return when (language) {
            AppLanguage.ARABIC -> "مدة الانتظار: $w"
            AppLanguage.ENGLISH -> "Wait time: $w"
            AppLanguage.FRENCH -> "Temps d'attente : $w"
        }
    }

    fun noStationFound(query: String): String = when (language) {
        AppLanguage.ARABIC -> "لم يتم العثور على أي محطة لـ « $query »"
        AppLanguage.ENGLISH -> "No station found for \"$query\""
        AppLanguage.FRENCH -> "Aucune gare trouvée pour « $query »"
    }

    fun favoriteAdded(from: String, to: String): String = when (language) {
        AppLanguage.ARABIC -> "تمت الإضافة للمفضلة: $from ← $to"
        AppLanguage.ENGLISH -> "Added to favorites: $from → $to"
        AppLanguage.FRENCH -> "Favori ajouté : $from → $to"
    }

    fun routeArrow(origin: String, destination: String): String =
        if (isArabic) "$origin ← $destination" else "$origin → $destination"

    fun destArrow(destination: String): String =
        if (isArabic) "← $destination" else "→ $destination"

    fun updateAvailableSnack(version: String): String = when (language) {
        AppLanguage.ARABIC -> "تحديث جديد للتطبيق متوفر: v$version"
        AppLanguage.ENGLISH -> "New app update available: v$version"
        AppLanguage.FRENCH -> "Nouvelle version disponible : v$version"
    }

    fun appUpdatedSnack(version: String): String = when (language) {
        AppLanguage.ARABIC -> "تم تحديث التطبيق بنجاح إلى الإصدار v$version"
        AppLanguage.ENGLISH -> "App successfully updated to v$version!"
        AppLanguage.FRENCH -> "Application mise à jour vers v$version avec succès !"
    }
}

val FrenchStrings = AppStrings(
    language = AppLanguage.FRENCH,
    appName = "SNTF Algérie",
    effectiveDateShort = "19 sept. 2026",
    effectiveDateFull = "Programme officiel en vigueur dès le 19 septembre 2026",
    programDatePrefix = "Programme du 19 sept. 2026",
    languageLabel = "Langue",
    actionSelectLanguage = "Choisir la langue",

    tabRoutes = "Trajets",
    tabFavorites = "Favoris",
    tabLines = "Lignes",

    labelDeparture = "Départ",
    labelArrival = "Arrivée",
    actionSwapStations = "Inverser départ et arrivée",
    actionFavoriteAdd = "Ajouter aux favoris",
    actionFavoriteRemove = "Retirer des favoris",
    actionSearchStation = "Rechercher une gare…",
    actionClose = "Fermer",
    actionBack = "Retour",
    actionOpenWebsite = "Visiter sntf.dz",
    actionViewTimetable = "Voir la ligne",
    switchDirection = "Inverser le sens",
    switchToLightMode = "Passer en mode clair",
    switchToDarkMode = "Passer en mode sombre",

    filterUpcoming = "À venir",
    filterTransfers = "Corresp.",
    showAllDay = "Afficher toute la journée",
    includeTransfersAction = "Inclure les correspondances",

    noDeparture = "Aucun départ",
    oneDeparture = "1 départ",
    noTrainsFound = "Aucun train trouvé pour ce filtre",
    noTrainsFoundHint = "Essayez d'inclure les correspondances ou choisissez d'autres gares.",
    allTrainsDeparted = "Plus aucun train aujourd'hui",
    allTrainsDepartedHint = "Désactivez « À venir » pour consulter les horaires complets de la journée.",
    directNoStop = "Direct • sans arrêt",
    viewStops = "Voir les arrêts",
    sectionDirectTrains = "Trains directs",
    sectionTransferOptions = "Correspondances",

    favoritesSubtitle = "Vos trajets enregistrés pour un accès instantané",
    favoritesEmptyTitle = "Aucun trajet favori",
    favoritesEmptyBody = "Ajoutez vos trajets habituels avec le cœur pour accéder instantanément au prochain train.",
    sectionPopularRoutes = "Trajets suggérés",
    noMoreDeparturesToday = "Plus de départ aujourd'hui",
    schedulesCta = "Horaires",

    heroBannerTitle = "Réseau SNTF Algérie",
    heroBannerSubtitle = "Thénia • Tizi-Ouzou • Ouest • Aéroport • Grandes lignes",
    sectionLegend = "Légende officielle",
    legendDailyDesc = "Circule tous les jours de la semaine",
    legendNoFridayDesc = "Ne circule pas les vendredis et les jours fériés (Samedi au Jeudi)",
    legendFridayOnlyDesc = "Circule uniquement les vendredis",
    infoOtherLines = "Banlieue d'Alger et grandes lignes (Oran, Béchar, Annaba, Batna, Béjaïa, Tébessa, Touggourt) incluses. Pour les réservations, consultez le site officiel.",
    servedStationsHint = "Gares desservies (appuyez pour rechercher)",

    pickerDepartureTitle = "Gare de départ",
    pickerArrivalTitle = "Gare d'arrivée",
    groupCentral = "Centre • Alger – El Harrach",
    groupEast = "Thénia • Oued Smar – Thénia",
    groupKabylie = "Tizi-Ouzou • Thénia – Oued Aissi",
    groupWest = "Banlieue Ouest • El Affroun",
    groupZeralda = "Ligne Zéralda",
    groupAirport = "Navette Aéroport",
    groupLongDistanceEast = "Grandes lignes • Annaba, Batna, Béjaïa, Tébessa, Touggourt",
    groupLongDistanceWest = "Grandes lignes • Oran, Béchar",
    transferBadgeShort = "Corresp.",
    willSwapLabel = "(inversera)",

    timelineTitle = "Arrêts et horaires",
    depShortPrefix = "dép.",
    arrShortPrefix = "arr.",
    tightConnectionLabel = "Court",
    tightConnectionHint = "Correspondance courte — prévoyez un changement rapide.",

    cdHeroTrain = "Train de banlieue SNTF sur un viaduc côtier au lever du soleil",

    favoriteRemoved = "Trajet retiré des favoris",

    settingsTitle = "Paramètres & Mises à jour",
    actionOpenSettings = "Paramètres et mise à jour",
    updateSectionTitle = "Mise à jour APK (GitHub Releases)",
    updateCurrentVersionLabel = "Version installée",
    updateLatestVersionLabel = "Dernière version sur GitHub",
    updateNotCheckedYet = "Non vérifiée",
    updatePublishedAtLabel = "Publiée le",
    updateFileSizeLabel = "Taille de l'APK",
    updateSha256Label = "Empreinte SHA-256",
    updateNotesTitle = "Nouveautés et corrections",
    updateActionCheck = "Vérifier les mises à jour",
    updateActionDownloadInstall = "Télécharger et installer",
    updateActionInstallNow = "Mettre à jour maintenant",
    updateActionGrantPermission = "Autoriser l'installation",
    updateActionSaveRepo = "Enregistrer",
    updateActionResetRepo = "Réinitialiser",
    updateActionOpenReleases = "Ouvrir GitHub Releases",
    updateAutoCheckTitle = "Vérification automatique",
    updateAutoCheckSubtitle = "Au démarrage et périodiquement (toutes les 6 h)",
    updateRepoInputLabel = "Dépôt GitHub (ex. compte/depot)",
    updateRepoInputHelper = "Saisissez « proprietaire/depot » ou l'URL https://github.com/proprietaire/depot (aucun jeton requis).",
    updateStatusNotConfigured = "Configurez votre dépôt GitHub pour activer les mises à jour APK depuis GitHub Releases.",
    updateStatusChecking = "Recherche de la dernière release sur GitHub…",
    updateStatusUpToDate = "Vous utilisez déjà la dernière version de l'application.",
    updateStatusAvailable = "Nouvelle version disponible !",
    updateStatusDownloading = "Téléchargement de l'APK en cours…",
    updateStatusVerifying = "Vérification SHA-256, signature et compatibilité…",
    updateStatusPermissionRequired = "Autorisez « Installer des applis inconnues » pour finaliser la mise à jour.",
    updateStatusReadyToInstall = "APK vérifié et prêt. Appuyez pour lancer l'installateur officiel Android.",
    updateStatusInstalling = "Installateur système Android en cours…",
    updateStatusUpdated = "Mise à jour terminée ! Vos favoris et paramètres ont été conservés.",
    updateRequirementsTitle = "Fonctionnement Android & sécurité",
    updateRequirementsBody = "Le nouvel APK doit garder le même identifiant (applicationId) et la même signature cryptographique pour mettre à jour sur place sans désinstaller. Sur Android standard, une confirmation système reste requise à l'étape finale.",
    updateErrorOffline = "Aucune connexion Internet détectée.",
    updateErrorInvalidRepo = "Dépôt GitHub invalide. Utilisez « proprietaire/depot » ou https://github.com/proprietaire/depot.",
    updateErrorHttp = "Erreur lors de la communication avec GitHub Releases.",
    updateErrorRateLimited = "Limite d'appels GitHub atteinte temporairement. Réessayez plus tard.",
    updateErrorRepoNotFound = "Dépôt GitHub introuvable ou privé. Vérifiez le nom du dépôt et sa visibilité publique.",
    updateErrorNoReleasesPublished = "Aucune release publiée n'existe encore sur ce dépôt GitHub.",
    updateErrorNoApkAsset = "La dernière release publiée ne contient aucun fichier APK (les archives source ZIP ne sont pas des APK).",
    updateErrorNoRelease = "Aucune release contenant un fichier APK n'a été trouvée sur ce dépôt.",
    updateErrorMissingSha256 = "Empreinte SHA-256 introuvable dans la release GitHub. Mise à jour bloquée par sécurité.",
    updateErrorNetwork = "Téléchargement interrompu. Réessayez pour reprendre là où il s'est arrêté.",
    updateErrorIntegrity = "Échec de vérification SHA-256 ou APK corrompu. Installation annulée.",
    updateErrorPackage = "L'APK téléchargé n'a pas le même identifiant (applicationId) que l'application.",
    updateErrorVersion = "L'APK téléchargé n'est pas plus récent que la version installée (versionCode).",
    updateErrorSdk = "Cet APK nécessite une version d'Android plus récente.",
    updateErrorSignature = "La signature de l'APK ne correspond pas à la clé de l'application installée.",
    updateErrorPermissionDenied = "Permission d'installation refusée dans les paramètres Android.",
    updateErrorCancelled = "Installation annulée. L'application actuelle reste intacte.",
    updateErrorInstallFailed = "L'installateur Android n'a pas pu finaliser la mise à jour.",
    updateErrorStorage = "Espace de stockage insuffisant pour télécharger ou préparer l'APK."
)

val EnglishStrings = AppStrings(
    language = AppLanguage.ENGLISH,
    appName = "SNTF Algeria",
    effectiveDateShort = "Sep 19, 2026",
    effectiveDateFull = "Official timetable effective September 19, 2026",
    programDatePrefix = "Schedule • Sep 19, 2026",
    languageLabel = "Language",
    actionSelectLanguage = "Choose language",

    tabRoutes = "Routes",
    tabFavorites = "Favorites",
    tabLines = "Lines",

    labelDeparture = "Departure",
    labelArrival = "Arrival",
    actionSwapStations = "Swap departure and arrival",
    actionFavoriteAdd = "Add to favorites",
    actionFavoriteRemove = "Remove from favorites",
    actionSearchStation = "Search a station…",
    actionClose = "Close",
    actionBack = "Back",
    actionOpenWebsite = "Visit sntf.dz",
    actionViewTimetable = "View line",
    switchDirection = "Reverse direction",
    switchToLightMode = "Switch to light mode",
    switchToDarkMode = "Switch to dark mode",

    filterUpcoming = "Upcoming",
    filterTransfers = "Transfers",
    showAllDay = "Show all day",
    includeTransfersAction = "Include transfers",

    noDeparture = "No departures",
    oneDeparture = "1 departure",
    noTrainsFound = "No trains found for this filter",
    noTrainsFoundHint = "Try enabling transfers or choosing different stations.",
    allTrainsDeparted = "No more trains today",
    allTrainsDepartedHint = "Turn off “Upcoming” to view the full timetable for the day.",
    directNoStop = "Direct • nonstop",
    viewStops = "View stops",
    sectionDirectTrains = "Direct trains",
    sectionTransferOptions = "Transfers",

    favoritesSubtitle = "Your saved routes for instant timetable access",
    favoritesEmptyTitle = "No favorite routes",
    favoritesEmptyBody = "Tap the heart on your regular routes for instant access to the next train.",
    sectionPopularRoutes = "Suggested routes",
    noMoreDeparturesToday = "No more departures today",
    schedulesCta = "Timetable",

    heroBannerTitle = "SNTF Algeria Network",
    heroBannerSubtitle = "Thénia • Tizi-Ouzou • West • Airport • Long-Distance",
    sectionLegend = "Official legend",
    legendDailyDesc = "Runs every day of the week",
    legendNoFridayDesc = "Does not run on Fridays or public holidays (Saturday to Thursday)",
    legendFridayOnlyDesc = "Runs on Fridays only",
    infoOtherLines = "Algiers suburban network and long-distance lines (Oran, Béchar, Annaba, Batna, Béjaïa, Tébessa, Touggourt) included. Visit the official website for bookings.",
    servedStationsHint = "Served stations (tap to search)",

    pickerDepartureTitle = "Departure station",
    pickerArrivalTitle = "Arrival station",
    groupCentral = "Center • Algiers – El Harrach",
    groupEast = "Thénia • Oued Smar – Thénia",
    groupKabylie = "Tizi-Ouzou • Thénia – Oued Aissi",
    groupWest = "Western Suburbs • El Affroun",
    groupZeralda = "Zéralda Line",
    groupAirport = "Airport Shuttle",
    groupLongDistanceEast = "Long Distance • Annaba, Batna, Béjaïa, Tébessa, Touggourt",
    groupLongDistanceWest = "Long Distance • Oran, Béchar",
    transferBadgeShort = "Transfer",
    willSwapLabel = "(will swap)",

    timelineTitle = "Stops & timetable",
    depShortPrefix = "dep.",
    arrShortPrefix = "arr.",
    tightConnectionLabel = "Tight",
    tightConnectionHint = "Short transfer — allow extra time to switch platforms.",

    cdHeroTrain = "SNTF commuter train crossing a coastal viaduct at sunrise",

    favoriteRemoved = "Route removed from favorites",

    settingsTitle = "Settings & Updates",
    actionOpenSettings = "Settings & updates",
    updateSectionTitle = "APK Update (GitHub Releases)",
    updateCurrentVersionLabel = "Installed version",
    updateLatestVersionLabel = "Latest on GitHub",
    updateNotCheckedYet = "Not checked",
    updatePublishedAtLabel = "Published",
    updateFileSizeLabel = "APK size",
    updateSha256Label = "SHA-256 checksum",
    updateNotesTitle = "What's new & fixes",
    updateActionCheck = "Check for updates",
    updateActionDownloadInstall = "Download & install",
    updateActionInstallNow = "Update now",
    updateActionGrantPermission = "Allow installation",
    updateActionSaveRepo = "Save",
    updateActionResetRepo = "Reset",
    updateActionOpenReleases = "Open GitHub Releases",
    updateAutoCheckTitle = "Automatic checks",
    updateAutoCheckSubtitle = "On startup and periodically (every 6 h)",
    updateRepoInputLabel = "GitHub repository (e.g. owner/repo)",
    updateRepoInputHelper = "Enter “owner/repo” or https://github.com/owner/repo (no token required).",
    updateStatusNotConfigured = "Configure your GitHub repository to enable full APK updates from GitHub Releases.",
    updateStatusChecking = "Checking GitHub for the latest release…",
    updateStatusUpToDate = "You are already using the latest version.",
    updateStatusAvailable = "New version available!",
    updateStatusDownloading = "Downloading APK…",
    updateStatusVerifying = "Verifying SHA-256, signature, and compatibility…",
    updateStatusPermissionRequired = "Enable “Install unknown apps” permission to complete the update.",
    updateStatusReadyToInstall = "APK verified and ready. Tap to launch Android's official installer.",
    updateStatusInstalling = "Android system installer running…",
    updateStatusUpdated = "Update complete! Your favorites and settings were preserved.",
    updateRequirementsTitle = "Android updates & security",
    updateRequirementsBody = "The new APK must keep the same applicationId and signing certificate to update in place without uninstalling. Standard Android devices require user confirmation on the final install prompt.",
    updateErrorOffline = "No internet connection detected.",
    updateErrorInvalidRepo = "Invalid GitHub repository. Use “owner/repo” or https://github.com/owner/repo.",
    updateErrorHttp = "Error communicating with GitHub Releases.",
    updateErrorRateLimited = "GitHub API rate limit reached. Please try again later.",
    updateErrorRepoNotFound = "GitHub repository not found or private. Verify the repository name and public visibility.",
    updateErrorNoReleasesPublished = "No published release exists on this GitHub repository yet.",
    updateErrorNoApkAsset = "The latest published release does not contain any APK file (ZIP source archives are ignored).",
    updateErrorNoRelease = "No release containing an APK asset was found in this repository.",
    updateErrorMissingSha256 = "Missing SHA-256 checksum in the GitHub release. Update blocked for safety.",
    updateErrorNetwork = "Download interrupted. Retry to resume from where it stopped.",
    updateErrorIntegrity = "SHA-256 verification failed or corrupted APK. Installation cancelled.",
    updateErrorPackage = "The downloaded APK has a different package ID (applicationId).",
    updateErrorVersion = "The downloaded APK is not newer than the installed versionCode.",
    updateErrorSdk = "This APK requires a newer Android version.",
    updateErrorSignature = "The APK signing certificate does not match the installed app.",
    updateErrorPermissionDenied = "Install permission denied in Android settings.",
    updateErrorCancelled = "Installation cancelled. Your current version remains intact.",
    updateErrorInstallFailed = "Android installer could not complete the update.",
    updateErrorStorage = "Insufficient storage space to download or stage the APK."
)

val ArabicStrings = AppStrings(
    language = AppLanguage.ARABIC,
    appName = "SNTF الجزائر",
    effectiveDateShort = "19 سبتمبر 2026",
    effectiveDateFull = "البرنامج الرسمي ساري المفعول ابتداءً من 19 سبتمبر 2026",
    programDatePrefix = "برنامج 19 سبتمبر 2026",
    languageLabel = "اللغة",
    actionSelectLanguage = "اختر اللغة",

    tabRoutes = "الرحلات",
    tabFavorites = "المفضلة",
    tabLines = "الخطوط",

    labelDeparture = "الانطلاق",
    labelArrival = "الوصول",
    actionSwapStations = "عكس محطتي الانطلاق والوصول",
    actionFavoriteAdd = "إضافة إلى المفضلة",
    actionFavoriteRemove = "إزالة من المفضلة",
    actionSearchStation = "ابحث عن محطة…",
    actionClose = "إغلاق",
    actionBack = "رجوع",
    actionOpenWebsite = "زيارة sntf.dz",
    actionViewTimetable = "عرض الخط",
    switchDirection = "عكس الاتجاه",
    switchToLightMode = "التبديل إلى الوضع الفاتح",
    switchToDarkMode = "التبديل إلى الوضع الداكن",

    filterUpcoming = "القادمة",
    filterTransfers = "بالتحويل",
    showAllDay = "عرض جميع رحلات اليوم",
    includeTransfersAction = "إدراج الرحلات بالتحويل",

    noDeparture = "لا توجد رحلات",
    oneDeparture = "رحلة واحدة",
    noTrainsFound = "لم يتم العثور على قطار لهذا البحث",
    noTrainsFoundHint = "جرّب إدراج الرحلات بالتحويل أو اختيار محطات أخرى.",
    allTrainsDeparted = "لا توجد رحلات أخرى اليوم",
    allTrainsDepartedHint = "أوقف تفعيل « القادمة » لعرض جميع مواقيت اليوم.",
    directNoStop = "مباشر • دون توقف",
    viewStops = "عرض التوقفات",
    sectionDirectTrains = "القطارات المباشرة",
    sectionTransferOptions = "رحلات بالتحويل",

    favoritesSubtitle = "رحلاتك المحفوظة للوصول السريع للمواقيت",
    favoritesEmptyTitle = "لا توجد رحلات مفضلة",
    favoritesEmptyBody = "أضف رحلاتك المعتادة بالضغط على القلب للوصول الفوري إلى القطار القادم.",
    sectionPopularRoutes = "رحلات مقترحة",
    noMoreDeparturesToday = "لا توجد انطلاقات أخرى اليوم",
    schedulesCta = "المواقيت",

    heroBannerTitle = "شبكة SNTF الجزائر",
    heroBannerSubtitle = "الثنية • تيزي وزو • الغرب • المطار • الخطوط الكبرى",
    sectionLegend = "الدليل الرسمي",
    legendDailyDesc = "يسير كل أيام الأسبوع",
    legendNoFridayDesc = "لا يسير أيام الجمعة والأعياد الرسمية (السبت إلى الخميس)",
    legendFridayOnlyDesc = "يسير أيام الجمعة فقط",
    infoOtherLines = "ضاحية الجزائر والخطوط الكبرى (وهران، بشار، عنابة، باتنة، بجاية، تبسة، تقرت) متوفرة. لحجز التذاكر، يرجى زيارة الموقع الرسمي.",
    servedStationsHint = "المحطات المخدومة (اضغط للبحث)",

    pickerDepartureTitle = "محطة الانطلاق",
    pickerArrivalTitle = "محطة الوصول",
    groupCentral = "الوسط • الجزائر – الحراش",
    groupEast = "الثنية • وادي السمار – الثنية",
    groupKabylie = "تيزي وزو • الثنية – واد عيسى",
    groupWest = "الضاحية الغربية • العفرون",
    groupZeralda = "خط زرالدة",
    groupAirport = "قطار المطار",
    groupLongDistanceEast = "الخطوط الكبرى • عنابة، باتنة، بجاية، تبسة، تقرت",
    groupLongDistanceWest = "الخطوط الكبرى • وهران، بشار",
    transferBadgeShort = "تحويل",
    willSwapLabel = "(سيعكس)",

    timelineTitle = "التوقفات والمواقيت",
    depShortPrefix = "انطلاق",
    arrShortPrefix = "وصول",
    tightConnectionLabel = "قصير",
    tightConnectionHint = "تحويل قصير — يُنصح بالتنقل السريع بين الأرصفة.",

    cdHeroTrain = "قطار ضاحية SNTF على جسر ساحلي عند شروق الشمس",

    favoriteRemoved = "تمت إزالة الرحلة من المفضلة",

    settingsTitle = "الإعدادات والتحديثات",
    actionOpenSettings = "الإعدادات والتحديثات",
    updateSectionTitle = "تحديث التطبيق APK (GitHub Releases)",
    updateCurrentVersionLabel = "الإصدار المثبّت",
    updateLatestVersionLabel = "آخر إصدار على GitHub",
    updateNotCheckedYet = "لم يتم التحقق",
    updatePublishedAtLabel = "تاريخ النشر",
    updateFileSizeLabel = "حجم ملف APK",
    updateSha256Label = "بصمة SHA-256",
    updateNotesTitle = "الميزات والإصلاحات الجديدة",
    updateActionCheck = "التحقق من التحديثات",
    updateActionDownloadInstall = "تحميل وتثبيت",
    updateActionInstallNow = "تحديث الآن",
    updateActionGrantPermission = "السماح بالتثبيت",
    updateActionSaveRepo = "حفظ",
    updateActionResetRepo = "إعادة ضبط",
    updateActionOpenReleases = "فتح صفحة GitHub Releases",
    updateAutoCheckTitle = "التحقق التلقائي",
    updateAutoCheckSubtitle = "عند التشغيل وبشكل دوري (كل 6 ساعات)",
    updateRepoInputLabel = "مستودع GitHub (مثال: user/repo)",
    updateRepoInputHelper = "أدخل « user/repo » أو رابط https://github.com/user/repo (دون أي رمز سري).",
    updateStatusNotConfigured = "أدخل مستودع GitHub لتفعيل تحديثات APK الكاملة من GitHub Releases.",
    updateStatusChecking = "جاري البحث عن آخر إصدار على GitHub…",
    updateStatusUpToDate = "لديك أحدث إصدار من التطبيق.",
    updateStatusAvailable = "يتوفر إصدار جديد للتطبيق!",
    updateStatusDownloading = "جاري تحميل ملف APK…",
    updateStatusVerifying = "جاري التحقق من SHA-256 والتوقيع والتوافق…",
    updateStatusPermissionRequired = "يرجى تفعيل خيار « تثبيت التطبيقات غير المعروفة » لإتمام التحديث.",
    updateStatusReadyToInstall = "تم التحقق من ملف APK وهو جاهز. اضغط لتشغيل مثبّت نظام Android الرسمي.",
    updateStatusInstalling = "مثبّت نظام Android قيد التشغيل…",
    updateStatusUpdated = "تم التحديث بنجاح! تم الحفاظ على المفضلة والإعدادات.",
    updateRequirementsTitle = "آلية Android والأمان",
    updateRequirementsBody = "يجب أن يحتفظ ملف APK الجديد بنفس معرّف التطبيق (applicationId) ونفس مفتاح التوقيع للتحديث دون إلغاء التثبيت. في أجهزة Android القياسية يطلب النظام تأكيد المستخدم في الخطوة النهائية.",
    updateErrorOffline = "لا يوجد اتصال بالإنترنت.",
    updateErrorInvalidRepo = "اسم مستودع GitHub غير صالح. استخدم « user/repo ».",
    updateErrorHttp = "حدث خطأ أثناء الاتصال بـ GitHub Releases.",
    updateErrorRateLimited = "تم بلوغ حد طلبات GitHub مؤقتاً. أعد المحاولة لاحقاً.",
    updateErrorRepoNotFound = "مستودع GitHub غير موجود أو خاص. تحقق من اسم المستودع وأنه متاح للعموم.",
    updateErrorNoReleasesPublished = "لا يوجد أي إصدار منشور (Release) على مستودع GitHub حتى الآن.",
    updateErrorNoApkAsset = "آخر إصدار منشور لا يحتوي على أي ملف APK (أرشيفات ZIP المصدرية لا تُعد ملفات APK).",
    updateErrorNoRelease = "لم يتم العثور على إصدار يحتوي على ملف APK في هذا المستودع.",
    updateErrorMissingSha256 = "بصمة SHA-256 غير متوفرة في الإصدار. تم حظر التحديث حفاظاً على الأمان.",
    updateErrorNetwork = "انقطع التحميل. أعد المحاولة لاستئناف التحميل من حيث توقف.",
    updateErrorIntegrity = "فشل التحقق من SHA-256 أو أن الملف تالف. تم إلغاء التثبيت.",
    updateErrorPackage = "معرّف ملف APK المحمّل لا يطابق هذا التطبيق.",
    updateErrorVersion = "رقم إصدار APK المحمّل ليس أحدث من الإصدار المثبّت.",
    updateErrorSdk = "يتطلب هذا الإصدار نظام Android أحدث.",
    updateErrorSignature = "توقيع APK الرقمي لا يطابق توقيع التطبيق المثبّت.",
    updateErrorPermissionDenied = "تم رفض إذن تثبيت التطبيقات في إعدادات Android.",
    updateErrorCancelled = "تم إلغاء التثبيت. بقي التطبيق الحالي سليماً.",
    updateErrorInstallFailed = "تعذّر على مثبّت Android إتمام التحديث.",
    updateErrorStorage = "مساحة التخزين غير كافية لتحميل ملف APK."
)

fun stringsForLanguage(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.FRENCH -> FrenchStrings
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.ARABIC -> ArabicStrings
}

val LocalAppStrings = compositionLocalOf { FrenchStrings }

fun formatDurationLocalized(minutes: Int, language: AppLanguage): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when (language) {
        AppLanguage.ARABIC -> when {
            h == 0 -> "$m د"
            m == 0 -> "$h س"
            else -> String.format(Locale.ROOT, "%d س %02d د", h, m)
        }
        AppLanguage.ENGLISH -> when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> String.format(Locale.ROOT, "%dh %02dm", h, m)
        }
        AppLanguage.FRENCH -> when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> String.format(Locale.ROOT, "%dh %02d", h, m)
        }
    }
}

fun formatDurationLocalized(minutes: Int, isArabic: Boolean): String =
    formatDurationLocalized(minutes, if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

fun formatCountdownLocalized(minutesUntil: Int, language: AppLanguage): String = when (language) {
    AppLanguage.ARABIC -> when {
        minutesUntil < 0 -> "غادر"
        minutesUntil == 0 -> "الآن"
        minutesUntil < 60 -> "بعد $minutesUntil د"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "بعد $h س" else "بعد $h س ${String.format(Locale.ROOT, "%02d", m)} د"
        }
    }
    AppLanguage.ENGLISH -> when {
        minutesUntil < 0 -> "Departed"
        minutesUntil == 0 -> "Now"
        minutesUntil < 60 -> "In $minutesUntil min"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "In ${h}h" else "In ${h}h ${String.format(Locale.ROOT, "%02d", m)}m"
        }
    }
    AppLanguage.FRENCH -> when {
        minutesUntil < 0 -> "Parti"
        minutesUntil == 0 -> "Maintenant"
        minutesUntil < 60 -> "Dans $minutesUntil min"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "Dans ${h}h" else "Dans ${h}h${String.format(Locale.ROOT, "%02d", m)}"
        }
    }
}

fun formatCountdownLocalized(minutesUntil: Int, isArabic: Boolean): String =
    formatCountdownLocalized(minutesUntil, if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)

private val noteArMap: Map<String, String> = mapOf(
    "Train régional direct Agha → Bouira (arrêt à Thénia à 17:43)" to
        "قطار جهوي مباشر آغا ← البويرة (توقف بالثنية على 17:43)",
    "Terminus Réghaia" to "نهاية الخط: الرغاية",
    "Départ de Réghaia" to "الانطلاق من الرغاية",
    "Direct Agha → Oued Aissi (correspondance / arrêt Thénia 07:29 – 07:32)" to
        "مباشر آغا ← واد عيسى (مراسلة / توقف بالثنية 07:29 – 07:32)",
    "Direct Agha → Oued Aissi • Agha 16:21 (fiche Alger–Thénia) / 16:24 (fiche Oued Aissi)" to
        "مباشر آغا ← واد عيسى • آغا 16:21 (جدول الجزائر–الثنية) / 16:24 (جدول واد عيسى)",
    "Direct Agha → Oued Aissi • Agha 17:33 (fiche Alger–Thénia) / 17:35 (fiche Oued Aissi)" to
        "مباشر آغا ← واد عيسى • آغا 17:33 (جدول الجزائر–الثنية) / 17:35 (جدول واد عيسى)",
    "Train régional en provenance de Bouira" to "قطار جهوي قادم من البويرة",
    "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 06:53 (fiche Thénia–Alger)" to
        "مباشر واد عيسى ← آغا • توقف بباب الزوار 06:53 (جدول الثنية–الجزائر)",
    "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 08:04 (fiche Thénia–Alger)" to
        "مباشر واد عيسى ← آغا • توقف بباب الزوار 08:04 (جدول الثنية–الجزائر)",
    "Direct Oued Aissi → Agha" to "مباشر واد عيسى ← آغا",
    "Ligne transversale Thénia → El Affroun" to "خط عابر الثنية ← العفرون",
    "Ligne transversale El Affroun → Thénia" to "خط عابر العفرون ← الثنية",
    "Ligne transversale Zéralda → Thénia" to "خط عابر زرالدة ← الثنية",
    "Ligne transversale Thénia → Zéralda" to "خط عابر الثنية ← زرالدة",
    "Train de nuit • Samedi, Lundi et Mercredi" to "قطار ليلي • السبت، الإثنين والأربعاء",
    "Train de nuit • Dimanche, Mardi et Jeudi" to "قطار ليلي • الأحد، الثلاثاء والخميس",
    "Train de nuit • Lundi, Mercredi et Vendredi" to "قطار ليلي • الإثنين، الأربعاء والجمعة",
    "Grande ligne quotidienne Agha → Batna" to "خط كبير يومي آغا ← باتنة",
    "Grande ligne quotidienne Batna → Agha" to "خط كبير يومي باتنة ← آغا",
    "Train grandes lignes Agha → Oran" to "قطار الخطوط الكبرى آغا ← وهران",
    "Train grandes lignes Oran → Agha" to "قطار الخطوط الكبرى وهران ← آغا",
    "Autorail rapide Coradia • 4h38" to "قطار كوراديا السريع • 4 س 38 د",
    "Autorail rapide Coradia • 4h49" to "قطار كوراديا السريع • 4 س 49 د",
    "Autorail rapide Coradia • 4h53" to "قطار كوراديا السريع • 4 س 53 د",
    "Train quotidien Agha → Béjaïa" to "قطار يومي آغا ← بجاية",
    "Train quotidien Béjaïa → Agha" to "قطار يومي بجاية ← آغا",
    "Train de nuit quotidien Oran → Béchar" to "قطار ليلي يومي وهران ← بشار",
    "Train de nuit quotidien Béchar → Oran" to "قطار ليلي يومي بشار ← وهران"
)

private val noteEnMap: Map<String, String> = mapOf(
    "Train régional direct Agha → Bouira (arrêt à Thénia à 17:43)" to
        "Direct regional train Agha → Bouira (stops at Thénia at 17:43)",
    "Terminus Réghaia" to "Terminates at Réghaia",
    "Départ de Réghaia" to "Departs from Réghaia",
    "Direct Agha → Oued Aissi (correspondance / arrêt Thénia 07:29 – 07:32)" to
        "Direct Agha → Oued Aissi (stop at Thénia 07:29 – 07:32)",
    "Direct Agha → Oued Aissi • Agha 16:21 (fiche Alger–Thénia) / 16:24 (fiche Oued Aissi)" to
        "Direct Agha → Oued Aissi • Agha 16:21 (Algiers–Thénia table) / 16:24 (Oued Aissi table)",
    "Direct Agha → Oued Aissi • Agha 17:33 (fiche Alger–Thénia) / 17:35 (fiche Oued Aissi)" to
        "Direct Agha → Oued Aissi • Agha 17:33 (Algiers–Thénia table) / 17:35 (Oued Aissi table)",
    "Train régional en provenance de Bouira" to "Regional train arriving from Bouira",
    "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 06:53 (fiche Thénia–Alger)" to
        "Direct Oued Aissi → Agha • Bab Ezzouar stop 06:53 (Thénia–Algiers table)",
    "Direct Oued Aissi → Agha • arrêt Bab Ezzouar 08:04 (fiche Thénia–Alger)" to
        "Direct Oued Aissi → Agha • Bab Ezzouar stop 08:04 (Thénia–Algiers table)",
    "Direct Oued Aissi → Agha" to "Direct Oued Aissi → Agha",
    "Ligne transversale Thénia → El Affroun" to "Cross-city line Thénia → El Affroun",
    "Ligne transversale El Affroun → Thénia" to "Cross-city line El Affroun → Thénia",
    "Ligne transversale Zéralda → Thénia" to "Cross-city line Zéralda → Thénia",
    "Ligne transversale Thénia → Zéralda" to "Cross-city line Thénia → Zéralda",
    "Train de nuit • Samedi, Lundi et Mercredi" to "Night train • Saturday, Monday & Wednesday",
    "Train de nuit • Dimanche, Mardi et Jeudi" to "Night train • Sunday, Tuesday & Thursday",
    "Train de nuit • Lundi, Mercredi et Vendredi" to "Night train • Monday, Wednesday & Friday",
    "Grande ligne quotidienne Agha → Batna" to "Daily long-distance train Agha → Batna",
    "Grande ligne quotidienne Batna → Agha" to "Daily long-distance train Batna → Agha",
    "Train grandes lignes Agha → Oran" to "Long-distance train Agha → Oran",
    "Train grandes lignes Oran → Agha" to "Long-distance train Oran → Agha",
    "Autorail rapide Coradia • 4h38" to "Coradia express train • 4h 38m",
    "Autorail rapide Coradia • 4h49" to "Coradia express train • 4h 49m",
    "Autorail rapide Coradia • 4h53" to "Coradia express train • 4h 53m",
    "Train quotidien Agha → Béjaïa" to "Daily train Agha → Béjaïa",
    "Train quotidien Béjaïa → Agha" to "Daily train Béjaïa → Agha",
    "Train de nuit quotidien Oran → Béchar" to "Daily night train Oran → Béchar",
    "Train de nuit quotidien Béchar → Oran" to "Daily night train Béchar → Oran"
)

fun localizeNote(noteFr: String, language: AppLanguage): String = when (language) {
    AppLanguage.FRENCH -> noteFr
    AppLanguage.ENGLISH -> noteEnMap[noteFr] ?: noteFr
    AppLanguage.ARABIC -> noteArMap[noteFr] ?: noteFr
}

fun localizeNote(noteFr: String, isArabic: Boolean): String =
    localizeNote(noteFr, if (isArabic) AppLanguage.ARABIC else AppLanguage.FRENCH)
