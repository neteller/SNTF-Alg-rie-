package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.SntfDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.TrainService
import com.example.data.repository.SntfRepository
import com.example.data.schedule.SntfScheduleData
import com.example.data.update.AndroidAppUpdatePrefsStore
import com.example.data.update.ApkDownloadOutcome
import com.example.data.update.ApkInstaller
import com.example.data.update.ApkPackageVerifier
import com.example.data.update.AppUpdateConfig
import com.example.data.update.AppUpdateError
import com.example.data.update.AppUpdateNetworkChecker
import com.example.data.update.AppUpdateNotifier
import com.example.data.update.AppUpdateStatus
import com.example.data.update.AppUpdateUiState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubReleaseRepository
import com.example.data.update.InstallSessionStartResult
import com.example.data.update.OkHttpAppUpdateTransport
import com.example.data.update.ReleaseCheckOutcome
import com.example.ui.i18n.stringsForLanguage
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    ROUTES,
    FAVORITES,
    LINES
}

enum class StationPickerTarget {
    NONE,
    ORIGIN,
    DESTINATION
}

data class SntfFilterState(
    val activeTab: AppTab = AppTab.ROUTES,
    val fromStationId: String = "alger",
    val toStationId: String = "thenia",
    val dayFilter: DayFilter = DayFilter.ALL,
    val includeTransfers: Boolean = true,
    val onlyUpcoming: Boolean = false,
    val language: AppLanguage = AppLanguage.FRENCH,
    val isDarkTheme: Boolean = false,
    val pickerTarget: StationPickerTarget = StationPickerTarget.NONE,
    val selectedJourneyKey: String? = null,
    val selectedLineId: String? = null,
    val selectedTrainDetail: TrainService? = null,
    val lineDayFilter: DayFilter = DayFilter.ALL,
    val currentMinutesOfDay: Int = currentClockMinutes(),
    val todayDayFilter: DayFilter = defaultTodayFilter(),
    val showSettingsSheet: Boolean = false,
    val snackbarMessage: String? = null
)

data class SntfUiState(
    val activeTab: AppTab = AppTab.ROUTES,
    val fromStationId: String = "alger",
    val toStationId: String = "thenia",
    val dayFilter: DayFilter = DayFilter.ALL,
    val todayDayFilter: DayFilter = defaultTodayFilter(),
    val includeTransfers: Boolean = true,
    val onlyUpcoming: Boolean = false,
    val language: AppLanguage = AppLanguage.FRENCH,
    val isDarkTheme: Boolean = false,
    val pickerTarget: StationPickerTarget = StationPickerTarget.NONE,
    val journeys: List<JourneyOption> = emptyList(),
    val nextJourneyKey: String? = null,
    val favorites: List<FavoriteRouteEntity> = emptyList(),
    val isCurrentRouteFavorite: Boolean = false,
    val selectedJourney: JourneyOption? = null,
    val selectedLineId: String? = null,
    val lineTrains: List<TrainService> = emptyList(),
    val lineDayFilter: DayFilter = DayFilter.ALL,
    val selectedTrainDetail: TrainService? = null,
    val currentMinutesOfDay: Int = currentClockMinutes(),
    val showSettingsSheet: Boolean = false,
    val snackbarMessage: String? = null
)

private fun currentClockMinutes(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun defaultTodayFilter(): DayFilter {
    val cal = Calendar.getInstance()
    return if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
        DayFilter.FRIDAY
    } else {
        DayFilter.WEEKDAYS
    }
}

class SntfViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("sntf_prefs", Context.MODE_PRIVATE)
    private val initialDarkTheme = if (prefs.contains("dark_theme")) {
        prefs.getBoolean("dark_theme", false)
    } else {
        (application.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }
    private val initialLanguage: AppLanguage = when {
        prefs.contains("app_language") ->
            AppLanguage.fromCode(prefs.getString("app_language", AppLanguage.FRENCH.code))
        prefs.getBoolean("arabic_mode", false) -> AppLanguage.ARABIC
        else -> AppLanguage.FRENCH
    }
    private val repository = SntfRepository(SntfDatabase.getInstance(application).favoriteRouteDao())
    private val _filterState = MutableStateFlow(
        SntfFilterState(isDarkTheme = initialDarkTheme, language = initialLanguage)
    )

    private val updatePrefs = AndroidAppUpdatePrefsStore(application)
    private val updatesDir = File(application.cacheDir, "updates")
    private val networkChecker = object : AppUpdateNetworkChecker {
        override fun isOnline(): Boolean {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }
    private val releaseRepository = GitHubReleaseRepository(
        updatesDir = updatesDir,
        prefs = updatePrefs,
        transport = OkHttpAppUpdateTransport(),
        networkChecker = networkChecker,
        currentVersionName = BuildConfig.VERSION_NAME,
        currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
        currentSdkInt = Build.VERSION.SDK_INT
    )

    private var verifiedApkFile: File? = null

    private val _installPromptEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 4)
    val installPromptEvents: SharedFlow<Intent> = _installPromptEvents.asSharedFlow()

    private val _updateState = MutableStateFlow(
        AppUpdateUiState(
            status = if (AppUpdateConfig.isPlaceholderRepo(updatePrefs.repoInput)) {
                AppUpdateStatus.NOT_CONFIGURED
            } else {
                AppUpdateStatus.IDLE
            },
            currentVersionName = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE.toLong(),
            autoCheckEnabled = updatePrefs.autoCheckEnabled,
            repoInput = updatePrefs.repoInput,
            lastCheckEpochMs = updatePrefs.lastCheckEpochMs
        )
    )
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val installStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != AppUpdateConfig.ACTION_APK_INSTALL_RESULT) return
            val status = intent.getIntExtra(
                PackageInstaller.EXTRA_STATUS,
                PackageInstaller.STATUS_FAILURE
            )
            val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
            val strings = stringsForLanguage(_filterState.value.language)
            when (status) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_INTENT)
                    }
                    if (confirmIntent != null) {
                        _updateState.update { it.copy(status = AppUpdateStatus.INSTALLING) }
                        _installPromptEvents.tryEmit(confirmIntent)
                    } else {
                        _updateState.update {
                            it.copy(
                                status = AppUpdateStatus.ERROR,
                                error = AppUpdateError.INSTALL_FAILED,
                                errorDetail = "Missing system confirmation intent"
                            )
                        }
                    }
                }
                PackageInstaller.STATUS_SUCCESS -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    updatePrefs.pendingInstallVersionName = ""
                    updatePrefs.lastSeenVersionCode = BuildConfig.VERSION_CODE.toLong()
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.UPDATED,
                            error = AppUpdateError.NONE,
                            errorDetail = null,
                            justUpdatedVersionName = BuildConfig.VERSION_NAME
                        )
                    }
                    _filterState.update {
                        it.copy(snackbarMessage = strings.appUpdatedSnack(BuildConfig.VERSION_NAME))
                    }
                }
                PackageInstaller.STATUS_FAILURE_ABORTED -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = AppUpdateError.INSTALL_CANCELLED,
                            errorDetail = msg
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = AppUpdateError.SIGNATURE_MISMATCH,
                            errorDetail = msg
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = AppUpdateError.INCOMPATIBLE_SDK,
                            errorDetail = msg
                        )
                    }
                }
                PackageInstaller.STATUS_FAILURE_STORAGE -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = AppUpdateError.STORAGE_ERROR,
                            errorDetail = msg
                        )
                    }
                }
                else -> {
                    updatePrefs.pendingInstallVersionCode = -1L
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = AppUpdateError.INSTALL_FAILED,
                            errorDetail = msg
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<SntfUiState> = combine(
        _filterState,
        repository.observeFavorites()
    ) { state, favorites ->
        val allMatches = repository.findJourneys(
            fromId = state.fromStationId,
            toId = state.toStationId,
            dayFilter = state.dayFilter,
            includeTransfers = state.includeTransfers
        )
        val displayedJourneys = if (state.onlyUpcoming) {
            allMatches.filter { it.departureMinutes >= state.currentMinutesOfDay }
        } else {
            allMatches
        }
        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val nextKey = allMatches.firstOrNull { option ->
            option.runsOnDayOfWeek(todayDow, state.todayDayFilter) &&
                option.departureMinutes >= state.currentMinutesOfDay
        }?.key
        val currentFavId = FavoriteRouteEntity.makeId(state.fromStationId, state.toStationId)
        val isFav = favorites.any { it.id == currentFavId }
        val selectedJourney = state.selectedJourneyKey?.let { key ->
            allMatches.firstOrNull { it.key == key }
        }
        val lineTrains = state.selectedLineId?.let { lineId ->
            repository.trainsForLine(lineId, state.lineDayFilter)
        }.orEmpty()

        SntfUiState(
            activeTab = state.activeTab,
            fromStationId = state.fromStationId,
            toStationId = state.toStationId,
            dayFilter = state.dayFilter,
            todayDayFilter = state.todayDayFilter,
            includeTransfers = state.includeTransfers,
            onlyUpcoming = state.onlyUpcoming,
            language = state.language,
            isDarkTheme = state.isDarkTheme,
            pickerTarget = state.pickerTarget,
            journeys = displayedJourneys,
            nextJourneyKey = nextKey,
            favorites = favorites,
            isCurrentRouteFavorite = isFav,
            selectedJourney = selectedJourney,
            selectedLineId = state.selectedLineId,
            lineTrains = lineTrains,
            lineDayFilter = state.lineDayFilter,
            selectedTrainDetail = state.selectedTrainDetail,
            currentMinutesOfDay = state.currentMinutesOfDay,
            showSettingsSheet = state.showSettingsSheet,
            snackbarMessage = state.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SntfUiState()
    )

    init {
        ContextCompat.registerReceiver(
            application,
            installStatusReceiver,
            IntentFilter(AppUpdateConfig.ACTION_APK_INSTALL_RESULT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        detectPostUpdateConfirmation()

        viewModelScope.launch {
            maybeRunAutoCheck()
            while (isActive) {
                delay(30_000)
                _filterState.update {
                    it.copy(
                        currentMinutesOfDay = currentClockMinutes(),
                        todayDayFilter = defaultTodayFilter()
                    )
                }
                maybeRunAutoCheck()
            }
        }
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(installStatusReceiver) }
        super.onCleared()
    }

    private fun detectPostUpdateConfirmation() {
        val currentCode = BuildConfig.VERSION_CODE.toLong()
        val lastSeen = updatePrefs.lastSeenVersionCode
        val pendingCode = updatePrefs.pendingInstallVersionCode

        if (lastSeen in 1L until currentCode || (pendingCode in 1L..currentCode)) {
            updatePrefs.pendingInstallVersionCode = -1L
            updatePrefs.pendingInstallVersionName = ""
            updatePrefs.lastSeenVersionCode = currentCode
            val strings = stringsForLanguage(_filterState.value.language)
            _updateState.update {
                it.copy(
                    status = AppUpdateStatus.UPDATED,
                    justUpdatedVersionName = BuildConfig.VERSION_NAME
                )
            }
            _filterState.update {
                it.copy(snackbarMessage = strings.appUpdatedSnack(BuildConfig.VERSION_NAME))
            }
        } else if (lastSeen <= 0L) {
            updatePrefs.lastSeenVersionCode = currentCode
        }
    }

    private fun maybeRunAutoCheck() {
        val state = _updateState.value
        if (!state.autoCheckEnabled) return
        if (AppUpdateConfig.isPlaceholderRepo(state.repoInput)) return
        if (state.status == AppUpdateStatus.CHECKING ||
            state.status == AppUpdateStatus.DOWNLOADING ||
            state.status == AppUpdateStatus.VERIFYING ||
            state.status == AppUpdateStatus.INSTALLING
        ) return
        val elapsed = System.currentTimeMillis() - updatePrefs.lastCheckEpochMs
        if (elapsed >= AppUpdateConfig.CHECK_INTERVAL_MS && networkChecker.isOnline()) {
            checkForUpdates(isManual = false)
        }
    }

    fun openSettings() {
        _filterState.update { it.copy(showSettingsSheet = true) }
    }

    fun closeSettings() {
        _filterState.update { it.copy(showSettingsSheet = false) }
    }

    fun setAutoCheckEnabled(enabled: Boolean) {
        updatePrefs.autoCheckEnabled = enabled
        _updateState.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun saveGitHubRepo(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        val isPlaceholder = AppUpdateConfig.isPlaceholderRepo(trimmed)
        val normalized = com.example.data.update.AppUpdateValidator.normalizeRepoSlug(trimmed)
        if (!isPlaceholder && normalized == null) {
            _updateState.update {
                it.copy(
                    status = AppUpdateStatus.ERROR,
                    error = AppUpdateError.INVALID_REPO,
                    errorDetail = trimmed
                )
            }
            return false
        }
        val toStore = if (isPlaceholder) AppUpdateConfig.DEFAULT_GITHUB_REPO else normalized!!
        val storedPlaceholder = AppUpdateConfig.isPlaceholderRepo(toStore)
        updatePrefs.repoInput = toStore
        updatePrefs.notifiedTagName = ""
        verifiedApkFile = null
        _updateState.update {
            it.copy(
                repoInput = toStore,
                status = if (storedPlaceholder) AppUpdateStatus.NOT_CONFIGURED else AppUpdateStatus.IDLE,
                error = AppUpdateError.NONE,
                errorDetail = null,
                latestRelease = null,
                hasDownloadedApk = false
            )
        }
        return true
    }

    fun checkForUpdates(isManual: Boolean = true) {
        val current = _updateState.value
        if (current.status == AppUpdateStatus.CHECKING ||
            current.status == AppUpdateStatus.DOWNLOADING ||
            current.status == AppUpdateStatus.VERIFYING ||
            current.status == AppUpdateStatus.INSTALLING
        ) return

        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    status = AppUpdateStatus.CHECKING,
                    error = AppUpdateError.NONE,
                    errorDetail = null
                )
            }
            when (val outcome = releaseRepository.checkLatestRelease(updatePrefs.repoInput)) {
                ReleaseCheckOutcome.NotConfigured -> {
                    _updateState.update {
                        it.copy(status = AppUpdateStatus.NOT_CONFIGURED, error = AppUpdateError.NONE)
                    }
                }
                is ReleaseCheckOutcome.UpToDate -> {
                    verifiedApkFile = null
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.UP_TO_DATE,
                            error = AppUpdateError.NONE,
                            latestRelease = outcome.release,
                            lastCheckEpochMs = updatePrefs.lastCheckEpochMs,
                            hasDownloadedApk = false
                        )
                    }
                }
                is ReleaseCheckOutcome.UpdateAvailable -> {
                    val release = outcome.release
                    val alreadyDownloaded = withContext(Dispatchers.IO) {
                        releaseRepository.hasCachedVerifiedApk(release)
                    }
                    if (alreadyDownloaded) {
                        verifiedApkFile = releaseRepository.apkFileFor(release)
                    } else {
                        verifiedApkFile = null
                    }
                    _updateState.update {
                        it.copy(
                            status = if (alreadyDownloaded) {
                                AppUpdateStatus.READY_TO_INSTALL
                            } else {
                                AppUpdateStatus.UPDATE_AVAILABLE
                            },
                            error = AppUpdateError.NONE,
                            latestRelease = release,
                            lastCheckEpochMs = updatePrefs.lastCheckEpochMs,
                            hasDownloadedApk = alreadyDownloaded
                        )
                    }
                    if (!isManual && updatePrefs.notifiedTagName != release.tagName) {
                        updatePrefs.notifiedTagName = release.tagName
                        val lang = _filterState.value.language
                        val strings = stringsForLanguage(lang)
                        _filterState.update {
                            it.copy(snackbarMessage = strings.updateAvailableSnack(release.versionName))
                        }
                        AppUpdateNotifier.showUpdateAvailableNotification(
                            context = getApplication(),
                            release = release,
                            language = lang
                        )
                    }
                }
                is ReleaseCheckOutcome.Failure -> {
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = outcome.error,
                            errorDetail = outcome.detail
                        )
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val release = _updateState.value.latestRelease ?: return
        val status = _updateState.value.status
        if (status == AppUpdateStatus.DOWNLOADING ||
            status == AppUpdateStatus.VERIFYING ||
            status == AppUpdateStatus.INSTALLING
        ) return

        // If APK was already verified earlier, go straight to PackageInstaller
        val cached = verifiedApkFile
        if (cached != null && cached.exists() && _updateState.value.hasDownloadedApk) {
            triggerAndroidPackageInstaller(cached, release)
            return
        }

        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    status = AppUpdateStatus.DOWNLOADING,
                    error = AppUpdateError.NONE,
                    errorDetail = null,
                    progress = com.example.data.update.DownloadProgress(0L, release.apkSizeBytes)
                )
            }

            val outcome = releaseRepository.downloadAndVerifyApk(
                release = release,
                onProgress = { progress ->
                    _updateState.update { it.copy(progress = progress) }
                },
                verifyPackageArchive = { apkFile ->
                    _updateState.update { it.copy(status = AppUpdateStatus.VERIFYING) }
                    ApkPackageVerifier.verifyDownloadedApk(getApplication(), apkFile)
                }
            )

            when (outcome) {
                is ApkDownloadOutcome.Ready -> {
                    verifiedApkFile = outcome.apkFile
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.READY_TO_INSTALL,
                            hasDownloadedApk = true,
                            error = AppUpdateError.NONE,
                            errorDetail = null
                        )
                    }
                    triggerAndroidPackageInstaller(outcome.apkFile, outcome.release)
                }
                is ApkDownloadOutcome.Failure -> {
                    _updateState.update {
                        it.copy(
                            status = AppUpdateStatus.ERROR,
                            error = outcome.error,
                            errorDetail = outcome.detail
                        )
                    }
                }
            }
        }
    }

    fun onUnknownSourcesPermissionResult() {
        val app = getApplication<Application>()
        if (ApkInstaller.canRequestPackageInstalls(app)) {
            val apk = verifiedApkFile
            val release = _updateState.value.latestRelease
            if (apk != null && apk.exists() && release != null) {
                triggerAndroidPackageInstaller(apk, release)
            } else {
                _updateState.update {
                    it.copy(status = AppUpdateStatus.UPDATE_AVAILABLE, error = AppUpdateError.NONE)
                }
            }
        } else {
            _updateState.update {
                it.copy(
                    status = AppUpdateStatus.ERROR,
                    error = AppUpdateError.PERMISSION_DENIED,
                    errorDetail = null
                )
            }
        }
    }

    fun buildManageUnknownSourcesIntent(): Intent =
        ApkInstaller.buildManageUnknownSourcesIntent(getApplication())

    private fun triggerAndroidPackageInstaller(apkFile: File, release: GitHubReleaseInfo) {
        val app = getApplication<Application>()
        updatePrefs.pendingInstallVersionCode = release.versionCode ?: (BuildConfig.VERSION_CODE + 1L)
        updatePrefs.pendingInstallVersionName = release.versionName

        when (val result = ApkInstaller.startPackageInstallerSession(app, apkFile)) {
            InstallSessionStartResult.NeedsUnknownSourcesPermission -> {
                _updateState.update {
                    it.copy(
                        status = AppUpdateStatus.PERMISSION_REQUIRED,
                        error = AppUpdateError.NONE,
                        errorDetail = null
                    )
                }
            }
            is InstallSessionStartResult.SessionCommitted -> {
                _updateState.update {
                    it.copy(
                        status = AppUpdateStatus.INSTALLING,
                        error = AppUpdateError.NONE,
                        errorDetail = null
                    )
                }
            }
            is InstallSessionStartResult.Failed -> {
                updatePrefs.pendingInstallVersionCode = -1L
                _updateState.update {
                    it.copy(
                        status = AppUpdateStatus.ERROR,
                        error = result.error,
                        errorDetail = result.detail
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _filterState.update { it.copy(activeTab = tab, selectedLineId = null) }
    }

    fun openStationPicker(target: StationPickerTarget) {
        _filterState.update { it.copy(pickerTarget = target) }
    }

    fun closeStationPicker() {
        _filterState.update { it.copy(pickerTarget = StationPickerTarget.NONE) }
    }

    fun selectStation(stationId: String) {
        _filterState.update { state ->
            when (state.pickerTarget) {
                StationPickerTarget.ORIGIN -> {
                    val newTo = if (stationId == state.toStationId) state.fromStationId else state.toStationId
                    state.copy(
                        fromStationId = stationId,
                        toStationId = newTo,
                        pickerTarget = StationPickerTarget.NONE,
                        selectedJourneyKey = null
                    )
                }
                StationPickerTarget.DESTINATION -> {
                    val newFrom = if (stationId == state.fromStationId) state.toStationId else state.fromStationId
                    state.copy(
                        fromStationId = newFrom,
                        toStationId = stationId,
                        pickerTarget = StationPickerTarget.NONE,
                        selectedJourneyKey = null
                    )
                }
                StationPickerTarget.NONE -> state
            }
        }
    }

    fun swapStations() {
        _filterState.update { state ->
            state.copy(
                fromStationId = state.toStationId,
                toStationId = state.fromStationId,
                selectedJourneyKey = null
            )
        }
    }

    fun selectRoute(fromId: String, toId: String, switchToRoutesTab: Boolean = true) {
        _filterState.update {
            it.copy(
                fromStationId = fromId,
                toStationId = toId,
                activeTab = if (switchToRoutesTab) AppTab.ROUTES else it.activeTab,
                selectedLineId = null,
                selectedJourneyKey = null
            )
        }
    }

    fun setDayFilter(filter: DayFilter) {
        _filterState.update { it.copy(dayFilter = filter, selectedJourneyKey = null) }
    }

    fun toggleTransfers() {
        _filterState.update { it.copy(includeTransfers = !it.includeTransfers, selectedJourneyKey = null) }
    }

    fun toggleUpcomingOnly() {
        _filterState.update { it.copy(onlyUpcoming = !it.onlyUpcoming) }
    }

    fun selectLanguage(language: AppLanguage) {
        _filterState.update {
            prefs.edit()
                .putString("app_language", language.code)
                .putBoolean("arabic_mode", language == AppLanguage.ARABIC)
                .apply()
            it.copy(language = language)
        }
    }

    fun toggleLanguage() {
        val next = when (_filterState.value.language) {
            AppLanguage.FRENCH -> AppLanguage.ENGLISH
            AppLanguage.ENGLISH -> AppLanguage.ARABIC
            AppLanguage.ARABIC -> AppLanguage.FRENCH
        }
        selectLanguage(next)
    }

    fun toggleTheme() {
        _filterState.update { current ->
            val next = !current.isDarkTheme
            prefs.edit().putBoolean("dark_theme", next).apply()
            current.copy(isDarkTheme = next)
        }
    }

    fun toggleFavorite(fromId: String, toId: String) {
        viewModelScope.launch {
            val added = repository.toggleFavorite(fromId, toId)
            val lang = _filterState.value.language
            val strings = stringsForLanguage(lang)
            val fromName = SntfScheduleData.station(fromId).displayName(lang)
            val toName = SntfScheduleData.station(toId).displayName(lang)
            val message = if (added) {
                strings.favoriteAdded(fromName, toName)
            } else {
                strings.favoriteRemoved
            }
            _filterState.update { it.copy(snackbarMessage = message) }
        }
    }

    fun removeFavoriteById(id: String) {
        viewModelScope.launch {
            repository.removeFavorite(id)
            val strings = stringsForLanguage(_filterState.value.language)
            _filterState.update { it.copy(snackbarMessage = strings.favoriteRemoved) }
        }
    }

    fun consumeSnackbar() {
        _filterState.update { it.copy(snackbarMessage = null) }
    }

    fun openJourneyDetail(key: String) {
        _filterState.update { it.copy(selectedJourneyKey = key) }
    }

    fun closeJourneyDetail() {
        _filterState.update { it.copy(selectedJourneyKey = null) }
    }

    fun openLine(lineId: String) {
        _filterState.update { it.copy(selectedLineId = lineId) }
    }

    fun closeLine() {
        _filterState.update { it.copy(selectedLineId = null) }
    }

    fun reverseCurrentLine() {
        _filterState.update { state ->
            val current = SntfScheduleData.lines.firstOrNull { it.id == state.selectedLineId }
            state.copy(selectedLineId = current?.reverseLineId)
        }
    }

    fun setLineDayFilter(filter: DayFilter) {
        _filterState.update { it.copy(lineDayFilter = filter) }
    }

    fun openTrainDetail(train: TrainService) {
        _filterState.update { it.copy(selectedTrainDetail = train) }
    }

    fun closeTrainDetail() {
        _filterState.update { it.copy(selectedTrainDetail = null) }
    }

    fun startSearchFromStation(stationId: String) {
        val station = SntfScheduleData.station(stationId)
        val defaultDest = when (station.branch) {
            com.example.data.model.RouteBranch.CENTRAL ->
                if (station.id == "el_harrach") "alger" else "thenia"
            com.example.data.model.RouteBranch.THENIA_OUED_AISSI -> "thenia"
            com.example.data.model.RouteBranch.ZERALDA -> "agha"
            com.example.data.model.RouteBranch.AIRPORT -> "agha"
            com.example.data.model.RouteBranch.EL_AFFROUN,
            com.example.data.model.RouteBranch.WEST_TRUNK -> "alger"
            com.example.data.model.RouteBranch.ALGER_THENIA,
            com.example.data.model.RouteBranch.HUB -> "alger"
            com.example.data.model.RouteBranch.GRANDES_LIGNES_EST -> "agha"
            com.example.data.model.RouteBranch.GRANDES_LIGNES_ORAN ->
                if (station.orderIndex >= 161) "oran" else "agha"
        }
        selectRoute(fromId = stationId, toId = defaultDest, switchToRoutesTab = true)
    }

    fun nextDepartureFor(fromId: String, toId: String): JourneyOption? {
        val state = _filterState.value
        return repository.nextDeparture(
            fromId = fromId,
            toId = toId,
            currentMinutes = state.currentMinutesOfDay,
            dayFilter = state.todayDayFilter
        )
    }
}
