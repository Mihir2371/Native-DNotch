package com.example.data

import android.content.Context
import android.os.Debug
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.PrivacyStatus
import com.example.model.RecordingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SystemControlState(
    val wifiOn: Boolean = true,
    val wifiSsid: String = "Connected",
    val vpnOn: Boolean = false,
    val bluetoothOn: Boolean = true,
    val bluetoothDeviceName: String? = null,
    val bluetoothBattery: Int? = null,
    val nfcOn: Boolean = false,
    val flashlightOn: Boolean = false,
    val rotationLocked: Boolean = false,
    val adbEnabled: Boolean = false,
    val wirelessAdbEnabled: Boolean = false,
    val batteryLevel: Int = 82,
    val isCharging: Boolean = false,
    val batterySaverOn: Boolean = false
)

interface IslandActionDelegate {
    fun toggleFlashlight()
    fun toggleWifi()
    fun toggleBluetooth()
    fun toggleRotationLock()
    fun toggleBatterySaver()
    fun openCamera()
    fun mediaPlayPause()
    fun mediaNext()
    fun mediaPrevious()
    fun callAnswer(notificationKey: String?)
    fun callDecline(notificationKey: String?)
    fun callEnd(notificationKey: String?)
    fun callToggleMute(notificationKey: String?)
    fun callToggleSpeaker(notificationKey: String?)
    fun sendQuickReply(notificationKey: String?, replyText: String)
    fun dismissNotification(notificationKey: String?)
}

