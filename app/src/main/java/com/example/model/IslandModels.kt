package com.example.model

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

enum class IslandStyleMode(val displayName: String, val subtitle: String) {
    DYNAMIC_ISLAND(
        displayName = "Dynamic Island",
        subtitle = "Floating iOS pill capsule with detached split bubbles"
    ),
    IPHONE_13_NOTCH(
        displayName = "iPhone 13 Notch",
        subtitle = "Top-flush notch tailored to mask waterdroplet cutouts"
    )
}

enum class SplitBubbleMode(val maxBubbles: Int, val label: String) {
    SINGLE(1, "Single"),
    DUAL(2, "Dual Split"),
    TRIPLE(3, "Triple Split")
}

enum class ActivityCategory(val title: String) {
    CONNECTIVITY("System & Connectivity"),
    POWER("Power & Battery"),
    ALARMS_MEDIA("Alarms, Media & Privacy"),
    LIVE_TASKS("Live Activities & Captures"),
    COMMS("Calls & Quick Reply")
}

enum class ActivityType(
    val label: String,
    val description: String,
    val category: ActivityCategory
) {
    WIFI_STATUS("Wi-Fi Popup", "Show popup when Wi-Fi connects or toggles", ActivityCategory.CONNECTIVITY),
    VPN_STATUS("VPN Tunnel Popup", "Show popup when VPN connects or disconnects", ActivityCategory.CONNECTIVITY),
    BLUETOOTH_STATUS("Bluetooth Toggle", "Show popup when Bluetooth turns on or off", ActivityCategory.CONNECTIVITY),
    BLUETOOTH_DEVICE("Bluetooth Device & Battery", "Connected device name and live battery %", ActivityCategory.CONNECTIVITY),
    NFC_STATUS("NFC Toggle", "Show popup when NFC turns on or off", ActivityCategory.CONNECTIVITY),
    FLASHLIGHT("Flashlight Popup", "Show torch state & quick toggle in island", ActivityCategory.CONNECTIVITY),
    ROTATION_LOCK("Rotation Lock", "Show orientation lock on/off popup", ActivityCategory.CONNECTIVITY),
    DEBUGGING_STATUS("USB & Wireless Debugging", "Alert when ADB or Wireless ADB toggles", ActivityCategory.CONNECTIVITY),
    RINGER_MODE("Ringer Mode", "Popup when switching Ring, Vibrate, or Silent", ActivityCategory.CONNECTIVITY),
    DND_STATUS("Do Not Disturb", "Popup when Do Not Disturb turns on or off", ActivityCategory.CONNECTIVITY),
    HOTSPOT_STATUS("Personal Hotspot", "Stays on island until Hotspot turns off", ActivityCategory.CONNECTIVITY),
    CHARGING_STATE("Charging Connected", "Animated charging & disconnect capsule", ActivityCategory.POWER),
    BATTERY_SAVER("Low Power Mode", "Alert when Low Power Mode turns on or off", ActivityCategory.POWER),
    LOW_BATTERY("Low Battery Threshold", "Alert below custom 5%–20% battery level", ActivityCategory.POWER),
    ALARM_PRE_ALERT("Alarm About to Ring", "Pre-ring countdown (1 min – 2 hr before)", ActivityCategory.ALARMS_MEDIA),
    MEDIA_PLAYER("Now Playing", "Media controls, live waveform & album art", ActivityCategory.ALARMS_MEDIA),
    PRIVACY_DOTS("iOS Privacy Dots", "Mic (orange) & Camera (green) indicators", ActivityCategory.ALARMS_MEDIA),
    LIVE_ACTIVITIES("Live Activities", "Deliveries, rides, downloads, uploads, installs, file ops", ActivityCategory.LIVE_TASKS),
    MAPS_NAVIGATION("Maps Navigation", "Live turn-by-turn directions, distance & ETA", ActivityCategory.LIVE_TASKS),
    RECORDING_LIVE("Screen / Voice Recording", "Live recording timer & pause/stop controls", ActivityCategory.LIVE_TASKS),
    SCREENSHOT_CAPTURE("Screenshot & Recording Done", "Folder watcher popup for new captures", ActivityCategory.LIVE_TASKS),
    TIMER_STOPWATCH("Timer & Stopwatch", "Live countdown timer and stopwatch with lap/pause", ActivityCategory.ALARMS_MEDIA),
    CALL_ACTIVITY("Incoming & Ongoing Calls", "Answer, decline, mute, speaker & timer", ActivityCategory.COMMS),
    NOTIFICATION_BANNER("Notification Quick Reply", "Interactive banner with inline quick reply", ActivityCategory.COMMS);

    val isExpandable: Boolean
        get() = when (this) {
            HOTSPOT_STATUS,
            DND_STATUS,
            RINGER_MODE,
            WIFI_STATUS,
            NFC_STATUS,
            DEBUGGING_STATUS,
            CHARGING_STATE,
            LOW_BATTERY,
            BATTERY_SAVER -> false
            else -> true
        }
}

enum class ManeuverType {
    STRAIGHT,
    TURN_LEFT,
    TURN_RIGHT,
    ROUNDABOUT,
    U_TURN,
    ARRIVED
}

enum class LiveTaskCategory(val label: String) {
    DELIVERY("Delivery"),
    RIDE("Ride"),
    DOWNLOAD("Download"),
    UPLOAD("Upload"),
    INSTALL("Install"),
    COPY("Copy"),
    DELETE("Delete"),
    MOVE("Move"),
    QUICK_SHARE("Quick Share"),
    TRANSFER("Transfer")
}

enum class RecordingMode(val label: String) {
    VOICE("Voice Memo"),
    SCREEN("Screen Recording")
}

