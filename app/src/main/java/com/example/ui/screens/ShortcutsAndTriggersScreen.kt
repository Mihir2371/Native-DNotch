package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ActivityType
import com.example.model.LiveTaskCategory
import com.example.model.PrivacyStatus
import com.example.model.RecordingMode
import com.example.ui.MainViewModel
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosPurple
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosYellow
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
                text = "Preview iOS-styled Dynamic Island and Notch activities immediately",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            TriggerSectionCard(title = "Calls, Navigation, Media & Clocks") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerChip("Maps Navigation", IosGreen) { viewModel.triggerMapsNavigation() }
                    TriggerChip("Timer (5m)", IosOrange) { viewModel.triggerTimer(5) }
                    TriggerChip("Stopwatch", IosOrange) { viewModel.triggerStopwatch() }
                    TriggerChip("Triple Split", IosBlue) { viewModel.triggerTripleSplitDemo() }
                    TriggerChip("Incoming Call", IosGreen) { viewModel.triggerIncomingCall() }
                    TriggerChip("Now Playing", IosPink) { viewModel.triggerMediaPlayer() }
                    TriggerChip("Messages Reply", IosBlue) { viewModel.triggerQuickReplyBanner() }
                    TriggerChip("Alarm Alert", IosOrange) { viewModel.triggerAlarmPreAlert() }
                    TriggerChip("AirPods Pro", IosGreen) { viewModel.triggerBluetoothDevice() }
                }
            }
        }

        item {
            TriggerSectionCard(title = "Recording, Captures & Privacy Dots") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerChip("Voice Memo", IosRed) { viewModel.triggerRecording(RecordingMode.VOICE) }
                    TriggerChip("Screen Recording", IosRed) { viewModel.triggerRecording(RecordingMode.SCREEN) }
                    TriggerChip("Screenshot Saved", IosGreen) { viewModel.triggerCaptureComplete(false) }
                    TriggerChip("Recording Saved", IosGreen) { viewModel.triggerCaptureComplete(true) }
                    TriggerChip(
                        label = if (privacyStatus.micActive) "Mic Indicator: On" else "Mic Indicator: Off",
                        accent = IosOrange
                    ) {
                        viewModel.toggleDemoPrivacyDots(!privacyStatus.micActive, privacyStatus.cameraActive)
                    }
                    TriggerChip(
                        label = if (privacyStatus.cameraActive) "Camera Indicator: On" else "Camera Indicator: Off",
                        accent = IosGreen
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
                        TriggerChip(cat.label, IosGreen) { viewModel.triggerLiveTask(cat) }
                    }
                }
            }
        }

        item {
            TriggerSectionCard(title = "Control Center & Power Alerts") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ActivityType.WIFI_STATUS to "Wi-Fi",
                        ActivityType.VPN_STATUS to "VPN",
                        ActivityType.BLUETOOTH_STATUS to "Bluetooth",
                        ActivityType.NFC_STATUS to "NFC",
                        ActivityType.FLASHLIGHT to "Flashlight",
                        ActivityType.ROTATION_LOCK to "Orientation Lock",
                        ActivityType.DEBUGGING_STATUS to "Debugging",
                        ActivityType.RINGER_MODE to "Ringer Mode",
                        ActivityType.DND_STATUS to "Do Not Disturb",
                        ActivityType.HOTSPOT_STATUS to "Personal Hotspot",
                        ActivityType.CHARGING_STATE to "Charging",
                        ActivityType.BATTERY_SAVER to "Low Power Mode",
                        ActivityType.LOW_BATTERY to "Low Battery"
                    ).forEach { (type, label) ->
                        TriggerChip(label, IosYellow) { viewModel.triggerSystemPopup(type) }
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
