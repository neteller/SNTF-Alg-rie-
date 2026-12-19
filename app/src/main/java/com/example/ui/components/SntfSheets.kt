package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.JourneyOption
import com.example.data.model.RouteBranch
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TrainStop
import com.example.data.model.formatMinutes
import com.example.data.schedule.SntfScheduleData
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeNote
import com.example.ui.theme.TimeCompactStyle
import com.example.ui.theme.TimeDisplayStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationPickerSheet(
    title: String,
    selectedStationId: String,
    disabledStationId: String,
    language: AppLanguage,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            SntfScheduleData.stations
        } else {
            SntfScheduleData.stations.filter { st ->
                st.nameFr.lowercase().contains(q) ||
                    st.nameEn.lowercase().contains(q) ||
                    st.nameAr.contains(query.trim()) ||
                    st.shortCode.lowercase().contains(q)
            }
        }
    }
    val centralStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.CENTRAL }
    }
    val eastStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.ALGER_THENIA || it.branch == RouteBranch.HUB }
    }
    val kabylieStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.THENIA_OUED_AISSI }
    }
    val westStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.WEST_TRUNK || it.branch == RouteBranch.EL_AFFROUN }
    }
    val zeraldaStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.ZERALDA }
    }
    val airportStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.AIRPORT }
    }
    val longDistanceEastStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.GRANDES_LIGNES_EST }
    }
    val longDistanceWestStations = remember(filtered) {
        filtered.filter { it.branch == RouteBranch.GRANDES_LIGNES_ORAN }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_station_picker")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.actionClose
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_search_input"),
                placeholder = {
                    Text(strings.actionSearchStation)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.actionClose
                            )
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val groups = listOf(
                    strings.groupCentral to centralStations,
                    strings.groupEast to eastStations,
                    strings.groupKabylie to kabylieStations,
                    strings.groupWest to westStations,
                    strings.groupZeralda to zeraldaStations,
                    strings.groupAirport to airportStations,
                    strings.groupLongDistanceWest to longDistanceWestStations,
                    strings.groupLongDistanceEast to longDistanceEastStations
                ).filter { it.second.isNotEmpty() }

                groups.forEachIndexed { gIdx, (label, list) ->
                    item(key = "hdr_$label") {
                        if (gIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                        SectionHeaderLabel(label)
                    }
                    items(list, key = { it.id }) { station ->
                        StationPickerRow(
                            station = station,
                            isSelected = station.id == selectedStationId,
                            isHub = station.id in setOf(
                                "agha", "el_harrach", "thenia", "bab_ezzouar",
                                "birtouta", "blida", "beni_mansour", "el_gourzi", "oran"
                            ),
                            isSameAsOther = station.id == disabledStationId,
                            language = language,
                            onClick = { onSelect(station.id) }
                        )
                    }
                }
                if (groups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.noStationFound(query),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
private fun StationPickerRow(
    station: Station,
    isSelected: Boolean,
    isHub: Boolean,
    isSameAsOther: Boolean,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag("station_option_${station.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isHub -> MaterialTheme.colorScheme.tertiary
                            station.branch == RouteBranch.THENIA_OUED_AISSI -> MaterialTheme.colorScheme.secondary
                            station.branch == RouteBranch.AIRPORT -> MaterialTheme.colorScheme.tertiary
                            station.branch == RouteBranch.ZERALDA -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = station.displayName(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val strings = LocalAppStrings.current
                    if (isHub) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = strings.transferBadgeShort,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isSameAsOther) {
                        Text(
                            text = strings.willSwapLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Text(
            text = station.shortCode,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDetailSheet(
    journey: JourneyOption,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.timelineTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.totalDuration(journey.totalDurationMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.actionClose
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Summary banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatMinutes(journey.departureMinutes),
                            style = TimeDisplayStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val fromId = when (journey) {
                            is JourneyOption.Direct -> journey.fromStop.stationId
                            is JourneyOption.WithTransfer -> journey.firstLeg.fromStop.stationId
                        }
                        Text(
                            text = SntfScheduleData.station(fromId).displayName(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    RuleBadge(
                        rule = journey.primaryRule,
                        customLabel = journey.displayCustomDaysLabel(language)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatMinutes(journey.arrivalMinutes),
                            style = TimeDisplayStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val toId = when (journey) {
                            is JourneyOption.Direct -> journey.toStop.stationId
                            is JourneyOption.WithTransfer -> journey.secondLeg.toStop.stationId
                        }
                        Text(
                            text = SntfScheduleData.station(toId).displayName(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                when (journey) {
                    is JourneyOption.Direct -> {
                        item {
                            LegHeader(journey.train, language)
                        }
                        items(journey.segmentStops.indices.toList()) { idx ->
                            val stop = journey.segmentStops[idx]
                            TimelineStopRow(
                                stop = stop,
                                isFirst = idx == 0,
                                isLast = idx == journey.segmentStops.lastIndex,
                                language = language,
                                isHighlight = idx == 0 || idx == journey.segmentStops.lastIndex
                            )
                        }
                    }
                    is JourneyOption.WithTransfer -> {
                        item { LegHeader(journey.firstLeg.train, language) }
                        items(journey.firstLeg.segmentStops.indices.toList()) { idx ->
                            val stop = journey.firstLeg.segmentStops[idx]
                            TimelineStopRow(
                                stop = stop,
                                isFirst = idx == 0,
                                isLast = idx == journey.firstLeg.segmentStops.lastIndex,
                                language = language,
                                isHighlight = idx == 0 || idx == journey.firstLeg.segmentStops.lastIndex
                            )
                        }
                        item {
                            val isTight = journey.isTightConnection
                            val containerColor = if (isTight) {
                                com.example.ui.theme.SntfAmberContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                            val contentColor = if (isTight) {
                                com.example.ui.theme.SntfOnAmberContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = containerColor
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            tint = contentColor
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.transferAt(
                                                    SntfScheduleData.station(journey.transferStationId).displayName(language)
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = contentColor
                                            )
                                            Text(
                                                text = "${strings.arrShortPrefix} ${formatMinutes(journey.hubArrivalMinutes)}  •  ${strings.depShortPrefix} ${formatMinutes(journey.hubDepartureMinutes)}  •  ${strings.waitTime(journey.waitMinutes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = contentColor
                                            )
                                        }
                                        if (isTight) {
                                            Surface(
                                                shape = CircleShape,
                                                color = com.example.ui.theme.SntfAmber.copy(alpha = 0.28f)
                                            ) {
                                                Text(
                                                    text = strings.tightConnectionLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = contentColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (isTight) {
                                        Text(
                                            text = strings.tightConnectionHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = contentColor.copy(alpha = 0.85f),
                                            modifier = Modifier.padding(start = 34.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item { LegHeader(journey.secondLeg.train, language) }
                        items(journey.secondLeg.segmentStops.indices.toList()) { idx ->
                            val stop = journey.secondLeg.segmentStops[idx]
                            TimelineStopRow(
                                stop = stop,
                                isFirst = idx == 0,
                                isLast = idx == journey.secondLeg.segmentStops.lastIndex,
                                language = language,
                                isHighlight = idx == 0 || idx == journey.secondLeg.segmentStops.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainDetailSheet(
    train: TrainService,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrainNumberChip(
                        number = SntfScheduleData.localizeLabel(train.number, language),
                        isKabylie = train.lineId.contains("oued_aissi")
                    )
                    Column {
                        val oLabel = SntfScheduleData.localizeLabel(train.originLabel, language)
                        val dLabel = SntfScheduleData.localizeLabel(train.destinationLabel, language)
                        Text(
                            text = strings.routeArrow(oLabel, dLabel),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = train.displayRuleLabel(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.actionClose
                    )
                }
            }

            if (train.noteFr != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = localizeNote(train.noteFr, language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(train.stops.indices.toList()) { idx ->
                    TimelineStopRow(
                        stop = train.stops[idx],
                        isFirst = idx == 0,
                        isLast = idx == train.stops.lastIndex,
                        language = language,
                        isHighlight = idx == 0 || idx == train.stops.lastIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun LegHeader(train: TrainService, language: AppLanguage) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrainNumberChip(
                number = SntfScheduleData.localizeLabel(train.number, language),
                isKabylie = train.lineId.contains("oued_aissi")
            )
            val strings = LocalAppStrings.current
            val oLabel = SntfScheduleData.localizeLabel(train.originLabel, language)
            val dLabel = SntfScheduleData.localizeLabel(train.destinationLabel, language)
            Text(
                text = strings.routeArrow(oLabel, dLabel),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            RuleBadge(
                rule = train.rule,
                compact = true,
                customLabel = when (language) {
                    AppLanguage.FRENCH -> train.operatingDaysLabelFr
                    AppLanguage.ENGLISH -> train.operatingDaysLabelEn
                    AppLanguage.ARABIC -> train.operatingDaysLabelAr
                }
            )
        }
        if (train.noteFr != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = localizeNote(train.noteFr, language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimelineStopRow(
    stop: TrainStop,
    isFirst: Boolean,
    isLast: Boolean,
    language: AppLanguage,
    isHighlight: Boolean
) {
    val station = SntfScheduleData.station(stop.stationId)
    val dotColor = when {
        isFirst -> MaterialTheme.colorScheme.primary
        isLast -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val timeText = if (stop.arrivalMinutes != stop.minutes && !isFirst && !isLast) {
            formatMinutes(stop.arrivalMinutes)
        } else {
            formatMinutes(stop.minutes)
        }
        Text(
            text = timeText,
            style = TimeCompactStyle.copy(
                fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isHighlight) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )

        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(17.dp)
                        .background(
                            if (isFirst) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
                Box(
                    modifier = Modifier
                        .size(if (isHighlight) 12.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (isHighlight) dotColor else MaterialTheme.colorScheme.surface)
                        .border(
                            width = if (isHighlight) 0.dp else 2.dp,
                            color = dotColor,
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(17.dp)
                        .background(
                            if (isLast) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = station.displayName(language),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isHighlight) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (stop.arrivalMinutes != stop.minutes && !isFirst && !isLast) {
            val strings = LocalAppStrings.current
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "${strings.depShortPrefix} ${formatMinutes(stop.minutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