data class PrivacyStatus(
    val micActive: Boolean = false,
    val cameraActive: Boolean = false,
    val locationActive: Boolean = false
) {
    val hasAny: Boolean get() = micActive || cameraActive || locationActive
}

sealed interface IslandActivity {
    val id: String
    val priority: Int
    val badgeTitle: String
    val accentColor: Color

    data class CallActivity(
        override val id: String = "call_active",
        val callerName: String,
        val subtitle: String,
        val isIncoming: Boolean,
        val isMuted: Boolean = false,
        val isSpeakerOn: Boolean = false,
        val startedAtMs: Long = System.currentTimeMillis(),
        val notificationKey: String? = null
    ) : IslandActivity {
        override val priority: Int = 100
        override val badgeTitle: String = callerName
        override val accentColor: Color = Color(0xFF30D158)
    }

    data class RecordingActivity(
        override val id: String = "recording_live",
        val mode: RecordingMode,
        val isRecording: Boolean = true,
        val isPaused: Boolean = false,
        val startedAtMs: Long = System.currentTimeMillis(),
        val accumulatedMs: Long = 0L
    ) : IslandActivity {
        override val priority: Int = 90
        override val badgeTitle: String = mode.label
        override val accentColor: Color = Color(0xFFFF453A)
    }

    data class NavigationActivity(
        override val id: String = "maps_nav",
        val maneuver: ManeuverType = ManeuverType.TURN_RIGHT,
        val distanceText: String,
        val instruction: String,
        val etaText: String,
        val destination: String = "",
        val turnIconBitmap: Bitmap? = null,
        val notificationKey: String? = null
    ) : IslandActivity {
        override val priority: Int = 88
        override val badgeTitle: String = instruction
        override val accentColor: Color = Color(0xFF30D158)
    }

    data class NotificationBannerActivity(
        override val id: String,
        val appName: String,
        val sender: String,
        val message: String,
        val canQuickReply: Boolean = true,
        val notificationKey: String? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 12_000L,
        override val accentColor: Color = Color(0xFF0A84FF)
    ) : IslandActivity {
        override val priority: Int = 85
        override val badgeTitle: String = sender
    }

    data class TimerActivity(
        override val id: String = "timer_live",
        val label: String = "Timer",
        val totalDurationMs: Long,
        val endTimeMs: Long,
        val remainingWhenPausedMs: Long = totalDurationMs,
        val isPaused: Boolean = false,
        val notificationKey: String? = null
    ) : IslandActivity {
        override val priority: Int = 82
        override val badgeTitle: String = label
        override val accentColor: Color = Color(0xFFFF9F0A)
    }

    data class StopwatchActivity(
        override val id: String = "stopwatch_live",
        val label: String = "Stopwatch",
        val startedAtMs: Long = System.currentTimeMillis(),
        val accumulatedMs: Long = 0L,
        val isPaused: Boolean = false,
        val lapCount: Int = 0,
        val lastLapText: String? = null,
        val notificationKey: String? = null
    ) : IslandActivity {
        override val priority: Int = 81
        override val badgeTitle: String = label
        override val accentColor: Color = Color(0xFFFF9F0A)
    }

    data class AlarmCountdownActivity(
        override val id: String = "alarm_countdown",
        val label: String,
        val triggerTimeMs: Long,
        val minutesRemaining: Int,
        val formattedTime: String
    ) : IslandActivity {
        override val priority: Int = 80
        override val badgeTitle: String = "Alarm"
        override val accentColor: Color = Color(0xFFFF9F0A)
    }

    data class CaptureCompleteActivity(
        override val id: String,
        val isVideo: Boolean,
        val fileName: String,
        val folderName: String,
        val thumbnail: Bitmap? = null,
        val uriString: String? = null,
        val expiresAtMs: Long = System.currentTimeMillis() + 6_500L
    ) : IslandActivity {
        override val priority: Int = 78
        override val badgeTitle: String = if (isVideo) "Screen Recording" else "Screenshot"
        override val accentColor: Color = Color(0xFF30D158)
    }

    data class SystemPopupActivity(
        override val id: String,
        val activityType: ActivityType,
        val title: String,
        val subtitle: String,
        val isPositive: Boolean = true,
        val batteryPercent: Int? = null,
        val stateVariant: Int = 0,
        val expiresAtMs: Long = System.currentTimeMillis() + 4_500L,
        override val accentColor: Color = Color(0xFF0A84FF)
    ) : IslandActivity {
        override val priority: Int = 75
        override val badgeTitle: String = title
    }

    data class BluetoothDeviceActivity(
        override val id: String = "bt_device",
        val deviceName: String,
        val batteryPercent: Int?,
        val isConnected: Boolean,
        val expiresAtMs: Long = System.currentTimeMillis() + 6_000L
    ) : IslandActivity {
        override val priority: Int = 72
        override val badgeTitle: String = deviceName
        override val accentColor: Color = Color(0xFF30D158)
    }

    data class LiveTaskActivity(
        override val id: String,
        val category: LiveTaskCategory,
        val title: String,
        val subtitle: String,
        val progress: Float, // 0f..1f
        val isIndeterminate: Boolean = false,
        val etaText: String = "",
        val packageName: String = "",
        override val accentColor: Color = Color(0xFF30D158)
    ) : IslandActivity {
        override val priority: Int = 60
        override val badgeTitle: String = title
    }

    data class MediaActivity(
        override val id: String = "media_player",
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val progress: Float = 0.35f,
        val artwork: Bitmap? = null,
        val packageName: String = "",
        override val accentColor: Color = Color(0xFFFF375F)
    ) : IslandActivity {
        override val priority: Int = 50
        override val badgeTitle: String = title
    }
}
