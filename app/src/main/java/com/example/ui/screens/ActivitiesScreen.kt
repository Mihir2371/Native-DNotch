package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ActivityCategory
import com.example.model.ActivityType
import com.example.model.IslandSettings
import com.example.ui.MainViewModel
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraOrange
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ActivitiesScreen(
    viewModel: MainViewModel,
    settings: IslandSettings,
    onPickScreenshotFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = ActivityCategory.entries.map { cat ->
        cat to ActivityType.entries.filter { it.category == cat }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Activity Toggles",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Turn every island popup and listener on or off",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Row {
                    TextButton(onClick = { viewModel.setAllActivitiesEnabled(true) }) {
                        Text("All On", color = AuraCyan)
                    }
                    TextButton(onClick = { viewModel.setAllActivitiesEnabled(false) }) {
                        Text("All Off", color = TextSecondary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Collapse (${settings.autoCollapseSeconds}s)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = if (settings.autoExpandEnabled) {
                            "Per-activity auto-collapse after auto-expand"
                        } else {
                            "Global Auto-Expand is off in Studio"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row {
                    TextButton(
                        onClick = { viewModel.setAllActivitiesAutoCollapse(true) },
                        modifier = Modifier.testTag("autocollapse_all_on")
                    ) {
                        Text("All On", color = AuraEmerald)
                    }
                    TextButton(
                        onClick = { viewModel.setAllActivitiesAutoCollapse(false) },
                        modifier = Modifier.testTag("autocollapse_all_off")
                    ) {
                        Text("All Off", color = TextSecondary)
                    }
                }
            }
        }

        items(grouped, key = { it.first.name }) { (category, types) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AuraCyan
                    )

                    types.forEach { type ->
                        val enabled = settings.isActivityEnabled(type)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianCardElevated)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = type.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { viewModel.setActivityEnabled(type, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = AuraCyan,
                                        checkedThumbColor = Color.Black
                                    ),
                                    modifier = Modifier.testTag("toggle_${type.name}")
                                )
                            }

                            if (enabled && !type.isExpandable) {
                                Text(
                                    text = if (type == ActivityType.HOTSPOT_STATUS) {
                                        "Compact icon only • Non-expandable until Hotspot turns off"
                                    } else {
                                        "Compact pill only • Non-expandable"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            } else if (enabled) {
                                val autoCollapse = settings.isAutoCollapseEnabled(type)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianCard.copy(alpha = 0.72f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "Auto-Collapse",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = when {
                                                !settings.autoExpandEnabled -> "Requires Auto-Expand in Studio"
                                                autoCollapse -> "Collapses after ${settings.autoCollapseSeconds}s when auto-expanded"
                                                else -> "Stays expanded until tapped or dismissed"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = autoCollapse,
                                        onCheckedChange = { viewModel.setActivityAutoCollapse(type, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedTrackColor = AuraEmerald,
                                            checkedThumbColor = Color.Black
                                        ),
                                        modifier = Modifier.testTag("autocollapse_${type.name}")
                                    )
                                }
                            }

                            // Customizable Alarm Pre-Ring Lead Time (1 min to 120 min / 2 hours)
                            if (type == ActivityType.ALARM_PRE_ALERT && enabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Show before alarm",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = formatMinutesLabel(settings.alarmLeadMinutes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AuraOrange
                                        )
                                    }
                                    Slider(
                                        value = settings.alarmLeadMinutes.toFloat(),
                                        onValueChange = { viewModel.setAlarmLeadMinutes(it.roundToInt()) },
                                        valueRange = 1f..120f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = AuraOrange,
                                            activeTrackColor = AuraOrange
                                        )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(1, 10, 30, 60, 120).forEach { preset ->
                                            val active = settings.alarmLeadMinutes == preset
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (active) AuraOrange else ObsidianCard)
                                                    .clickable { viewModel.setAlarmLeadMinutes(preset) }
                                                    .padding(vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (preset >= 60) "${preset / 60}h" else "${preset}m",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) Color.Black else TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Customizable Low Battery Threshold (5% to 20%)
                            if (type == ActivityType.LOW_BATTERY && enabled) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Trigger below battery %",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "${settings.lowBatteryThreshold}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AuraAmber
                                        )
                                    }
                                    Slider(
                                        value = settings.lowBatteryThreshold.toFloat(),
                                        onValueChange = { viewModel.setLowBatteryThreshold(it.roundToInt()) },
                                        valueRange = 5f..20f,
                                        steps = 14,
                                        colors = SliderDefaults.colors(
                                            thumbColor = AuraAmber,
                                            activeTrackColor = AuraAmber
                                        )
                                    )
                                }
                            }

                            // Screenshot folder link button
                            if (type == ActivityType.SCREENSHOT_CAPTURE && enabled) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (settings.screenshotFolderUri != null) {
                                        "Watching linked Screenshots folder + System directories (Tap to change)"
                                    } else {
                                        "Tap here to link your Screenshots folder for instant file detection"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AuraCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onPickScreenshotFolder)
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMinutesLabel(minutes: Int): String {
    return when {
        minutes == 60 -> "1 hr before"
        minutes == 120 -> "2 hrs before"
        minutes > 60 -> "1 hr ${minutes - 60} min before"
        else -> "$minutes min before"
    }
}
