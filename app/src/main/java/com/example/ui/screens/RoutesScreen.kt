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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.JourneyOption
import com.example.data.schedule.SntfScheduleData
import com.example.ui.SntfUiState
import com.example.ui.StationPickerTarget
import com.example.ui.components.DayNightThemeToggle
import com.example.ui.components.JourneyCard
import com.example.ui.components.RoutePickerCard
import com.example.ui.i18n.LocalAppStrings

@Composable
fun RoutesScreen(
    uiState: SntfUiState,
    onOpenPicker: (StationPickerTarget) -> Unit,
    onSwapStations: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleTransfers: () -> Unit,
    onToggleUpcoming: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    hasOtaUpdate: Boolean = false,
    onJourneyClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val origin = SntfScheduleData.station(uiState.fromStationId)
    val destination = SntfScheduleData.station(uiState.toStationId)
    val crossesHub = SntfScheduleData.transferHubsFor(origin.id, destination.id).isNotEmpty()
    val strings = LocalAppStrings.current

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
                            text = strings.appName,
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
                            val dateText = if (uiState.isArabicMode) {
                                uiState.scheduleEffectiveDateAr
                            } else {
                                uiState.scheduleEffectiveDateFr
                            }
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = uiState.isArabicMode,
                            onClick = onToggleLanguage,
                            label = {
                                Text(
                                    text = if (uiState.isArabicMode) "AR" else "FR",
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
                                selected = uiState.isArabicMode,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("toggle_arabic_chip")
                        )

                        DayNightThemeToggle(
                            isDark = uiState.isDarkTheme,
                            onToggle = onToggleTheme
                        )

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (hasOtaUpdate) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = strings.actionOpenSettings,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Expressive route picker card
            item(key = "route_picker") {
                RoutePickerCard(
                    origin = origin,
                    destination = destination,
                    isFavorite = uiState.isCurrentRouteFavorite,
                    isArabic = uiState.isArabicMode,
                    onOriginClick = { onOpenPicker(StationPickerTarget.ORIGIN) },
                    onDestinationClick = { onOpenPicker(StationPickerTarget.DESTINATION) },
                    onSwapClick = onSwapStations,
                    onFavoriteClick = onToggleFavorite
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
                    val directCount = uiState.journeys.count { it is JourneyOption.Direct }
                    val transferCount = uiState.journeys.count { it is JourneyOption.WithTransfer }
                    Text(
                        text = strings.journeysBreakdown(directCount, transferCount),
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
                                        text = strings.filterTransfers,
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
                                    text = strings.filterUpcoming,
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
                                text = if (uiState.onlyUpcoming) strings.allTrainsDeparted else strings.noTrainsFound,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (uiState.onlyUpcoming) strings.allTrainsDepartedHint else strings.noTrainsFoundHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.onlyUpcoming) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = onToggleUpcoming) {
                                    Text(strings.showAllDay)
                                }
                            } else if (crossesHub && !uiState.includeTransfers) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(onClick = onToggleTransfers) {
                                    Text(strings.includeTransfersAction)
                                }
                            }
                        }
                    }
                }
            } else {
                val directJourneys = uiState.journeys.filterIsInstance<JourneyOption.Direct>()
                val transferJourneys = uiState.journeys.filterIsInstance<JourneyOption.WithTransfer>()
                val showSectionHeaders = directJourneys.isNotEmpty() && transferJourneys.isNotEmpty()

                if (showSectionHeaders) {
                    item(key = "hdr_directs") {
                        Text(
                            text = "${strings.sectionDirectTrains} (${directJourneys.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }
                }
                items(
                    items = directJourneys,
                    key = { it.key }
                ) { journey ->
                    JourneyCard(
                        journey = journey,
                        isNextDeparture = journey.key == uiState.nextJourneyKey,
                        currentMinutes = uiState.currentMinutesOfDay,
                        isArabic = uiState.isArabicMode,
                        onClick = { onJourneyClick(journey.key) },
                        modifier = Modifier.animateItem()
                    )
                }
                if (showSectionHeaders) {
                    item(key = "hdr_transfers") {
                        Text(
                            text = "${strings.sectionTransferOptions} (${transferJourneys.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(start = 4.dp, top = 12.dp)
                        )
                    }
                }
                items(
                    items = transferJourneys,
                    key = { it.key }
                ) { journey ->
                    JourneyCard(
                        journey = journey,
                        isNextDeparture = journey.key == uiState.nextJourneyKey,
                        currentMinutes = uiState.currentMinutesOfDay,
                        isArabic = uiState.isArabicMode,
                        onClick = { onJourneyClick(journey.key) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}
