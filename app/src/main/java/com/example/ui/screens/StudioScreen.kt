package com.example.ui.screens

import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SystemControlState
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.IslandStyleMode
import com.example.model.PrivacyStatus
import com.example.model.SplitBubbleMode
import com.example.ui.MainViewModel
import com.example.ui.island.DynamicIslandCapsuleHost
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    viewModel: MainViewModel,
    settings: IslandSettings,
    activities: List<IslandActivity>,
    expandedActivityId: String?,
    privacyStatus: PrivacyStatus,
    systemState: SystemControlState,
    ramUsageMb: Float,
    overlayRunning: Boolean,
    listenerConnected: Boolean,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onPickScreenshotFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with lightweight RAM indicator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NotchAura",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Dynamic Island & iPhone 13 Notch Studio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                // Live lightweight RAM meter (<80MB badge)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianCardElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Memory,
                        contentDescription = "RAM usage",
                        tint = if (ramUsageMb < 80f) AuraEmerald else AuraAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${ramUsageMb.roundToInt()} MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ramUsageMb < 80f) AuraEmerald else AuraAmber
                    )
                }
            }
        }

        // Interactive Live Preview Stage
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.5.dp, ObsidianBorder, RoundedCornerShape(26.dp))
                    .then(
                        if (expandedActivityId != null) {
                            Modifier.pointerInput(expandedActivityId) {
                                detectTapGestures {
                                    viewModel.stateStore.setExpandedActivity(null)
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_preview_wallpaper),
                    contentDescription = "Interactive island preview backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x99000000), Color(0x22000000), Color(0xAA06070B))
                            )
                        )
                )

                // Simulated waterdroplet notch guide behind the island when in iPhone 13 Notch mode
                if (settings.styleMode == IslandStyleMode.IPHONE_13_NOTCH) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 24.dp, height = 20.dp)
                            .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                            .background(Color(0xFF1A2234))
                    )
                }

                // Live Interactive Island / Notch right on the preview phone screen
                DynamicIslandCapsuleHost(
                    settings = settings,
                    activities = activities,
                    expandedActivityId = expandedActivityId,
                    privacyStatus = privacyStatus,
                    systemState = systemState,
                    stateStore = viewModel.stateStore,
                    hardwareController = viewModel.hardwareController,
                    onRequestTextInputFocus = {},
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activities.isEmpty()) "Dynamic Island ready"
                        else "${activities.size} active • Tap to expand",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary.copy(alpha = 0.85f)
                    )
                    if (activities.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = AuraCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.stateStore.clearAllActivities() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // System Overlay & Permissions Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = null, tint = AuraCyan)
                            Column {
                                Text("Accessibility Overlay", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (overlayRunning && settings.islandEnabled) "Active over status bar & apps"
                                    else "Enable Accessibility Overlay to float over status bar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.islandEnabled && (overlayRunning || hasOverlayPermission),
                            onCheckedChange = { wantOn ->
                                if (wantOn) {
                                    if (!viewModel.startOverlayIfPermitted()) {
                                        onRequestOverlayPermission()
                                    }
                                } else {
                                    viewModel.setIslandEnabled(false)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = AuraCyan, checkedThumbColor = Color.Black),
                            modifier = Modifier.testTag("master_overlay_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionStatusChip(
                            label = if (hasOverlayPermission) "Access Overlay OK" else "Enable Access",
                            granted = hasOverlayPermission,
                            onClick = onRequestOverlayPermission,
                            modifier = Modifier.weight(1f)
                        )
                        PermissionStatusChip(
                            label = if (listenerConnected) "Listener OK" else "Notif Access",
                            granted = listenerConnected,
                            onClick = onRequestNotificationListener,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickScreenshotFolder,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (settings.screenshotFolderUri != null) "Folder Linked" else "Screenshot Folder",
                                maxLines = 1
                            )
                        }
                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onRequestPostNotifications,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AuraCyan, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Alerts Perm", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Island Shape Mode + Split Bubbles Preference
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Notch & Island Style", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IslandStyleMode.entries.forEach { mode ->
                            val selected = settings.styleMode == mode
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) AuraCyan.copy(alpha = 0.16f) else ObsidianCardElevated)
                                    .border(
                                        1.5.dp,
                                        if (selected) AuraCyan else ObsidianBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.setStyleMode(mode) }
                                    .padding(12.dp)
                                    .testTag("style_mode_${mode.name}"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) AuraCyan else TextPrimary
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Text("Split Island Activity Bubbles", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SplitBubbleMode.entries.forEach { split ->
                            val selected = settings.splitBubbleMode == split
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) AuraCyan else ObsidianCardElevated)
                                    .clickable { viewModel.setSplitBubbleMode(split) }
                                    .padding(vertical = 10.dp)
                                    .testTag("split_mode_${split.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = split.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.Black else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Size, Position & Haptic Customization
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = AuraCyan)
                            Text("Size & Position", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        IconButton(onClick = { viewModel.resetGeometry() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset geometry", tint = TextSecondary)
                        }
                    }

                    GeometrySlider(
                        label = "Width Scale",
                        valueText = "${(settings.widthScale * 100).roundToInt()}%",
                        value = settings.widthScale,
                        range = 0.75f..1.45f,
                        onValueChange = { viewModel.updateGeometry(widthScale = it) }
                    )
                    GeometrySlider(
                        label = "Height",
                        valueText = "${settings.heightDp.roundToInt()} dp",
                        value = settings.heightDp,
                        range = 26f..50f,
                        onValueChange = { viewModel.updateGeometry(heightDp = it) }
                    )
                    GeometrySlider(
                        label = "Horizontal Offset X",
                        valueText = "${settings.offsetXdp.roundToInt()} dp",
                        value = settings.offsetXdp,
                        range = -80f..80f,
                        onValueChange = { viewModel.updateGeometry(offsetXdp = it) }
                    )
                    if (settings.styleMode == IslandStyleMode.DYNAMIC_ISLAND) {
                        GeometrySlider(
                            label = "Vertical Offset Y",
                            valueText = "${settings.offsetYdp.roundToInt()} dp",
                            value = settings.offsetYdp,
                            range = 0f..60f,
                            onValueChange = { viewModel.updateGeometry(offsetYdp = it) }
                        )
                    }
                    GeometrySlider(
                        label = "Corner Roundness",
                        valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                        value = settings.cornerRadiusDp,
                        range = 12f..34f,
                        onValueChange = { viewModel.updateGeometry(cornerRadiusDp = it) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Vibration, contentDescription = null, tint = AuraEmerald)
                            Text("iOS Haptic Feedback", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                        Switch(
                            checked = settings.hapticFeedbackEnabled,
                            onCheckedChange = { viewModel.setHapticEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = AuraEmerald, checkedThumbColor = Color.Black)
                        )
                    }
                }
            }
        }

        // Auto-Expand & Auto-Collapse Customization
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.OpenInFull, contentDescription = null, tint = AuraCyan)
                            Column {
                                Text("Auto-Expand Popups", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "Auto-expanded alerts collapse after delay; manual taps stay open",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.autoExpandEnabled,
                            onCheckedChange = { viewModel.setAutoExpandEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = AuraCyan, checkedThumbColor = Color.Black),
                            modifier = Modifier.testTag("auto_expand_switch")
                        )
                    }

                    if (settings.autoExpandEnabled) {
                        GeometrySlider(
                            label = "Auto-Collapse Delay",
                            valueText = "${settings.autoCollapseSeconds}s",
                            value = settings.autoCollapseSeconds.toFloat(),
                            range = 2f..15f,
                            onValueChange = { viewModel.setAutoCollapseSeconds(it.roundToInt()) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 4, 6, 10, 15).forEach { sec ->
                                val selected = settings.autoCollapseSeconds == sec
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) AuraCyan else ObsidianCardElevated)
                                        .clickable { viewModel.setAutoCollapseSeconds(sec) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.Black else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusChip(
    label: String,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (granted) AuraEmerald.copy(alpha = 0.14f) else AuraAmber.copy(alpha = 0.14f))
            .border(
                1.dp,
                if (granted) AuraEmerald.copy(alpha = 0.5f) else AuraAmber.copy(alpha = 0.5f),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (granted) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = AuraEmerald,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (granted) AuraEmerald else AuraAmber,
            maxLines = 1
        )
    }
}

@Composable
private fun GeometrySlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = AuraCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AuraCyan,
                activeTrackColor = AuraCyan,
                inactiveTrackColor = ObsidianCardElevated
            )
        )
    }
}
