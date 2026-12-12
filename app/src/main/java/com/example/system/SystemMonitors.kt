package com.example.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.IslandStateStore
import com.example.data.SettingsRepository
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.ui.theme.AuraIndigo
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGray
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosYellow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SystemMonitors(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val stateStore: IslandStateStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val screenshotWatcher = ScreenshotFolderWatcher(context, stateStore, scope)

    private var currentSettings = IslandSettings()
    private var started = false
    private var lowBatteryAlertedForCurrentDrop = false
    private var initialNetworkSyncDone = false
    private var lastWifiConnected: Boolean? = null
    private var lastVpnConnected: Boolean? = null
    private var lastRingerMode: Int? = null
    private var lastDndOn: Boolean? = null
    private var lastHotspotOn: Boolean? = null
    private var alarmCheckJob: Job? = null

    private val connectivityManager by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }
    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val notificationManager by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = evaluateNetworks()
        override fun onLost(network: Network) = evaluateNetworks()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = evaluateNetworks()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        private var firstEvent = true
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            val prev = stateStore.systemState.value.flashlightOn
            stateStore.updateSystemState { it.copy(flashlightOn = enabled) }
            if (firstEvent) {
                firstEvent = false
                return
            }
            if (prev != enabled) {
                val pct = (stateStore.systemState.value.flashlightBrightness * 100).toInt().coerceIn(1, 100)
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "popup_flashlight",
                        activityType = ActivityType.FLASHLIGHT,
                        title = "Flashlight",
                        subtitle = if (enabled) "$pct%" else "Off",
                        isPositive = enabled,
                        expiresAtMs = if (enabled) Long.MAX_VALUE else System.currentTimeMillis() + 3_500L,
                        accentColor = IosBlue
                    )
                )
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            val max = stateStore.systemState.value.flashlightMaxLevel.coerceAtLeast(1)
            val fraction = (newStrengthLevel.toFloat() / max.toFloat()).coerceIn(0.05f, 1.0f)
            stateStore.updateSystemState { it.copy(flashlightOn = true, flashlightBrightness = fraction) }
        }
    }

    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
        private val busyCameras = HashSet<String>()
        override fun onCameraAvailable(cameraId: String) {
            busyCameras.remove(cameraId)
            stateStore.setPrivacyStatus { it.copy(cameraActive = busyCameras.isNotEmpty()) }
        }

        override fun onCameraUnavailable(cameraId: String) {
            busyCameras.add(cameraId)
            stateStore.setPrivacyStatus { it.copy(cameraActive = busyCameras.isNotEmpty()) }
        }
    }

    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            val active = !configs.isNullOrEmpty()
            stateStore.setPrivacyStatus { it.copy(micActive = active) }
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    stateStore.updateSystemState { it.copy(isCharging = true) }
                    lowBatteryAlertedForCurrentDrop = false
                    val pct = stateStore.systemState.value.batteryLevel
                    stateStore.pushActivity(
                        IslandActivity.SystemPopupActivity(
                            id = "popup_charging",
                            activityType = ActivityType.CHARGING_STATE,
                            title = "Charging",
                            subtitle = "$pct% Charged",
                            isPositive = true,
                            batteryPercent = pct,
                            accentColor = IosGreen
                        )
                    )
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    stateStore.updateSystemState { it.copy(isCharging = false) }
                    val pct = stateStore.systemState.value.batteryLevel
                    stateStore.pushActivity(
                        IslandActivity.SystemPopupActivity(
                            id = "popup_charging",
                            activityType = ActivityType.CHARGING_STATE,
                            title = "Not Charging",
                            subtitle = "$pct% Remaining",
                            isPositive = false,
                            batteryPercent = pct,
                            accentColor = IosOrange
                        )
                    )
                }
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val saver = pm?.isPowerSaveMode == true
                    stateStore.updateSystemState { it.copy(batterySaverOn = saver) }
                    stateStore.pushActivity(
                        IslandActivity.SystemPopupActivity(
                            id = "popup_battery_saver",
                            activityType = ActivityType.BATTERY_SAVER,
                            title = "Low Power Mode",
                            subtitle = if (saver) "On" else "Off",
                            isPositive = saver,
                            accentColor = if (saver) IosYellow else IosGreen
                        )
                    )
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_ON || state == BluetoothAdapter.STATE_OFF) {
                        val isOn = state == BluetoothAdapter.STATE_ON
                        stateStore.updateSystemState { it.copy(bluetoothOn = isOn) }
                        stateStore.pushActivity(
                            IslandActivity.SystemPopupActivity(
                                id = "popup_bt",
                                activityType = ActivityType.BLUETOOTH_STATUS,
                                title = "Bluetooth",
                                subtitle = if (isOn) "On" else "Off",
                                isPositive = isOn,
                                accentColor = IosBlue
                            )
                        )
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED,
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" -> handleBluetoothDevice(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothDevice(intent, connected = false)
                NfcAdapter.ACTION_ADAPTER_STATE_CHANGED -> {
                    val nfcState = intent.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE, NfcAdapter.STATE_OFF)
                    if (nfcState == NfcAdapter.STATE_ON || nfcState == NfcAdapter.STATE_OFF) {
                        val isOn = nfcState == NfcAdapter.STATE_ON
                        stateStore.updateSystemState { it.copy(nfcOn = isOn) }
                        stateStore.pushActivity(
                            IslandActivity.SystemPopupActivity(
                                id = "popup_nfc",
                                activityType = ActivityType.NFC_STATUS,
                                title = "NFC",
                                subtitle = if (isOn) "Ready to Scan" else "Off",
                                isPositive = isOn,
                                accentColor = IosBlue
                            )
                        )
                    }
                }
                AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> evaluateNextAlarm()
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val mode = intent.getIntExtra(
                        AudioManager.EXTRA_RINGER_MODE,
                        audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
                    )
                    if (lastRingerMode != mode) {
                        lastRingerMode = mode
                        stateStore.updateSystemState { it.copy(ringerMode = mode) }
                        val (title, subtitle, accent) = when (mode) {
                            AudioManager.RINGER_MODE_SILENT -> Triple("Silent", "On", IosRed)
                            AudioManager.RINGER_MODE_VIBRATE -> Triple("Vibrate", "On", IosOrange)
                            else -> Triple("Ring", "On", IosGreen)
                        }
                        val variant = when (mode) {
                            AudioManager.RINGER_MODE_SILENT -> 2
                            AudioManager.RINGER_MODE_VIBRATE -> 1
                            else -> 0
                        }
                        stateStore.pushActivity(
                            IslandActivity.SystemPopupActivity(
                                id = "popup_ringer",
                                activityType = ActivityType.RINGER_MODE,
                                title = title,
                                subtitle = subtitle,
                                isPositive = mode == AudioManager.RINGER_MODE_NORMAL,
                                stateVariant = variant,
                                accentColor = accent
                            )
                        )
                    }
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val filter = notificationManager?.currentInterruptionFilter
                        ?: NotificationManager.INTERRUPTION_FILTER_ALL
                    val dndOn = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                        filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
                    if (lastDndOn != dndOn) {
                        lastDndOn = dndOn
                        stateStore.updateSystemState { it.copy(dndOn = dndOn) }
                        stateStore.pushActivity(
                            IslandActivity.SystemPopupActivity(
                                id = "popup_dnd",
                                activityType = ActivityType.DND_STATUS,
                                title = "Do Not Disturb",
                                subtitle = if (dndOn) "On" else "Off",
                                isPositive = dndOn,
                                accentColor = if (dndOn) AuraIndigo else IosGray
                            )
                        )
                    }
                }
                "android.net.wifi.WIFI_AP_STATE_CHANGED" -> {
                    when (intent.getIntExtra("wifi_state", -1)) {
                        13 -> handleHotspotStateChanged(true)
                        11 -> handleHotspotStateChanged(false)
                    }
                }
            }
        }
    }

    private val rotationObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            val autoRotate = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
            }.getOrDefault(1)
            val locked = autoRotate == 0
            if (locked != stateStore.systemState.value.rotationLocked) {
                stateStore.updateSystemState { it.copy(rotationLocked = locked) }
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "popup_rotation",
                        activityType = ActivityType.ROTATION_LOCK,
                        title = "Portrait Orientation Lock",
                        subtitle = if (locked) "On" else "Off",
                        isPositive = locked,
                        accentColor = IosRed
                    )
                )
            }
        }
    }

    private val debuggingObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            val usbAdb = runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
            }.getOrDefault(false)
            val wifiAdb = runCatching {
                Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", 0) == 1
            }.getOrDefault(false)

            val prev = stateStore.systemState.value
            if (usbAdb != prev.adbEnabled || wifiAdb != prev.wirelessAdbEnabled) {
                stateStore.updateSystemState { it.copy(adbEnabled = usbAdb, wirelessAdbEnabled = wifiAdb) }
                val modeText = when {
                    usbAdb && wifiAdb -> "USB & Wireless Debugging"
                    wifiAdb -> "Wireless Debugging"
                    usbAdb -> "USB Debugging"
                    else -> "Debugging"
                }
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "popup_adb",
                        activityType = ActivityType.DEBUGGING_STATUS,
                        title = modeText,
                        subtitle = if (usbAdb || wifiAdb) "On" else "Off",
                        isPositive = usbAdb || wifiAdb,
                        accentColor = if (usbAdb || wifiAdb) IosOrange else IosBlue
                    )
                )
            }
        }
    }

    fun start() {
        if (started) return
        started = true

        scope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                currentSettings = settings
                stateStore.updateSettingsSnapshot(settings)
                screenshotWatcher.updateSettings(settings)
                evaluateNextAlarm()
            }
        }

        syncInitialHardwareSnapshot()
        registerCallbacksAndReceivers()
        screenshotWatcher.start()
        startAlarmTicker()
    }

    private fun syncInitialHardwareSnapshot() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 } ?: 82
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val saver = pm?.isPowerSaveMode == true
        val autoRotate = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
        }.getOrDefault(1)
        val usbAdb = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val nfcOn = runCatching { NfcAdapter.getDefaultAdapter(context)?.isEnabled == true }.getOrDefault(false)
        val initialRinger = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        val initialFilter = notificationManager?.currentInterruptionFilter
            ?: NotificationManager.INTERRUPTION_FILTER_ALL
        val initialDnd = initialFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            initialFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        val initialHotspot = isHotspotActive()

        lastRingerMode = initialRinger
        lastDndOn = initialDnd
        lastHotspotOn = initialHotspot

        stateStore.updateSystemState {
            it.copy(
                batteryLevel = pct,
                batterySaverOn = saver,
                rotationLocked = autoRotate == 0,
                adbEnabled = usbAdb,
                nfcOn = nfcOn,
                ringerMode = initialRinger,
                dndOn = initialDnd,
                hotspotOn = initialHotspot
            )
        }
        if (initialHotspot) {
            stateStore.pushActivity(
                IslandActivity.SystemPopupActivity(
                    id = "popup_hotspot",
                    activityType = ActivityType.HOTSPOT_STATUS,
                    title = "Personal Hotspot",
                    subtitle = "On",
                    isPositive = true,
                    expiresAtMs = Long.MAX_VALUE,
                    accentColor = IosGreen
                )
            )
        }
        evaluateNetworks()
    }

    private fun registerCallbacksAndReceivers() {
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
                .build()
            connectivityManager?.registerNetworkCallback(req, networkCallback)
        }

        runCatching { cameraManager?.registerTorchCallback(torchCallback, mainHandler) }
        runCatching { cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, mainHandler) }
        runCatching { audioManager?.registerAudioRecordingCallback(audioRecordingCallback, mainHandler) }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
        }
        ContextCompat.registerReceiver(context, systemReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                rotationObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ADB_ENABLED),
                false,
                debuggingObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor("adb_wifi_enabled"),
                false,
                debuggingObserver
            )
        }
    }

    private fun evaluateNetworks() {
        val cm = connectivityManager ?: return
        @Suppress("DEPRECATION")
        val networks = cm.allNetworks
        var wifi = false
        var vpn = false
        for (net in networks) {
            val caps = cm.getNetworkCapabilities(net) ?: continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) wifi = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) vpn = true
        }

        val ssid = if (wifi) readWifiSsid() else "Disconnected"
        stateStore.updateSystemState { it.copy(wifiOn = wifi, wifiSsid = ssid, vpnOn = vpn) }

        if (!initialNetworkSyncDone) {
            initialNetworkSyncDone = true
            lastWifiConnected = wifi
            lastVpnConnected = vpn
            return
        }

        if (lastWifiConnected != wifi) {
            lastWifiConnected = wifi
            stateStore.pushActivity(
                IslandActivity.SystemPopupActivity(
                    id = "popup_wifi",
                    activityType = ActivityType.WIFI_STATUS,
                    title = "Wi-Fi",
                    subtitle = if (wifi) ssid else "Not Connected",
                    isPositive = wifi,
                    accentColor = IosBlue
                )
            )
        }

        if (lastVpnConnected != vpn) {
            lastVpnConnected = vpn
            stateStore.pushActivity(
                IslandActivity.SystemPopupActivity(
                    id = "popup_vpn",
                    activityType = ActivityType.VPN_STATUS,
                    title = "VPN",
                    subtitle = if (vpn) "Connected" else "Disconnected",
                    isPositive = vpn,
                    accentColor = if (vpn) IosGreen else IosOrange
                )
            )
        }

        handleHotspotStateChanged(isHotspotActive())
    }

    private fun handleHotspotStateChanged(enabled: Boolean) {
        if (lastHotspotOn == enabled) return
        lastHotspotOn = enabled
        stateStore.updateSystemState { it.copy(hotspotOn = enabled) }
        stateStore.pushActivity(
            IslandActivity.SystemPopupActivity(
                id = "popup_hotspot",
                activityType = ActivityType.HOTSPOT_STATUS,
                title = "Personal Hotspot",
                subtitle = if (enabled) "On" else "Off",
                isPositive = enabled,
                expiresAtMs = if (enabled) Long.MAX_VALUE else System.currentTimeMillis() + 3_500L,
                accentColor = if (enabled) IosGreen else IosGray
            )
        )
    }

    private fun isHotspotActive(): Boolean {
        val wmEnabled = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return@runCatching false
            val isApMethod = wm.javaClass.getDeclaredMethod("isWifiApEnabled").apply { isAccessible = true }
            isApMethod.invoke(wm) as? Boolean ?: false
        }.getOrDefault(false)
        if (wmEnabled) return true

        return runCatching {
            val cm = connectivityManager ?: return@runCatching false
            @Suppress("DEPRECATION")
            for (net in cm.allNetworks) {
                val ifName = cm.getLinkProperties(net)?.interfaceName?.lowercase(Locale.ROOT) ?: continue
                if (ifName.startsWith("ap") || ifName.startsWith("swlan") ||
                    ifName.startsWith("softap") || ifName == "wlan1" || ifName.startsWith("rndis")
                ) {
                    return@runCatching true
                }
            }
            false
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun readWifiSsid(): String {
        return runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val raw = wm?.connectionInfo?.ssid?.replace("\"", "")
            if (raw.isNullOrBlank() || raw == "<unknown ssid>") "Connected" else raw
        }.getOrDefault("Connected")
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        if (level < 0) return
        val pct = (level * 100) / scale

        stateStore.updateSystemState { it.copy(batteryLevel = pct, isCharging = charging) }

        if (charging) {
            lowBatteryAlertedForCurrentDrop = false
        } else if (pct <= currentSettings.lowBatteryThreshold && !lowBatteryAlertedForCurrentDrop) {
            lowBatteryAlertedForCurrentDrop = true
            stateStore.pushActivity(
                IslandActivity.SystemPopupActivity(
                    id = "popup_low_battery",
                    activityType = ActivityType.LOW_BATTERY,
                    title = "Low Battery",
                    subtitle = "$pct% of battery remaining",
                    isPositive = false,
                    batteryPercent = pct,
                    accentColor = IosRed
                )
            )
        }
    }

    private fun handleBluetoothDevice(intent: Intent, connected: Boolean) {
        val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return

        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        @Suppress("MissingPermission")
        val name = runCatching { device.name }.getOrNull() ?: "Bluetooth Audio"
        val battery = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
            .takeIf { it in 0..100 }

        stateStore.updateSystemState {
            it.copy(
                bluetoothDeviceName = if (connected) name else null,
                bluetoothBattery = if (connected) battery else null
            )
        }

        stateStore.pushActivity(
            IslandActivity.BluetoothDeviceActivity(
                deviceName = name,
                batteryPercent = battery,
                isConnected = connected
            )
        )
    }

    private fun startAlarmTicker() {
        alarmCheckJob?.cancel()
        alarmCheckJob = scope.launch {
            while (true) {
                evaluateNextAlarm()
                delay(30_000L)
            }
        }
    }

    fun evaluateNextAlarm() {
        if (!currentSettings.isActivityEnabled(ActivityType.ALARM_PRE_ALERT)) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val next = am.nextAlarmClock ?: return
        val triggerMs = next.triggerTime
        val diffMs = triggerMs - System.currentTimeMillis()
        val leadMs = currentSettings.alarmLeadMinutes * 60_000L

        if (diffMs in 1_000L..leadMs) {
            val mins = ((diffMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            val fmt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(triggerMs))
            stateStore.pushActivity(
                IslandActivity.AlarmCountdownActivity(
                    label = "Alarm",
                    triggerTimeMs = triggerMs,
                    minutesRemaining = mins,
                    formattedTime = fmt
                )
            )
        }
    }
}
