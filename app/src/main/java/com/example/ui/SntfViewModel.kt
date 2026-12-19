package com.example.ui

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.SntfDatabase
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.TrainService
import com.example.data.ota.AndroidOtaPrefsStore
import com.example.data.ota.OkHttpOtaTransport
import com.example.data.ota.OtaCheckOutcome
import com.example.data.ota.OtaConfig
import com.example.data.ota.OtaErrorCode
import com.example.data.ota.OtaInstallOutcome
import com.example.data.ota.OtaManifest
import com.example.data.ota.OtaNetworkChecker
import com.example.data.ota.OtaStatus
import com.example.data.ota.OtaStorageManager
import com.example.data.ota.OtaUiState
import com.example.data.ota.OtaUpdater
import com.example.data.ota.OtaValidator
import com.example.data.repository.SntfRepository
import com.example.data.schedule.SntfScheduleData
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.FrenchStrings
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    val isArabicMode: Boolean = false,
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
    val isArabicMode: Boolean = false,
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
    val scheduleEffectiveDateFr: String = SntfScheduleData.EFFECTIVE_DATE_FR,
    val scheduleEffectiveDateAr: String = SntfScheduleData.EFFECTIVE_DATE_AR,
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
    private val initialArabicMode = prefs.getBoolean("arabic_mode", false)
    private val repository = SntfRepository(SntfDatabase.getInstance(application).favoriteRouteDao())
    private val _filterState = MutableStateFlow(
        SntfFilterState(isDarkTheme = initialDarkTheme, isArabicMode = initialArabicMode)
    )

    private val otaPrefs = AndroidOtaPrefsStore(application)
    private val otaStorage = OtaStorageManager(File(application.filesDir, "ota"), otaPrefs)
    private val otaNetworkChecker = object : OtaNetworkChecker {
        override fun isOnline(): Boolean {
            val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }
    private val otaUpdater = OtaUpdater(
        storage = otaStorage,
        transport = OkHttpOtaTransport(),
        networkChecker = otaNetworkChecker,
        appVersionCode = BuildConfig.VERSION_CODE
    )

    private var pendingManifest: OtaManifest? = null
    private var pendingRawManifestJson: String? = null

    private val _otaState = MutableStateFlow(
        OtaUiState(
            status = if (OtaConfig.isPlaceholderUrl(otaPrefs.manifestUrl)) OtaStatus.NOT_CONFIGURED else OtaStatus.IDLE,
            currentDataVersion = otaPrefs.activeDataVersion,
            currentPublishedAt = otaPrefs.activePublishedAt,
            isUsingOtaData = otaPrefs.isUsingOtaData,
            autoCheckEnabled = otaPrefs.autoCheckEnabled,
            manifestUrl = otaPrefs.manifestUrl,
            lastCheckEpochMs = otaPrefs.lastCheckEpochMs,
            hasBackup = otaStorage.hasBackup(),
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE
        )
    )
    val otaState: StateFlow<OtaUiState> = _otaState.asStateFlow()

    val uiState: StateFlow<SntfUiState> = combine(
        _filterState,
        repository.observeFavorites(),
        SntfScheduleData.scheduleVersion
    ) { state, favorites, _ ->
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
            isArabicMode = state.isArabicMode,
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
            scheduleEffectiveDateFr = SntfScheduleData.effectiveDateFr,
            scheduleEffectiveDateAr = SntfScheduleData.effectiveDateAr,
            snackbarMessage = state.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SntfUiState()
    )

    init {
        // Load previously installed OTA bundle safely (with automatic rollback if corrupted)
        viewModelScope.launch {
            val (bundle, rolledBack) = withContext(Dispatchers.IO) {
                otaUpdater.loadInstalledBundleSafely()
            }
            if (bundle != null) {
                SntfScheduleData.applyOtaBundle(bundle)
            } else {
                SntfScheduleData.resetToBuiltIn()
            }
            _otaState.update {
                it.copy(
                    status = if (rolledBack) OtaStatus.ROLLED_BACK else it.status,
                    currentDataVersion = otaPrefs.activeDataVersion,
                    currentPublishedAt = otaPrefs.activePublishedAt,
                    isUsingOtaData = otaPrefs.isUsingOtaData,
                    hasBackup = otaStorage.hasBackup()
                )
            }
            if (rolledBack) {
                val strings = if (_filterState.value.isArabicMode) ArabicStrings else FrenchStrings
                _filterState.update {
                    it.copy(snackbarMessage = strings.otaRolledBackSnack(otaPrefs.activeDataVersion))
                }
            }
            // Smart startup check if auto-check is enabled and interval elapsed
            maybeRunAutoCheck()
        }

        // Periodic clock + OTA check loop while ViewModel is active
        viewModelScope.launch {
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

    private fun maybeRunAutoCheck() {
        val state = _otaState.value
        if (!state.autoCheckEnabled) return
        if (OtaConfig.isPlaceholderUrl(state.manifestUrl)) return
        if (state.status == OtaStatus.CHECKING ||
            state.status == OtaStatus.DOWNLOADING ||
            state.status == OtaStatus.VERIFYING ||
            state.status == OtaStatus.INSTALLING
        ) return
        val elapsed = System.currentTimeMillis() - otaPrefs.lastCheckEpochMs
        if (elapsed >= OtaConfig.CHECK_INTERVAL_MS && otaNetworkChecker.isOnline()) {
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
        otaPrefs.autoCheckEnabled = enabled
        _otaState.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun updateManifestUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val isDefaultPlaceholder = trimmed == OtaConfig.DEFAULT_MANIFEST_URL
        if (!isDefaultPlaceholder && !OtaValidator.isSafeGitHubHttpsUrl(trimmed)) {
            _otaState.update {
                it.copy(
                    status = OtaStatus.ERROR,
                    errorCode = OtaErrorCode.INVALID_URL,
                    errorDetail = "Invalid HTTPS GitHub URL"
                )
            }
            return false
        }
        otaPrefs.manifestUrl = trimmed
        pendingManifest = null
        pendingRawManifestJson = null
        _otaState.update {
            it.copy(
                manifestUrl = trimmed,
                status = if (OtaConfig.isPlaceholderUrl(trimmed)) OtaStatus.NOT_CONFIGURED else OtaStatus.IDLE,
                errorCode = OtaErrorCode.NONE,
                errorDetail = null,
                latestManifest = null,
                filesToDownloadCount = 0,
                bytesToDownload = 0L
            )
        }
        return true
    }

    fun checkForUpdates(isManual: Boolean = true) {
        val current = _otaState.value
        if (current.status == OtaStatus.CHECKING ||
            current.status == OtaStatus.DOWNLOADING ||
            current.status == OtaStatus.VERIFYING ||
            current.status == OtaStatus.INSTALLING
        ) return

        viewModelScope.launch {
            _otaState.update {
                it.copy(status = OtaStatus.CHECKING, errorCode = OtaErrorCode.NONE, errorDetail = null)
            }
            when (val outcome = otaUpdater.checkForUpdate(otaPrefs.manifestUrl)) {
                OtaCheckOutcome.NotConfigured -> {
                    _otaState.update {
                        it.copy(status = OtaStatus.NOT_CONFIGURED, errorCode = OtaErrorCode.NONE)
                    }
                }
                is OtaCheckOutcome.UpToDate -> {
                    pendingManifest = null
                    pendingRawManifestJson = null
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.UP_TO_DATE,
                            errorCode = OtaErrorCode.NONE,
                            lastCheckEpochMs = otaPrefs.lastCheckEpochMs,
                            filesToDownloadCount = 0,
                            bytesToDownload = 0L
                        )
                    }
                }
                is OtaCheckOutcome.UpdateAvailable -> {
                    pendingManifest = outcome.manifest
                    pendingRawManifestJson = outcome.rawManifestJson
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.UPDATE_AVAILABLE,
                            errorCode = OtaErrorCode.NONE,
                            latestManifest = outcome.manifest,
                            filesToDownloadCount = outcome.filesToDownload.size,
                            bytesToDownload = outcome.bytesToDownload,
                            lastCheckEpochMs = otaPrefs.lastCheckEpochMs
                        )
                    }
                    if (!isManual) {
                        val strings = if (_filterState.value.isArabicMode) ArabicStrings else FrenchStrings
                        _filterState.update {
                            it.copy(snackbarMessage = strings.otaUpdateBannerSnack(outcome.manifest.dataVersion))
                        }
                    }
                }
                is OtaCheckOutcome.Failure -> {
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.ERROR,
                            errorCode = outcome.code,
                            errorDetail = outcome.detail
                        )
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val manifest = pendingManifest ?: return
        val rawJson = pendingRawManifestJson ?: return
        val current = _otaState.value
        if (current.status == OtaStatus.DOWNLOADING ||
            current.status == OtaStatus.VERIFYING ||
            current.status == OtaStatus.INSTALLING
        ) return

        viewModelScope.launch {
            val outcome = otaUpdater.downloadAndInstall(
                manifest = manifest,
                rawManifestJson = rawJson,
                onProgress = { progress ->
                    _otaState.update { it.copy(progress = progress) }
                },
                onPhaseChanged = { phase ->
                    _otaState.update { it.copy(status = phase, errorCode = OtaErrorCode.NONE, errorDetail = null) }
                },
                applyBundle = { bundle ->
                    SntfScheduleData.applyOtaBundle(bundle)
                }
            )
            val strings = if (_filterState.value.isArabicMode) ArabicStrings else FrenchStrings
            when (outcome) {
                is OtaInstallOutcome.Installed -> {
                    pendingManifest = null
                    pendingRawManifestJson = null
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.UPDATED,
                            errorCode = OtaErrorCode.NONE,
                            currentDataVersion = outcome.version,
                            currentPublishedAt = outcome.publishedAt,
                            isUsingOtaData = true,
                            hasBackup = otaStorage.hasBackup(),
                            filesToDownloadCount = 0,
                            bytesToDownload = 0L
                        )
                    }
                    _filterState.update {
                        it.copy(snackbarMessage = strings.otaUpdatedSnack(outcome.version))
                    }
                }
                is OtaInstallOutcome.RolledBack -> {
                    val (restoredBundle, _) = withContext(Dispatchers.IO) {
                        otaUpdater.loadInstalledBundleSafely()
                    }
                    if (restoredBundle != null) {
                        SntfScheduleData.applyOtaBundle(restoredBundle)
                    } else {
                        SntfScheduleData.resetToBuiltIn()
                    }
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.ROLLED_BACK,
                            currentDataVersion = otaPrefs.activeDataVersion,
                            currentPublishedAt = otaPrefs.activePublishedAt,
                            isUsingOtaData = otaPrefs.isUsingOtaData,
                            hasBackup = otaStorage.hasBackup(),
                            errorDetail = outcome.reason
                        )
                    }
                    _filterState.update {
                        it.copy(snackbarMessage = strings.otaRolledBackSnack(otaPrefs.activeDataVersion))
                    }
                }
                is OtaInstallOutcome.Failure -> {
                    _otaState.update {
                        it.copy(
                            status = OtaStatus.ERROR,
                            errorCode = outcome.code,
                            errorDetail = outcome.detail
                        )
                    }
                }
            }
        }
    }

    fun rollbackUpdate() {
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                otaStorage.rollbackToPrevious()
            }
            if (restored != null) {
                val (bundle, _) = withContext(Dispatchers.IO) {
                    otaUpdater.loadInstalledBundleSafely()
                }
                if (bundle != null) {
                    SntfScheduleData.applyOtaBundle(bundle)
                } else {
                    SntfScheduleData.resetToBuiltIn()
                }
            } else {
                SntfScheduleData.resetToBuiltIn()
            }
            _otaState.update {
                it.copy(
                    status = OtaStatus.ROLLED_BACK,
                    errorCode = OtaErrorCode.NONE,
                    errorDetail = null,
                    currentDataVersion = otaPrefs.activeDataVersion,
                    currentPublishedAt = otaPrefs.activePublishedAt,
                    isUsingOtaData = otaPrefs.isUsingOtaData,
                    hasBackup = otaStorage.hasBackup()
                )
            }
            val strings = if (_filterState.value.isArabicMode) ArabicStrings else FrenchStrings
            _filterState.update {
                it.copy(snackbarMessage = strings.otaRolledBackSnack(otaPrefs.activeDataVersion))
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

    fun toggleLanguage() {
        _filterState.update { current ->
            val next = !current.isArabicMode
            prefs.edit().putBoolean("arabic_mode", next).apply()
            current.copy(isArabicMode = next)
        }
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
            val isAr = _filterState.value.isArabicMode
            val strings = if (isAr) ArabicStrings else FrenchStrings
            val fromName = SntfScheduleData.station(fromId).displayName(isAr)
            val toName = SntfScheduleData.station(toId).displayName(isAr)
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
            val strings = if (_filterState.value.isArabicMode) ArabicStrings else FrenchStrings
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
