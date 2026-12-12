package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NotchAuraApp
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.IslandStyleMode
import com.example.model.LiveTaskCategory
import com.example.model.RecordingMode
import com.example.model.ShortcutAction
import com.example.model.SplitBubbleMode
import com.example.service.IslandAccessibilityService
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraRed
import com.example.ui.theme.AuraViolet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NotchAuraApp
    val settingsRepository = app.settingsRepository
    val stateStore = app.islandStateStore
    val hardwareController = app.hardwareController

    val settings: StateFlow<IslandSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IslandSettings())

    val activities = stateStore.activities
    val expandedActivityId = stateStore.expandedActivityId
    val privacyStatus = stateStore.privacyStatus
    val systemState = stateStore.systemState
    val ramUsageMb = stateStore.ramUsageMb
    val overlayRunning = stateStore.overlayRunning
    val listenerConnected = stateStore.listenerConnected

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setIslandEnabled(enabled)
        }
    }

    fun startOverlayIfPermitted(): Boolean {
        if (IslandAccessibilityService.isEnabledInSettings(app)) {
            viewModelScope.launch { settingsRepository.setIslandEnabled(true) }
            return true
        }
        return false
    }

    fun setStyleMode(mode: IslandStyleMode) {
        viewModelScope.launch { settingsRepository.setStyleMode(mode) }
    }

    fun setSplitBubbleMode(mode: SplitBubbleMode) {
        viewModelScope.launch { settingsRepository.setSplitBubbleMode(mode) }
    }

    fun updateGeometry(
        widthScale: Float? = null,
        heightDp: Float? = null,
        offsetXdp: Float? = null,
        offsetYdp: Float? = null,
        cornerRadiusDp: Float? = null
    ) {
        viewModelScope.launch {
            settingsRepository.updateGeometry(widthScale, heightDp, offsetXdp, offsetYdp, cornerRadiusDp)
        }
    }

    fun resetGeometry() {
        viewModelScope.launch {
            val isNotch = settings.value.styleMode == IslandStyleMode.IPHONE_13_NOTCH
            settingsRepository.updateGeometry(
                widthScale = 1.0f,
                heightDp = 34f,
                offsetXdp = 0f,
                offsetYdp = if (isNotch) 0f else 8f,
                cornerRadiusDp = 24f
            )
        }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticEnabled(enabled) }
    }

    fun setAlarmLeadMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepository.setAlarmLeadMinutes(minutes) }
    }

    fun setLowBatteryThreshold(percent: Int) {
        viewModelScope.launch { settingsRepository.setLowBatteryThreshold(percent) }
    }

    fun persistScreenshotFolderUri(uri: Uri?) {
        if (uri != null) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        viewModelScope.launch { settingsRepository.setScreenshotFolderUri(uri?.toString()) }
    }

    fun setActivityEnabled(type: ActivityType, enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setActivityEnabled(type, enabled) }
    }

    fun setAllActivitiesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAllActivitiesEnabled(enabled) }
    }

    fun toggleShortcut(action: ShortcutAction) {
        viewModelScope.launch { settingsRepository.toggleShortcut(action) }
    }

    // --- Interactive Live Triggers for Testing & Instant Preview ---

    fun triggerIncomingCall() {
        stateStore.pushActivity(
            IslandActivity.CallActivity(
                callerName = "Maya Lin",
                subtitle = "Mobile • Incoming Call",
                isIncoming = true
            )
        )
    }

    fun triggerMediaPlayer() {
        stateStore.pushActivity(
            IslandActivity.MediaActivity(
                title = "Midnight Horizon",
                artist = "Aura Waves",
                isPlaying = true,
                progress = 0.42f
            )
        )
    }

    fun triggerQuickReplyBanner() {
        stateStore.pushActivity(
            IslandActivity.NotificationBannerActivity(
                id = "demo_msg_${System.currentTimeMillis()}",
                appName = "Messages",
                sender = "Alex Rivera",
                message = "Hey! Are we still on for 7:30 tonight?",
                canQuickReply = true,
                notificationKey = null
            )
        )
        stateStore.setExpandedActivity(stateStore.activities.value.firstOrNull()?.id)
    }

    fun triggerLiveTask(category: LiveTaskCategory) {
        val (title, sub, prog, eta, color) = when (category) {
            LiveTaskCategory.DELIVERY -> listOf("Order Arriving", "Courier 0.4 mi away", 0.78f, "4 min", AuraAmber)
            LiveTaskCategory.RIDE -> listOf("Driver En Route", "Silver Sedan • 4X9K", 0.65f, "3 min", AuraAmber)
            LiveTaskCategory.DOWNLOAD -> listOf("Downloading Update", "System_Patch_v4.zip", 0.56f, "56%", AuraCyan)
            LiveTaskCategory.UPLOAD -> listOf("Uploading Backup", "18 / 24 photos synced", 0.75f, "75%", AuraEmerald)
            LiveTaskCategory.INSTALL -> listOf("Installing App", "Verifying package...", 0.84f, "84%", AuraCyan)
            LiveTaskCategory.COPY -> listOf("Copying 142 Files", "DCIM -> Archive", 0.62f, "62%", AuraViolet)
            LiveTaskCategory.DELETE -> listOf("Deleting Cache", "Cleaning 480 MB", 0.48f, "48%", AuraCoral)
            LiveTaskCategory.MOVE -> listOf("Moving Videos", "Internal -> SD Card", 0.70f, "70%", AuraViolet)
            LiveTaskCategory.QUICK_SHARE -> listOf("Quick Share", "Sending to Pixel Tablet", 0.88f, "88%", AuraEmerald)
            LiveTaskCategory.TRANSFER -> listOf("USB Transfer", "1.4 GB / 2.0 GB", 0.70f, "70%", AuraEmerald)
        }
        stateStore.pushActivity(
            IslandActivity.LiveTaskActivity(
                id = "live_demo_${category.name}",
                category = category,
                title = title as String,
                subtitle = sub as String,
                progress = prog as Float,
                etaText = eta as String,
                accentColor = color as androidx.compose.ui.graphics.Color
            )
        )
    }

    fun triggerRecording(mode: RecordingMode) {
        stateStore.startOrUpdateRecording(mode)
    }

    fun triggerCaptureComplete(isVideo: Boolean) {
        stateStore.pushActivity(
            IslandActivity.CaptureCompleteActivity(
                id = "capture_demo_${System.currentTimeMillis()}",
                isVideo = isVideo,
                fileName = if (isVideo) "Screen_20261212.mp4" else "Screenshot_20261212.png",
                folderName = if (isVideo) "Movies/Screen recordings" else "Pictures/Screenshots"
            )
        )
    }

    fun triggerAlarmPreAlert() {
        val mins = settings.value.alarmLeadMinutes
        stateStore.pushActivity(
            IslandActivity.AlarmCountdownActivity(
                label = "Morning Alarm",
                triggerTimeMs = System.currentTimeMillis() + mins * 60_000L,
                minutesRemaining = mins,
                formattedTime = "07:00 AM"
            )
        )
    }

    fun triggerBluetoothDevice() {
        stateStore.pushActivity(
            IslandActivity.BluetoothDeviceActivity(
                deviceName = "AirPods Pro",
                batteryPercent = 86,
                isConnected = true
            )
        )
    }

    fun triggerSystemPopup(type: ActivityType) {
        val popup = when (type) {
            ActivityType.WIFI_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_wifi", activityType = type,
                title = "Wi-Fi Connected", subtitle = "AuraFiber_5G", isPositive = true, accentColor = AuraCyan
            )
            ActivityType.VPN_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_vpn", activityType = type,
                title = "VPN Connected", subtitle = "WireGuard Tunnel Active", isPositive = true, accentColor = AuraEmerald
            )
            ActivityType.BLUETOOTH_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_bt", activityType = type,
                title = "Bluetooth On", subtitle = "Discoverable & ready", isPositive = true, accentColor = AuraCyan
            )
            ActivityType.NFC_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_nfc", activityType = type,
                title = "NFC Enabled", subtitle = "Tap-to-pay ready", isPositive = true, accentColor = AuraViolet
            )
            ActivityType.FLASHLIGHT -> IslandActivity.SystemPopupActivity(
                id = "popup_flashlight", activityType = type,
                title = "Flashlight On", subtitle = "Rear LED active", isPositive = true, accentColor = AuraAmber
            )
            ActivityType.ROTATION_LOCK -> IslandActivity.SystemPopupActivity(
                id = "popup_rotation", activityType = type,
                title = "Rotation Locked", subtitle = "Portrait locked", isPositive = true, accentColor = AuraCyan
            )
            ActivityType.DEBUGGING_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_adb", activityType = type,
                title = "Wireless Debugging On", subtitle = "ADB port 5555 active", isPositive = true, accentColor = AuraAmber
            )
            ActivityType.CHARGING_STATE -> IslandActivity.SystemPopupActivity(
                id = "popup_charging", activityType = type,
                title = "Charging Connected", subtitle = "84% • Rapid Charge", isPositive = true, batteryPercent = 84, accentColor = AuraEmerald
            )
            ActivityType.BATTERY_SAVER -> IslandActivity.SystemPopupActivity(
                id = "popup_battery_saver", activityType = type,
                title = "Battery Saver On", subtitle = "Efficiency mode enabled", isPositive = true, accentColor = AuraAmber
            )
            else -> IslandActivity.SystemPopupActivity(
                id = "popup_low_battery", activityType = ActivityType.LOW_BATTERY,
                title = "Low Battery • ${settings.value.lowBatteryThreshold}%",
                subtitle = "Reached ${settings.value.lowBatteryThreshold}% alert threshold",
                isPositive = false, batteryPercent = settings.value.lowBatteryThreshold, accentColor = AuraRed
            )
        }
        stateStore.pushActivity(popup)
    }

    fun toggleDemoPrivacyDots(mic: Boolean, camera: Boolean) {
        stateStore.setPrivacyStatus { it.copy(micActive = mic, cameraActive = camera) }
    }

    fun triggerMapsNavigation() {
        stateStore.pushActivity(
            IslandActivity.NavigationActivity(
                maneuver = com.example.model.ManeuverType.TURN_RIGHT,
                distanceText = "250 m",
                instruction = "Turn right onto Market St",
                etaText = "12 min • 4.2 km",
                destination = "Downtown Station"
            )
        )
    }

    fun triggerTimer(minutes: Int = 5) {
        stateStore.startTimer(durationMs = minutes * 60_000L, label = "${minutes}m Timer")
    }

    fun triggerStopwatch() {
        stateStore.startStopwatch(label = "Stopwatch")
    }

    fun triggerTripleSplitDemo() {
        triggerMediaPlayer()
        triggerLiveTask(LiveTaskCategory.DELIVERY)
        triggerRecording(RecordingMode.VOICE)
        stateStore.setExpandedActivity(null)
    }
}
