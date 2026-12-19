package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DayFilter
import com.example.data.model.TrainService
import com.example.data.schedule.SntfScheduleData
import com.example.ui.components.CompactTrainRowCard
import com.example.ui.components.DayFilterSegmentedBar

@Composable
fun LineDetailScreen(
    lineId: String,
    trains: List<TrainService>,
    dayFilter: DayFilter,
    todayDayFilter: DayFilter,
    showArabicNames: Boolean,
    onBack: () -> Unit,
    onReverseDirection: () -> Unit,
    onSelectDayFilter: (DayFilter) -> Unit,
    onStationChipClick: (String) -> Unit,
    onTrainClick: (TrainService) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val line = SntfScheduleData.lines.firstOrNull { it.id == lineId } ?: return
    val stations = SntfScheduleData.stationsForLine(lineId)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "detail_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("line_detail_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                        Column {
                            Text(
                                text = line.titleFr,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (showArabicNames) {
                                Text(
                                    text = line.titleAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onReverseDirection,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("reverse_line_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.switch_direction),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item(key = "detail_day_filter") {
                DayFilterSegmentedBar(
                    selected = dayFilter,
                    todayFilter = todayDayFilter,
                    onSelect = onSelectDayFilter
                )
            }

            item(key = "stations_row") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Gares desservies (appuyez pour rechercher)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(stations, key = { it.id }) { station ->
                            AssistChip(
                                onClick = { onStationChipClick(station.id) },
                                label = { Text(station.nameFr) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            item(key = "trains_count") {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${trains.size} trains programmés",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(trains, key = { it.id }) { train ->
                val firstStop = train.stops.first()
                val lastStop = train.stops.last()
                CompactTrainRowCard(
                    number = train.number,
                    originLabel = train.originLabel,
                    destinationLabel = train.destinationLabel,
                    departureMinutes = firstStop.minutes,
                    arrivalMinutes = lastStop.arrivalMinutes,
                    rule = train.rule,
                    isKabylie = train.lineId.contains("oued_aissi"),
                    onClick = { onTrainClick(train) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
