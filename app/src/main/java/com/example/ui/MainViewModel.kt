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
import com.example.model.SplitBubbleMode
import com.example.service.IslandAccessibilityService
import com.example.ui.theme.AuraIndigo
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGray
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosPurple
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosYellow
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

    fun setAutoExpandEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoExpandEnabled(enabled) }
    }

    fun setAutoCollapseSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setAutoCollapseSeconds(seconds) }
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

    fun setActivityAutoCollapse(type: ActivityType, enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setActivityAutoCollapse(type, enabled) }
    }

    fun setAllActivitiesAutoCollapse(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAllActivitiesAutoCollapse(enabled) }
    }

    // --- Interactive Live Triggers for Testing & Instant Preview ---

    fun triggerIncomingCall() {
        stateStore.pushActivity(
            IslandActivity.CallActivity(
                callerName = "Maya Lin",
                subtitle = "mobile",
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
            LiveTaskCategory.DELIVERY -> listOf("Arriving in 4 min", "Courier is nearby", 0.78f, "4 min", IosOrange)
            LiveTaskCategory.RIDE -> listOf("Pickup in 3 min", "Silver Sedan • 4X9K", 0.65f, "3 min", IosBlue)
            LiveTaskCategory.DOWNLOAD -> listOf("Downloading", "System_Patch_v4.zip", 0.56f, "56%", IosBlue)
            LiveTaskCategory.UPLOAD -> listOf("Uploading to iCloud", "18 of 24 items", 0.75f, "75%", IosBlue)
            LiveTaskCategory.INSTALL -> listOf("Installing", "Verifying app...", 0.84f, "84%", IosBlue)
            LiveTaskCategory.COPY -> listOf("Copying 142 Items", "DCIM to Archive", 0.62f, "62%", IosPurple)
            LiveTaskCategory.DELETE -> listOf("Deleting Items", "480 MB", 0.48f, "48%", IosRed)
            LiveTaskCategory.MOVE -> listOf("Moving Videos", "Internal to SD Card", 0.70f, "70%", IosPurple)
            LiveTaskCategory.QUICK_SHARE -> listOf("AirDrop", "Sending to Tablet", 0.88f, "88%", IosBlue)
            LiveTaskCategory.TRANSFER -> listOf("Transferring", "1.4 GB of 2.0 GB", 0.70f, "70%", IosGreen)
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
                folderName = "Photos"
            )
        )
    }

    fun triggerAlarmPreAlert() {
        val mins = settings.value.alarmLeadMinutes
        stateStore.pushActivity(
            IslandActivity.AlarmCountdownActivity(
                label = "Alarm",
                triggerTimeMs = System.currentTimeMillis() + mins * 60_000L,
                minutesRemaining = mins,
                formattedTime = "7:00 AM"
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
                title = "Wi-Fi", subtitle = "AuraFiber_5G", isPositive = true, accentColor = IosBlue
            )
            ActivityType.VPN_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_vpn", activityType = type,
                title = "VPN", subtitle = "Connected", isPositive = true, accentColor = IosGreen
            )
            ActivityType.BLUETOOTH_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_bt", activityType = type,
                title = "Bluetooth", subtitle = "On", isPositive = true, accentColor = IosBlue
            )
            ActivityType.NFC_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_nfc", activityType = type,
                title = "NFC", subtitle = "Ready to Scan", isPositive = true, accentColor = IosBlue
            )
            ActivityType.FLASHLIGHT -> {
                val brightness = stateStore.systemState.value.flashlightBrightness.coerceIn(0.15f, 1.0f)
                stateStore.updateSystemState { it.copy(flashlightOn = true, flashlightBrightness = brightness) }
                val pct = (brightness * 100).toInt().coerceIn(1, 100)
                IslandActivity.SystemPopupActivity(
                    id = "popup_flashlight", activityType = type,
                    title = "Flashlight", subtitle = "$pct%", isPositive = true,
                    expiresAtMs = Long.MAX_VALUE, accentColor = IosBlue
                )
            }
            ActivityType.ROTATION_LOCK -> IslandActivity.SystemPopupActivity(
                id = "popup_rotation", activityType = type,
                title = "Portrait Orientation Lock", subtitle = "On", isPositive = true, accentColor = IosRed
            )
            ActivityType.DEBUGGING_STATUS -> IslandActivity.SystemPopupActivity(
                id = "popup_adb", activityType = type,
                title = "Wireless Debugging", subtitle = "On", isPositive = true, accentColor = IosOrange
            )
            ActivityType.CHARGING_STATE -> IslandActivity.SystemPopupActivity(
                id = "popup_charging", activityType = type,
                title = "Charging", subtitle = "84% Charged", isPositive = true, batteryPercent = 84, accentColor = IosGreen
            )
            ActivityType.BATTERY_SAVER -> IslandActivity.SystemPopupActivity(
                id = "popup_battery_saver", activityType = type,
                title = "Low Power Mode", subtitle = "On", isPositive = true, accentColor = IosYellow
            )
            ActivityType.RINGER_MODE -> {
                val nextMode = (stateStore.systemState.value.ringerMode + 2) % 3
                stateStore.updateSystemState { it.copy(ringerMode = nextMode) }
                val (title, accent) = when (nextMode) {
                    2 -> "Silent" to IosRed
                    1 -> "Vibrate" to IosOrange
                    else -> "Ring" to IosGreen
                }
                IslandActivity.SystemPopupActivity(
                    id = "popup_ringer",
                    activityType = type,
                    title = title,
                    subtitle = "On",
                    isPositive = nextMode == 0,
                    stateVariant = nextMode,
                    accentColor = accent
                )
            }
            ActivityType.DND_STATUS -> {
                val nextDnd = !stateStore.systemState.value.dndOn
                stateStore.updateSystemState { it.copy(dndOn = nextDnd) }
                IslandActivity.SystemPopupActivity(
                    id = "popup_dnd",
                    activityType = type,
                    title = "Do Not Disturb",
                    subtitle = if (nextDnd) "On" else "Off",
                    isPositive = nextDnd,
                    accentColor = if (nextDnd) AuraIndigo else IosGray
                )
            }
            ActivityType.HOTSPOT_STATUS -> {
                val nextHotspot = !stateStore.systemState.value.hotspotOn
                stateStore.updateSystemState { it.copy(hotspotOn = nextHotspot) }
                IslandActivity.SystemPopupActivity(
                    id = "popup_hotspot",
                    activityType = type,
                    title = "Personal Hotspot",
                    subtitle = if (nextHotspot) "On" else "Off",
                    isPositive = nextHotspot,
                    expiresAtMs = if (nextHotspot) Long.MAX_VALUE else System.currentTimeMillis() + 3_500L,
                    accentColor = if (nextHotspot) IosGreen else IosGray
                )
            }
            else -> IslandActivity.SystemPopupActivity(
                id = "popup_low_battery", activityType = ActivityType.LOW_BATTERY,
                title = "Low Battery",
                subtitle = "${settings.value.lowBatteryThreshold}% of battery remaining",
                isPositive = false, batteryPercent = settings.value.lowBatteryThreshold, accentColor = IosRed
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
                instruction = "Market St",
                etaText = "12 min • 4.2 km",
                destination = "Downtown Station"
            )
        )
    }

    fun triggerTimer(minutes: Int = 5) {
        stateStore.startTimer(durationMs = minutes * 60_000L, label = "Timer")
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
