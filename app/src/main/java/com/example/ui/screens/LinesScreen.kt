package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.DayFilter
import com.example.data.model.LineGroup
import com.example.data.model.OperatingRule
import com.example.data.model.TransitLine
import com.example.data.schedule.SntfScheduleData
import com.example.ui.components.RuleBadge
import com.example.ui.i18n.LocalAppStrings

@Composable
fun LinesScreen(
    language: AppLanguage,
    onOpenLine: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
            item(key = "lines_header") {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        text = strings.tabLines,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.effectiveDateFull,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Minimalist editorial hero card with bundled artwork
            item(key = "hero_banner") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_train_1797662985134),
                            contentDescription = strings.cdHeroTrain,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (language == AppLanguage.ARABIC) listOf(
                                            Color.Transparent,
                                            Color(0xB30A3963),
                                            Color(0xE60A3963)
                                        ) else listOf(
                                            Color(0xE60A3963),
                                            Color(0xB30A3963),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 20.dp)
                                .widthIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = strings.effectiveDateShort,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = strings.heroBannerTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = strings.heroBannerSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Grouped lines across the full Algiers suburban network
            LineGroup.entries.forEach { group ->
                val groupLines = SntfScheduleData.lines.filter { it.group == group }
                if (groupLines.isNotEmpty()) {
                    item(key = "grp_${group.name}") {
                        Text(
                            text = group.displayLabel(language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(
                        items = groupLines,
                        key = { it.id }
                    ) { line ->
                        LineOverviewCard(
                            line = line,
                            language = language,
                            trainCount = SntfScheduleData.trainsForLine(line.id, DayFilter.ALL).size,
                            onClick = { onOpenLine(line.id) }
                        )
                    }
                }
            }

            // Official legend card from the PDFs
            item(key = "legend_card") {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.sectionLegend,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LegendRow(
                            rule = OperatingRule.DAILY,
                            description = strings.legendDailyDesc
                        )
                        LegendRow(
                            rule = OperatingRule.EXCEPT_FRIDAY,
                            description = strings.legendNoFridayDesc
                        )
                        LegendRow(
                            rule = OperatingRule.FRIDAY_ONLY,
                            description = strings.legendFridayOnlyDesc
                        )
                    }
                }
            }

            // External official website link
            item(key = "official_site_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.infoOtherLines,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(SntfScheduleData.OFFICIAL_WEBSITE)
                                )
                                context.startActivity(intent)
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("open_sntf_website_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.actionOpenWebsite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineOverviewCard(
    line: TransitLine,
    language: AppLanguage,
    trainCount: Int,
    onClick: () -> Unit
) {
    val iconContainer = when (line.group) {
        LineGroup.AIRPORT -> MaterialTheme.colorScheme.tertiaryContainer
        LineGroup.TRANSVERSAL -> MaterialTheme.colorScheme.secondaryContainer
        LineGroup.LONG_DISTANCE -> MaterialTheme.colorScheme.primaryContainer
        LineGroup.EAST -> if (line.isKabylieBranch) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        LineGroup.WEST -> MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = when (line.group) {
        LineGroup.AIRPORT -> MaterialTheme.colorScheme.tertiary
        LineGroup.TRANSVERSAL -> MaterialTheme.colorScheme.secondary
        LineGroup.LONG_DISTANCE -> MaterialTheme.colorScheme.primary
        LineGroup.EAST -> if (line.isKabylieBranch) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.primary
        }
        LineGroup.WEST -> MaterialTheme.colorScheme.primary
    }
    val icon = when (line.group) {
        LineGroup.AIRPORT -> Icons.Rounded.Flight
        LineGroup.TRANSVERSAL -> Icons.Rounded.SwapHoriz
        LineGroup.LONG_DISTANCE -> Icons.Rounded.DirectionsTransit
        LineGroup.EAST -> if (line.isKabylieBranch) Icons.Rounded.DirectionsTransit else Icons.Rounded.Train
        LineGroup.WEST -> Icons.Rounded.Train
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("line_card_${line.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            val strings = LocalAppStrings.current
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line.displayTitle(language),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.lineSubtitleWithCount(trainCount, line.displaySubtitle(language)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = strings.actionViewTimetable,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LegendRow(rule: OperatingRule, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RuleBadge(rule = rule, compact = true)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
