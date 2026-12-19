package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.SntfViewModel
import com.example.ui.StationPickerTarget
import com.example.ui.components.JourneyDetailSheet
import com.example.ui.components.StationPickerSheet
import com.example.ui.components.TrainDetailSheet
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.LineDetailScreen
import com.example.ui.screens.LinesScreen
import com.example.ui.screens.RoutesScreen
import com.example.ui.theme.SntfTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SntfTheme {
                SntfApp()
            }
        }
    }
}

@Composable
private fun SntfApp(
    viewModel: SntfViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbar()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.ROUTES,
                    onClick = { viewModel.selectTab(AppTab.ROUTES) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == AppTab.ROUTES) Icons.Rounded.Train
                            else Icons.Outlined.Train,
                            contentDescription = stringResource(R.string.tab_routes)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_routes)) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("nav_tab_routes")
                )

                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.FAVORITES,
                    onClick = { viewModel.selectTab(AppTab.FAVORITES) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.favorites.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ) {
                                        Text("${uiState.favorites.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (uiState.activeTab == AppTab.FAVORITES) Icons.Rounded.Favorite
                                else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.tab_favorites)
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.tab_favorites)) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("nav_tab_favorites")
                )

                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.LINES,
                    onClick = { viewModel.selectTab(AppTab.LINES) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == AppTab.LINES) Icons.Rounded.Map
                            else Icons.Outlined.Map,
                            contentDescription = stringResource(R.string.tab_lines)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_lines)) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("nav_tab_lines")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = Pair(uiState.activeTab, uiState.selectedLineId),
                transitionSpec = {
                    fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                        fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
                },
                label = "main_tab_transition"
            ) { (tab, selectedLineId) ->
                when {
                    tab == AppTab.ROUTES -> RoutesScreen(
                        uiState = uiState,
                        onOpenPicker = viewModel::openStationPicker,
                        onSwapStations = viewModel::swapStations,
                        onToggleFavorite = {
                            viewModel.toggleFavorite(uiState.fromStationId, uiState.toStationId)
                        },
                        onSelectDayFilter = viewModel::setDayFilter,
                        onToggleTransfers = viewModel::toggleTransfers,
                        onToggleUpcoming = viewModel::toggleUpcomingOnly,
                        onToggleArabic = viewModel::toggleArabicNames,
                        onJourneyClick = viewModel::openJourneyDetail
                    )
                    tab == AppTab.FAVORITES -> FavoritesScreen(
                        uiState = uiState,
                        nextDepartureProvider = viewModel::nextDepartureFor,
                        onOpenRoute = { fromId, toId -> viewModel.selectRoute(fromId, toId) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onRemoveFavorite = viewModel::removeFavoriteById
                    )
                    tab == AppTab.LINES && selectedLineId != null -> LineDetailScreen(
                        lineId = selectedLineId,
                        trains = uiState.lineTrains,
                        dayFilter = uiState.lineDayFilter,
                        todayDayFilter = uiState.todayDayFilter,
                        showArabicNames = uiState.showArabicNames,
                        onBack = viewModel::closeLine,
                        onReverseDirection = viewModel::reverseCurrentLine,
                        onSelectDayFilter = viewModel::setLineDayFilter,
                        onStationChipClick = viewModel::startSearchFromStation,
                        onTrainClick = viewModel::openTrainDetail
                    )
                    else -> LinesScreen(
                        showArabicNames = uiState.showArabicNames,
                        onOpenLine = viewModel::openLine
                    )
                }
            }
        }
    }

    // Modal station picker sheet
    if (uiState.pickerTarget != StationPickerTarget.NONE) {
        val isOrigin = uiState.pickerTarget == StationPickerTarget.ORIGIN
        StationPickerSheet(
            title = if (isOrigin) "Gare de départ" else "Gare d'arrivée",
            selectedStationId = if (isOrigin) uiState.fromStationId else uiState.toStationId,
            disabledStationId = if (isOrigin) uiState.toStationId else uiState.fromStationId,
            showArabicNames = uiState.showArabicNames,
            onSelect = viewModel::selectStation,
            onDismiss = viewModel::closeStationPicker
        )
    }

    // Modal journey stop timeline sheet
    uiState.selectedJourney?.let { journey ->
        JourneyDetailSheet(
            journey = journey,
            showArabicNames = uiState.showArabicNames,
            onDismiss = viewModel::closeJourneyDetail
        )
    }

    // Modal train stop timeline sheet (from Lines detail)
    uiState.selectedTrainDetail?.let { train ->
        TrainDetailSheet(
            train = train,
            showArabicNames = uiState.showArabicNames,
            onDismiss = viewModel::closeTrainDetail
        )
    }
}
