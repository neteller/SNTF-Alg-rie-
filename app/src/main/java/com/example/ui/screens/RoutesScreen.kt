package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DayFilter
import com.example.data.schedule.SntfScheduleData
import com.example.ui.SntfUiState
import com.example.ui.StationPickerTarget
import com.example.ui.components.DayFilterSegmentedBar
import com.example.ui.components.JourneyCard
import com.example.ui.components.RoutePickerCard

@Composable
fun RoutesScreen(
    uiState: SntfUiState,
    onOpenPicker: (StationPickerTarget) -> Unit,
    onSwapStations: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectDayFilter: (DayFilter) -> Unit,
    onToggleTransfers: () -> Unit,
    onToggleUpcoming: () -> Unit,
    onToggleArabic: () -> Unit,
    onJourneyClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val origin = SntfScheduleData.station(uiState.fromStationId)
    val destination = SntfScheduleData.station(uiState.toStationId)
    val crossesHub = (origin.orderIndex < 17 && destination.orderIndex > 17) ||
        (origin.orderIndex > 17 && destination.orderIndex < 17)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Minimalist top brand header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Programme du ${stringResource(R.string.effective_date_short)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilterChip(
                        selected = uiState.showArabicNames,
                        onClick = onToggleArabic,
                        label = {
                            Text(
                                text = "FR / AR",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.showArabicNames,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.testTag("toggle_arabic_chip")
                    )
                }
            }

            // Expressive route picker card
            item(key = "route_picker") {
                RoutePickerCard(
                    origin = origin,
                    destination = destination,
                    isFavorite = uiState.isCurrentRouteFavorite,
                    showArabicNames = uiState.showArabicNames,
                    onOriginClick = { onOpenPicker(StationPickerTarget.ORIGIN) },
                    onDestinationClick = { onOpenPicker(StationPickerTarget.DESTINATION) },
                    onSwapClick = onSwapStations,
                    onFavoriteClick = onToggleFavorite
                )
            }

            // Day type segmented bar
            item(key = "day_filter") {
                DayFilterSegmentedBar(
                    selected = uiState.dayFilter,
                    todayFilter = uiState.todayDayFilter,
                    onSelect = onSelectDayFilter
                )
            }

            // Result count + minimalist filter chips
            item(key = "filter_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val count = uiState.journeys.size
                    Text(
                        text = when (count) {
                            0 -> "Aucun départ"
                            1 -> "1 départ"
                            else -> "$count départs"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = crossesHub,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            FilterChip(
                                selected = uiState.includeTransfers,
                                onClick = onToggleTransfers,
                                label = {
                                    Text(
                                        text = stringResource(R.string.filter_transfers),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("filter_transfers_chip")
                            )
                        }

                        FilterChip(
                            selected = uiState.onlyUpcoming,
                            onClick = onToggleUpcoming,
                            label = {
                                Text(
                                    text = stringResource(R.string.filter_upcoming),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("filter_upcoming_chip")
                        )
                    }
                }
            }

            if (uiState.journeys.isEmpty()) {
                item(key = "empty_results") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Train,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(
                                    if (uiState.onlyUpcoming) R.string.all_trains_departed
                                    else R.string.no_trains_found
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    if (uiState.onlyUpcoming) R.string.all_trains_departed_hint
                                    else R.string.no_trains_found_hint
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.onlyUpcoming) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = onToggleUpcoming) {
                                    Text("Afficher toute la journée")
                                }
                            } else if (crossesHub && !uiState.includeTransfers) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = onToggleTransfers) {
                                    Text("Inclure les correspondances")
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.journeys,
                    key = { it.key }
                ) { journey ->
                    JourneyCard(
                        journey = journey,
                        isNextDeparture = journey.key == uiState.nextJourneyKey,
                        currentMinutes = uiState.currentMinutesOfDay,
                        onClick = { onJourneyClick(journey.key) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}
