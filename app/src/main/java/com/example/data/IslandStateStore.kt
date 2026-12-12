package com.example.data

import android.content.Context
import android.os.Debug
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.PrivacyStatus
import com.example.model.RecordingMode
import com.example.system.IslandNotificationListenerService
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
    val flashlightBrightness: Float = 0.8f,
    val flashlightMaxLevel: Int = 1,
    val ringerMode: Int = 2,
    val dndOn: Boolean = false,
    val hotspotOn: Boolean = false,
    val rotationLocked: Boolean = false,
    val adbEnabled: Boolean = false,
    val wirelessAdbEnabled: Boolean = false,
    val batteryLevel: Int = 82,
    val isCharging: Boolean = false,
    val batterySaverOn: Boolean = false
)

interface IslandActionDelegate {
    fun toggleFlashlight()
    fun setFlashlightBrightness(brightness: Float)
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
    private var autoCollapseJob: Job? = null
    private var expandedByAuto: Boolean = false

    init {
        startMemorySampler()
    }

    fun updateSettingsSnapshot(settings: IslandSettings) {
        currentSettings = settings
        // Filter out any activities whose toggle was turned off
        _activities.update { list ->
            list.filter { isActivityAllowed(it, settings) }
        }
        val expandedId = _expandedActivityId.value
        if (expandedId != null) {
            val expandedItem = _activities.value.firstOrNull { it.id == expandedId }
            if (expandedItem == null) {
                autoCollapseJob?.cancel()
                autoCollapseJob = null
                expandedByAuto = false
                _expandedActivityId.value = null
            } else if (expandedByAuto && !settings.isAutoCollapseEnabled(activityTypeOf(expandedItem))) {
                autoCollapseJob?.cancel()
                autoCollapseJob = null
            }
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

        val alreadyPresent = _activities.value.any { it.id == activity.id }
        _activities.update { current ->
            val filtered = current.filterNot { it.id == activity.id }
            (filtered + activity).sortedByDescending { it.priority }
        }
        ensureExpiryLoop()

        val isFreshAlert = !alreadyPresent ||
            activity is IslandActivity.SystemPopupActivity ||
            activity is IslandActivity.NotificationBannerActivity ||
            activity is IslandActivity.BluetoothDeviceActivity ||
            activity is IslandActivity.CaptureCompleteActivity ||
            activity is IslandActivity.AlarmCountdownActivity

        val userHoldingThisItem = _expandedActivityId.value == activity.id && !expandedByAuto
        val canAutoExpandSlot = _expandedActivityId.value == null || expandedByAuto

        if (isExpandable(activity) && currentSettings.autoExpandEnabled && isFreshAlert && !userHoldingThisItem && canAutoExpandSlot) {
            triggerAutoExpand(activity.id)
        }
    }

    fun isExpandable(activity: IslandActivity?): Boolean {
        if (activity == null) return false
        return activityTypeOf(activity).isExpandable
    }

    private fun triggerAutoExpand(activityId: String) {
        autoCollapseJob?.cancel()
        autoCollapseJob = null
        expandedByAuto = true
        _expandedActivityId.value = activityId
        val activity = _activities.value.firstOrNull { it.id == activityId }
        val shouldAutoCollapse = activity == null ||
            currentSettings.isAutoCollapseEnabled(activityTypeOf(activity))
        if (shouldAutoCollapse) {
            val delayMs = currentSettings.autoCollapseSeconds.coerceIn(2, 15) * 1000L
            autoCollapseJob = scope.launch {
                delay(delayMs)
                if (expandedByAuto && _expandedActivityId.value == activityId) {
                    _expandedActivityId.value = null
                    expandedByAuto = false
                }
            }
        }
    }

    fun cancelAutoCollapseOnUserInteraction() {
        if (expandedByAuto) {
            expandedByAuto = false
            autoCollapseJob?.cancel()
            autoCollapseJob = null
        }
    }

    fun removeActivity(id: String) {
        _activities.update { current -> current.filterNot { it.id == id } }
        if (_expandedActivityId.value == id) {
            autoCollapseJob?.cancel()
            autoCollapseJob = null
            expandedByAuto = false
            _expandedActivityId.value = null
        }
    }

    fun clearAllActivities() {
        autoCollapseJob?.cancel()
        autoCollapseJob = null
        expandedByAuto = false
        _activities.value = emptyList()
        _expandedActivityId.value = null
    }

    fun setExpandedActivity(id: String?, byUser: Boolean = true) {
        if (id != null) {
            val target = _activities.value.firstOrNull { it.id == id }
            if (!isExpandable(target)) return
        }
        autoCollapseJob?.cancel()
        autoCollapseJob = null
        if (id == null) {
            expandedByAuto = false
            _expandedActivityId.value = null
        } else if (byUser) {
            expandedByAuto = false
            _expandedActivityId.value = id
        } else {
            triggerAutoExpand(id)
        }
    }

    fun toggleExpanded(defaultId: String?) {
        val current = _expandedActivityId.value
        if (current != null) {
            setExpandedActivity(null, byUser = true)
        } else {
            setExpandedActivity(defaultId, byUser = true)
        }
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

    fun startTimer(durationMs: Long = 5 * 60_000L, label: String = "Timer") {
        if (!currentSettings.isActivityEnabled(ActivityType.TIMER_STOPWATCH)) return
        val now = System.currentTimeMillis()
        pushActivity(
            IslandActivity.TimerActivity(
                label = label,
                totalDurationMs = durationMs,
                endTimeMs = now + durationMs,
                remainingWhenPausedMs = durationMs,
                isPaused = false
            )
        )
    }

    fun toggleTimerPause() {
        val timer = _activities.value.filterIsInstance<IslandActivity.TimerActivity>().firstOrNull() ?: return
        if (timer.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(
                timer.notificationKey,
                if (timer.isPaused) listOf("resume", "start") else listOf("pause")
            )
        }
        val now = System.currentTimeMillis()
        val updated = if (timer.isPaused) {
            timer.copy(isPaused = false, endTimeMs = now + timer.remainingWhenPausedMs)
        } else {
            val rem = (timer.endTimeMs - now).coerceAtLeast(0L)
            timer.copy(isPaused = true, remainingWhenPausedMs = rem)
        }
        pushActivity(updated)
    }

    fun addOneMinuteToTimer() {
        val timer = _activities.value.filterIsInstance<IslandActivity.TimerActivity>().firstOrNull() ?: return
        if (timer.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(timer.notificationKey, listOf("+1", "add"))
        }
        val extra = 60_000L
        val updated = if (timer.isPaused) {
            timer.copy(
                totalDurationMs = timer.totalDurationMs + extra,
                remainingWhenPausedMs = timer.remainingWhenPausedMs + extra
            )
        } else {
            timer.copy(
                totalDurationMs = timer.totalDurationMs + extra,
                endTimeMs = timer.endTimeMs + extra
            )
        }
        pushActivity(updated)
    }

    fun stopTimer() {
        val timer = _activities.value.filterIsInstance<IslandActivity.TimerActivity>().firstOrNull() ?: return
        if (timer.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(timer.notificationKey, listOf("stop", "delete", "reset", "cancel"))
        }
        removeActivity(timer.id)
    }

    fun startStopwatch(label: String = "Stopwatch") {
        if (!currentSettings.isActivityEnabled(ActivityType.TIMER_STOPWATCH)) return
        pushActivity(
            IslandActivity.StopwatchActivity(
                label = label,
                startedAtMs = System.currentTimeMillis(),
                accumulatedMs = 0L,
                isPaused = false
            )
        )
    }

    fun toggleStopwatchPause() {
        val sw = _activities.value.filterIsInstance<IslandActivity.StopwatchActivity>().firstOrNull() ?: return
        if (sw.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(
                sw.notificationKey,
                if (sw.isPaused) listOf("resume", "start") else listOf("pause")
            )
        }
        val now = System.currentTimeMillis()
        val updated = if (sw.isPaused) {
            sw.copy(isPaused = false, startedAtMs = now)
        } else {
            val elapsed = sw.accumulatedMs + (now - sw.startedAtMs).coerceAtLeast(0L)
            sw.copy(isPaused = true, accumulatedMs = elapsed)
        }
        pushActivity(updated)
    }

    fun lapStopwatch() {
        val sw = _activities.value.filterIsInstance<IslandActivity.StopwatchActivity>().firstOrNull() ?: return
        if (sw.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(sw.notificationKey, listOf("lap"))
        }
        val now = System.currentTimeMillis()
        val elapsedMs = if (sw.isPaused) sw.accumulatedMs else sw.accumulatedMs + (now - sw.startedAtMs).coerceAtLeast(0L)
        val totalSec = elapsedMs / 1000L
        val tenths = (elapsedMs % 1000L) / 100L
        val lapNum = sw.lapCount + 1
        val formatted = "Lap $lapNum • %02d:%02d.%d".format(totalSec / 60, totalSec % 60, tenths)
        pushActivity(sw.copy(lapCount = lapNum, lastLapText = formatted))
    }

    fun stopStopwatch() {
        val sw = _activities.value.filterIsInstance<IslandActivity.StopwatchActivity>().firstOrNull() ?: return
        if (sw.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(sw.notificationKey, listOf("stop", "reset", "dismiss"))
        }
        removeActivity(sw.id)
    }

    fun exitNavigation() {
        val nav = _activities.value.filterIsInstance<IslandActivity.NavigationActivity>().firstOrNull() ?: return
        if (nav.notificationKey != null) {
            IslandNotificationListenerService.triggerNamedAction(nav.notificationKey, listOf("exit", "stop", "end"))
        }
        removeActivity(nav.id)
    }

    fun toggleInMemoryMediaPlayback() {
        val media = _activities.value.filterIsInstance<IslandActivity.MediaActivity>().firstOrNull()
        if (media != null && media.packageName.isNotEmpty()) {
            actionDelegate?.mediaPlayPause()
        } else if (media != null) {
            pushActivity(media.copy(isPlaying = !media.isPlaying))
        }
    }

    fun activityTypeOf(activity: IslandActivity): ActivityType {
        return when (activity) {
            is IslandActivity.CallActivity -> ActivityType.CALL_ACTIVITY
            is IslandActivity.MediaActivity -> ActivityType.MEDIA_PLAYER
            is IslandActivity.RecordingActivity -> ActivityType.RECORDING_LIVE
            is IslandActivity.NavigationActivity -> ActivityType.MAPS_NAVIGATION
            is IslandActivity.TimerActivity -> ActivityType.TIMER_STOPWATCH
            is IslandActivity.StopwatchActivity -> ActivityType.TIMER_STOPWATCH
            is IslandActivity.LiveTaskActivity -> ActivityType.LIVE_ACTIVITIES
            is IslandActivity.AlarmCountdownActivity -> ActivityType.ALARM_PRE_ALERT
            is IslandActivity.CaptureCompleteActivity -> ActivityType.SCREENSHOT_CAPTURE
            is IslandActivity.NotificationBannerActivity -> ActivityType.NOTIFICATION_BANNER
            is IslandActivity.BluetoothDeviceActivity -> ActivityType.BLUETOOTH_DEVICE
            is IslandActivity.SystemPopupActivity -> activity.activityType
        }
    }

    fun isActivityAllowed(activity: IslandActivity, settings: IslandSettings): Boolean {
        return settings.isActivityEnabled(activityTypeOf(activity))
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
