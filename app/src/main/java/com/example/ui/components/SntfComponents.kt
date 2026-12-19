package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.OperatingRule
import com.example.data.model.Station
import com.example.data.model.formatCountdown
import com.example.data.model.formatDuration
import com.example.data.model.formatMinutes
import com.example.data.schedule.SntfScheduleData
import com.example.ui.theme.SntfAmber
import com.example.ui.theme.SntfAmberContainer
import com.example.ui.theme.SntfFriday
import com.example.ui.theme.SntfFridayContainer
import com.example.ui.theme.SntfOnAmberContainer
import com.example.ui.theme.SntfOnFridayContainer
import com.example.ui.theme.SntfOnWeekdayContainer
import com.example.ui.theme.SntfWeekdayContainer
import com.example.ui.theme.SntfWeekdayGreen
import com.example.ui.theme.TimeCompactStyle
import com.example.ui.theme.TimeDisplayStyle
import com.example.ui.theme.TrainBadgeCodeStyle

@Composable
fun ruleColors(rule: OperatingRule): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (rule) {
        OperatingRule.DAILY -> if (dark) {
            Color(0xFF4B3008) to SntfAmberContainer
        } else {
            SntfAmberContainer to SntfOnAmberContainer
        }
        OperatingRule.EXCEPT_FRIDAY -> if (dark) {
            Color(0xFF0E3B22) to SntfWeekdayContainer
        } else {
            SntfWeekdayContainer to SntfOnWeekdayContainer
        }
        OperatingRule.FRIDAY_ONLY -> if (dark) {
            Color(0xFF4E1B08) to SntfFridayContainer
        } else {
            SntfFridayContainer to SntfOnFridayContainer
        }
    }
}

@Composable
fun ruleAccentDot(rule: OperatingRule): Color = when (rule) {
    OperatingRule.DAILY -> SntfAmber
    OperatingRule.EXCEPT_FRIDAY -> SntfWeekdayGreen
    OperatingRule.FRIDAY_ONLY -> SntfFriday
}

@Composable
fun RuleBadge(
    rule: OperatingRule,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (container, content) = ruleColors(rule)
    val dotColor = ruleAccentDot(rule)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = if (compact) rule.code else rule.labelFr,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = content,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TrainNumberChip(
    number: String,
    isKabylie: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (isKabylie) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val fg = if (isKabylie) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Train,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = number,
                style = TrainBadgeCodeStyle,
                color = fg
            )
        }
    }
}

@Composable
fun DayFilterSegmentedBar(
    selected: DayFilter,
    todayFilter: DayFilter,
    onSelect: (DayFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DayFilter.entries.forEach { filter ->
                val isSelected = selected == filter
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "day_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "day_fg"
                )
                val isToday = filter == todayFilter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { onSelect(filter) }
                        .testTag("day_filter_${filter.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.secondary
                                    )
                            )
                        }
                        Text(
                            text = filter.labelFr,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoutePickerCard(
    origin: Station,
    destination: Station,
    isFavorite: Boolean,
    showArabicNames: Boolean,
    onOriginClick: () -> Unit,
    onDestinationClick: () -> Unit,
    onSwapClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var swapAngle by remember { mutableFloatStateOf(0f) }
    val animatedSwapRotation by animateFloatAsState(
        targetValue = swapAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "swap_rotation"
    )
    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fav_scale"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StationSelectorRow(
                            label = stringResource(R.string.label_departure),
                            station = origin,
                            showArabic = showArabicNames,
                            isOrigin = true,
                            onClick = onOriginClick,
                            testTag = "origin_station_selector"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(14.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            Spacer(modifier = Modifier.width(21.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            )
                        }
                        StationSelectorRow(
                            label = stringResource(R.string.label_arrival),
                            station = destination,
                            showArabic = showArabicNames,
                            isOrigin = false,
                            onClick = onDestinationClick,
                            testTag = "destination_station_selector"
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onFavoriteClick,
                            modifier = Modifier
                                .testTag("favorite_route_button")
                                .scale(favScale)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.action_favorite_remove
                                    else R.string.action_favorite_add
                                ),
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Surface(
                            onClick = {
                                swapAngle += 180f
                                onSwapClick()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("swap_stations_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = stringResource(R.string.action_swap_stations),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .rotate(animatedSwapRotation)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationSelectorRow(
    label: String,
    station: Station,
    showArabic: Boolean,
    isOrigin: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isOrigin) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = station.nameFr,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showArabic) {
                    Text(
                        text = station.nameAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun JourneyCard(
    journey: JourneyOption,
    isNextDeparture: Boolean,
    currentMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPast = journey.departureMinutes < currentMinutes && isNextDeparture.not()
    val containerColor = if (isNextDeparture) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderStroke = if (isNextDeparture) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val minutesUntil = journey.departureMinutes - currentMinutes

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("journey_card_${journey.key}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNextDeparture) 2.dp else 0.dp),
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Top metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (journey) {
                        is JourneyOption.Direct -> {
                            val isKabylie = journey.train.lineId.contains("oued_aissi")
                            TrainNumberChip(number = journey.train.number, isKabylie = isKabylie)
                            Text(
                                text = "→ ${journey.train.destinationLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        is JourneyOption.WithTransfer -> {
                            TrainNumberChip(
                                number = journey.firstLeg.train.number,
                                isKabylie = journey.firstLeg.train.lineId.contains("oued_aissi")
                            )
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            TrainNumberChip(
                                number = journey.secondLeg.train.number,
                                isKabylie = journey.secondLeg.train.lineId.contains("oued_aissi")
                            )
                        }
                    }
                }

                if (isNextDeparture && minutesUntil >= 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatCountdown(minutesUntil),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                } else {
                    RuleBadge(rule = journey.primaryRule, compact = false)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main departure -> duration -> arrival timeline row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatMinutes(journey.departureMinutes),
                    style = TimeDisplayStyle,
                    color = if (isNextDeparture) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatDuration(journey.totalDurationMinutes),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        if (journey is JourneyOption.WithTransfer) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val stopSummary = when (journey) {
                        is JourneyOption.Direct -> {
                            val inter = (journey.segmentStops.size - 2).coerceAtLeast(0)
                            if (inter == 0) "Direct • sans arrêt" else "Direct • $inter arrêts"
                        }
                        is JourneyOption.WithTransfer -> {
                            val hub = SntfScheduleData.station(journey.transferStationId).nameFr
                            "Corresp. $hub • ${journey.waitMinutes} min"
                        }
                    }
                    Text(
                        text = stopSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (journey is JourneyOption.WithTransfer) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = formatMinutes(journey.arrivalMinutes),
                    style = TimeDisplayStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isNextDeparture || journey is JourneyOption.WithTransfer || isPast) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isNextDeparture) {
                        RuleBadge(rule = journey.primaryRule, compact = false)
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Text(
                        text = "Voir les arrêts",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun CompactTrainRowCard(
    number: String,
    originLabel: String,
    destinationLabel: String,
    departureMinutes: Int,
    arrivalMinutes: Int,
    rule: OperatingRule,
    isKabylie: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("train_row_$number"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                TrainNumberChip(number = number, isKabylie = isKabylie)
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatMinutes(departureMinutes),
                            style = TimeCompactStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(13.dp)
                                .rotate(-90f)
                        )
                        Text(
                            text = formatMinutes(arrivalMinutes),
                            style = TimeCompactStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$originLabel → $destinationLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            RuleBadge(rule = rule, compact = false)
        }
    }
}