class IslandStateStore(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _activities = MutableStateFlow<List<IslandActivity>>(emptyList())
    val activities: StateFlow<List<IslandActivity>> = _activities.asStateFlow()

    private val _expandedActivityId = MutableStateFlow<String?>(null)
    val expandedActivityId: StateFlow<String?> = _expandedActivityId.asStateFlow()

    private val _privacyStatus = MutableStateFlow(PrivacyStatus())
    val privacyStatus: StateFlow<PrivacyStatus> = _privacyStatus.asStateFlow()

    private val _systemState = MutableStateFlow(SystemControlState())
    val systemState: StateFlow<SystemControlState> = _systemState.asStateFlow()

    private val _ramUsageMb = MutableStateFlow(28.0f)
    val ramUsageMb: StateFlow<Float> = _ramUsageMb.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private var currentSettings = IslandSettings()
    var actionDelegate: IslandActionDelegate? = null

    private var expiryJob: Job? = null
    private var recordingTickerJob: Job? = null

    init {
        startMemorySampler()
    }

    fun updateSettingsSnapshot(settings: IslandSettings) {
        currentSettings = settings
        // Filter out any activities whose toggle was turned off
        _activities.update { list ->
            list.filter { isActivityAllowed(it, settings) }
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun setPrivacyStatus(transform: (PrivacyStatus) -> PrivacyStatus) {
        if (!currentSettings.isActivityEnabled(ActivityType.PRIVACY_DOTS)) {
            _privacyStatus.value = PrivacyStatus()
            return
        }
        _privacyStatus.update(transform)
    }

    fun updateSystemState(transform: (SystemControlState) -> SystemControlState) {
        _systemState.update(transform)
    }

    fun pushActivity(activity: IslandActivity) {
        if (!isActivityAllowed(activity, currentSettings)) return

        _activities.update { current ->
            val filtered = current.filterNot { it.id == activity.id }
            (filtered + activity).sortedByDescending { it.priority }
        }
        ensureExpiryLoop()
    }

    fun removeActivity(id: String) {
        _activities.update { current -> current.filterNot { it.id == id } }
        if (_expandedActivityId.value == id) {
            _expandedActivityId.value = null
        }
    }

    fun clearAllActivities() {
        _activities.value = emptyList()
        _expandedActivityId.value = null
    }

    fun setExpandedActivity(id: String?) {
        _expandedActivityId.value = id
    }

    fun toggleExpanded(defaultId: String?) {
        val current = _expandedActivityId.value
        _expandedActivityId.value = if (current != null) null else defaultId
    }

    fun startOrUpdateRecording(mode: RecordingMode) {
        if (!currentSettings.isActivityEnabled(ActivityType.RECORDING_LIVE)) return
        val existing = _activities.value.filterIsInstance<IslandActivity.RecordingActivity>().firstOrNull()
        if (existing != null && existing.mode == mode && existing.isRecording) return

        val rec = IslandActivity.RecordingActivity(
            mode = mode,
            isRecording = true,
            isPaused = false,
            startedAtMs = System.currentTimeMillis(),
            accumulatedMs = 0L
        )
        pushActivity(rec)
    }

    fun toggleRecordingPause() {
        val existing = _activities.value.filterIsInstance<IslandActivity.RecordingActivity>().firstOrNull() ?: return
        val now = System.currentTimeMillis()
        val updated = if (existing.isPaused) {
            existing.copy(isPaused = false, startedAtMs = now)
        } else {
            val elapsed = existing.accumulatedMs + (now - existing.startedAtMs).coerceAtLeast(0L)
            existing.copy(isPaused = true, accumulatedMs = elapsed)
        }
        pushActivity(updated)
    }

    fun stopRecording() {
        val existing = _activities.value.filterIsInstance<IslandActivity.RecordingActivity>().firstOrNull() ?: return
        removeActivity(existing.id)
        if (currentSettings.isActivityEnabled(ActivityType.SCREENSHOT_CAPTURE)) {
            val isVideo = existing.mode == RecordingMode.SCREEN
            pushActivity(
                IslandActivity.CaptureCompleteActivity(
                    id = "capture_${System.currentTimeMillis()}",
                    isVideo = isVideo,
                    fileName = if (isVideo) "Screen_Recording.mp4" else "Voice_Memo.m4a",
                    folderName = if (isVideo) "Movies/Screen recordings" else "Recordings"
                )
            )
        }
    }

    fun toggleInMemoryMediaPlayback() {
        val media = _activities.value.filterIsInstance<IslandActivity.MediaActivity>().firstOrNull()
        if (media != null && media.packageName.isNotEmpty()) {
            actionDelegate?.mediaPlayPause()
        } else if (media != null) {
            pushActivity(media.copy(isPlaying = !media.isPlaying))
        }
    }

    fun isActivityAllowed(activity: IslandActivity, settings: IslandSettings): Boolean {
        return when (activity) {
            is IslandActivity.CallActivity -> settings.isActivityEnabled(ActivityType.CALL_ACTIVITY)
            is IslandActivity.MediaActivity -> settings.isActivityEnabled(ActivityType.MEDIA_PLAYER)
            is IslandActivity.RecordingActivity -> settings.isActivityEnabled(ActivityType.RECORDING_LIVE)
            is IslandActivity.LiveTaskActivity -> settings.isActivityEnabled(ActivityType.LIVE_ACTIVITIES)
            is IslandActivity.AlarmCountdownActivity -> settings.isActivityEnabled(ActivityType.ALARM_PRE_ALERT)
            is IslandActivity.CaptureCompleteActivity -> settings.isActivityEnabled(ActivityType.SCREENSHOT_CAPTURE)
            is IslandActivity.NotificationBannerActivity -> settings.isActivityEnabled(ActivityType.NOTIFICATION_BANNER)
            is IslandActivity.BluetoothDeviceActivity -> settings.isActivityEnabled(ActivityType.BLUETOOTH_DEVICE)
            is IslandActivity.SystemPopupActivity -> settings.isActivityEnabled(activity.activityType)
        }
    }

    private fun ensureExpiryLoop() {
        if (expiryJob?.isActive == true) return
        expiryJob = scope.launch {
            while (true) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                var hasTransient = false
                _activities.update { list ->
                    list.filter { item ->
                        val expiresAt = when (item) {
                            is IslandActivity.SystemPopupActivity -> item.expiresAtMs
                            is IslandActivity.BluetoothDeviceActivity -> item.expiresAtMs
                            is IslandActivity.CaptureCompleteActivity -> item.expiresAtMs
                            is IslandActivity.NotificationBannerActivity -> item.expiresAtMs
                            else -> Long.MAX_VALUE
                        }
                        if (expiresAt < Long.MAX_VALUE) hasTransient = true
                        // Keep expanded item visible until collapsed
                        expiresAt > now || _expandedActivityId.value == item.id
                    }
                }
                if (!hasTransient) break
            }
        }
    }

    private fun startMemorySampler() {
        scope.launch {
            while (true) {
                val pssKb = Debug.getPss()
                val mb = if (pssKb > 0) pssKb / 1024f else {
                    val rt = Runtime.getRuntime()
                    (rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)
                }
                _ramUsageMb.value = mb
                delay(4_000L)
            }
        }
    }
}
