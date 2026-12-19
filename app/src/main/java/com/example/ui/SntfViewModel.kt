package com.example.ui

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.SntfDatabase
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.TrainService
import com.example.data.repository.SntfRepository
import com.example.data.schedule.SntfScheduleData
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.FrenchStrings
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
            val runsToday = when (option) {
                is JourneyOption.Direct -> option.train.runsOnDayOfWeek(todayDow, state.todayDayFilter)
                is JourneyOption.WithTransfer ->
                    option.firstLeg.train.runsOnDayOfWeek(todayDow, state.todayDayFilter) &&
                        option.secondLeg.train.runsOnDayOfWeek(todayDow, state.todayDayFilter)
            }
            runsToday && option.departureMinutes >= state.currentMinutesOfDay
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
            snackbarMessage = state.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SntfUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                _filterState.update {
                    it.copy(
                        currentMinutesOfDay = currentClockMinutes(),
                        todayDayFilter = defaultTodayFilter()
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
