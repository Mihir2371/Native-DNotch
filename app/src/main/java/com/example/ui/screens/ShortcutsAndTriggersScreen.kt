package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SystemControlState
import com.example.model.ActivityType
import com.example.model.IslandSettings
import com.example.model.LiveTaskCategory
import com.example.model.PrivacyStatus
import com.example.model.RecordingMode
import com.example.model.ShortcutAction
import com.example.ui.MainViewModel
import com.example.ui.island.InteractiveShortcutsBar
import com.example.ui.island.shortcutIcon
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraOrange
import com.example.ui.theme.AuraRed
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ShortcutsScreen(
    viewModel: MainViewModel,
    settings: IslandSettings,
    systemState: SystemControlState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Interactive Shortcuts", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text(
                text = "Pick up to 6 animated shortcuts shown inside your expanded Island",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Live preview of the shortcut dock
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(26.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LIVE ISLAND DOCK PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuraCyan
                    )
                    InteractiveShortcutsBar(
                        shortcuts = settings.enabledShortcuts,
                        systemState = systemState,
                        stateStore = viewModel.stateStore,
                        hardwareController = viewModel.hardwareController,
                        onAfterAction = {}
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Available Shortcuts (${settings.enabledShortcuts.size}/6)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    ShortcutAction.entries.forEach { action ->
                        val selected = settings.enabledShortcuts.contains(action)
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.0f else 0.98f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "shortcut_row"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) AuraCyan.copy(alpha = 0.14f) else ObsidianCardElevated)
                                .border(
                                    1.dp,
                                    if (selected) AuraCyan.copy(alpha = 0.6f) else ObsidianBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    viewModel.hardwareController.triggerHaptic()
                                    viewModel.toggleShortcut(action)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("shortcut_pick_${action.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) AuraCyan else ObsidianCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = shortcutIcon(action),
                                        contentDescription = action.label,
                                        tint = if (selected) Color.Black else TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(action.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = AuraCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveTestScreen(
    viewModel: MainViewModel,
    privacyStatus: PrivacyStatus,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Live Activity Lab", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text(
                text = "Test any Dynamic Island / Notch popup immediately on the preview or live overlay",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            TriggerSectionCard(title = "Featured Multi-Task, Nav & Clocks") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerChip("Google Maps Nav", AuraEmerald) { viewModel.triggerMapsNavigation() }
                    TriggerChip("5m Timer", AuraOrange) { viewModel.triggerTimer(5) }
                    TriggerChip("Stopwatch", AuraCyan) { viewModel.triggerStopwatch() }
                    TriggerChip("Triple Split Combo", AuraCyan) { viewModel.triggerTripleSplitDemo() }
                    TriggerChip("Incoming Call", AuraEmerald) { viewModel.triggerIncomingCall() }
                    TriggerChip("Media Player", AuraViolet) { viewModel.triggerMediaPlayer() }
                    TriggerChip("Quick Reply Banner", AuraCyan) { viewModel.triggerQuickReplyBanner() }
                    TriggerChip("Alarm Countdown", AuraOrange) { viewModel.triggerAlarmPreAlert() }
                    TriggerChip("Bluetooth + Battery", AuraCyan) { viewModel.triggerBluetoothDevice() }
                }
            }
        }

        item {
            TriggerSectionCard(title = "Recordings, Captures & Privacy Dots") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerChip("Voice Recording", AuraRed) { viewModel.triggerRecording(RecordingMode.VOICE) }
                    TriggerChip("Screen Recording", AuraRed) { viewModel.triggerRecording(RecordingMode.SCREEN) }
                    TriggerChip("Screenshot Done", AuraViolet) { viewModel.triggerCaptureComplete(false) }
                    TriggerChip("Screen Rec Done", AuraViolet) { viewModel.triggerCaptureComplete(true) }
                    TriggerChip(
                        label = if (privacyStatus.micActive) "Mic Dot: ON" else "Mic Dot: OFF",
                        accent = AuraOrange
                    ) {
                        viewModel.toggleDemoPrivacyDots(!privacyStatus.micActive, privacyStatus.cameraActive)
                    }
                    TriggerChip(
                        label = if (privacyStatus.cameraActive) "Cam Dot: ON" else "Cam Dot: OFF",
                        accent = AuraEmerald
                    ) {
                        viewModel.toggleDemoPrivacyDots(privacyStatus.micActive, !privacyStatus.cameraActive)
                    }
                }
            }
        }

        item {
            TriggerSectionCard(title = "Live Activities") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveTaskCategory.entries.forEach { cat ->
                        TriggerChip(cat.label, AuraEmerald) { viewModel.triggerLiveTask(cat) }
                    }
                }
            }
        }

        item {
            TriggerSectionCard(title = "System & Power Popups") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ActivityType.WIFI_STATUS to "Wi-Fi",
                        ActivityType.VPN_STATUS to "VPN",
                        ActivityType.BLUETOOTH_STATUS to "Bluetooth",
                        ActivityType.NFC_STATUS to "NFC",
                        ActivityType.FLASHLIGHT to "Flashlight",
                        ActivityType.ROTATION_LOCK to "Rotation Lock",
                        ActivityType.DEBUGGING_STATUS to "USB/Wi-Fi ADB",
                        ActivityType.CHARGING_STATE to "Charging",
                        ActivityType.BATTERY_SAVER to "Battery Saver",
                        ActivityType.LOW_BATTERY to "Low Battery"
                    ).forEach { (type, label) ->
                        TriggerChip(label, AuraAmber) { viewModel.triggerSystemPopup(type) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun TriggerChip(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
    }
}
