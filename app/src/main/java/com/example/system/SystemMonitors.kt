package com.example.system

import android.Manifest
import android.app.AlarmManager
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
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraRed
import com.example.ui.theme.AuraViolet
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
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "popup_flashlight",
                        activityType = ActivityType.FLASHLIGHT,
                        title = if (enabled) "Flashlight On" else "Flashlight Off",
                        subtitle = if (enabled) "Rear LED torch active" else "Torch turned off",
                        isPositive = enabled,
                        accentColor = if (enabled) AuraAmber else AuraCyan
                    )
                )
            }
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
                    stateStore.pushActivity(
                        IslandActivity.SystemPopupActivity(
                            id = "popup_charging",
                            activityType = ActivityType.CHARGING_STATE,
                            title = "Charging Connected",
                            subtitle = "${stateStore.systemState.value.batteryLevel}% • Fast Charging",
                            isPositive = true,
                            batteryPercent = stateStore.systemState.value.batteryLevel,
                            accentColor = AuraEmerald
                        )
                    )
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    stateStore.updateSystemState { it.copy(isCharging = false) }
                    stateStore.pushActivity(
                        IslandActivity.SystemPopupActivity(
                            id = "popup_charging",
                            activityType = ActivityType.CHARGING_STATE,
                            title = "Charger Unplugged",
                            subtitle = "${stateStore.systemState.value.batteryLevel}% Remaining",
                            isPositive = false,
                            batteryPercent = stateStore.systemState.value.batteryLevel,
                            accentColor = AuraAmber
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
                            title = if (saver) "Battery Saver On" else "Battery Saver Off",
                            subtitle = if (saver) "Background efficiency enabled" else "Full performance restored",
                            isPositive = saver,
                            accentColor = if (saver) AuraAmber else AuraEmerald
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
                                title = if (isOn) "Bluetooth On" else "Bluetooth Off",
                                subtitle = if (isOn) "Ready to pair audio & wearables" else "Wireless radio disabled",
                                isPositive = isOn,
                                accentColor = AuraCyan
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
                                title = if (isOn) "NFC Enabled" else "NFC Off",
                                subtitle = if (isOn) "Contactless & tap-to-pay ready" else "NFC antenna disabled",
                                isPositive = isOn,
                                accentColor = AuraViolet
                            )
                        )
                    }
                }
                AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> evaluateNextAlarm()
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
                        title = if (locked) "Rotation Locked" else "Rotation Unlocked",
                        subtitle = if (locked) "Portrait orientation fixed" else "Auto-rotate active",
                        isPositive = locked,
                        accentColor = AuraCyan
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
                    usbAdb && wifiAdb -> "USB & Wireless Debugging On"
                    wifiAdb -> "Wireless Debugging On"
                    usbAdb -> "USB Debugging On"
                    else -> "Debugging Disabled"
                }
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "popup_adb",
                        activityType = ActivityType.DEBUGGING_STATUS,
                        title = modeText,
                        subtitle = if (usbAdb || wifiAdb) "Developer ADB bridge active" else "ADB bridge closed",
                        isPositive = usbAdb || wifiAdb,
                        accentColor = if (usbAdb || wifiAdb) AuraAmber else AuraCyan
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

        stateStore.updateSystemState {
            it.copy(
                batteryLevel = pct,
                batterySaverOn = saver,
                rotationLocked = autoRotate == 0,
                adbEnabled = usbAdb,
                nfcOn = nfcOn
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
                    title = if (wifi) "Wi-Fi Connected" else "Wi-Fi Disconnected",
                    subtitle = if (wifi) ssid else "Switched to offline or cellular",
                    isPositive = wifi,
                    accentColor = if (wifi) AuraCyan else AuraAmber
                )
            )
        }

        if (lastVpnConnected != vpn) {
            lastVpnConnected = vpn
            stateStore.pushActivity(
                IslandActivity.SystemPopupActivity(
                    id = "popup_vpn",
                    activityType = ActivityType.VPN_STATUS,
                    title = if (vpn) "VPN Connected" else "VPN Disconnected",
                    subtitle = if (vpn) "Encrypted tunnel active" else "Tunnel closed",
                    isPositive = vpn,
                    accentColor = if (vpn) AuraEmerald else AuraCoral
                )
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun readWifiSsid(): String {
        return runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val raw = wm?.connectionInfo?.ssid?.replace("\"", "")
            if (raw.isNullOrBlank() || raw == "<unknown ssid>") "Wi-Fi Network" else raw
        }.getOrDefault("Wi-Fi Network")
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
                    title = "Low Battery • $pct%",
                    subtitle = "Below ${currentSettings.lowBatteryThreshold}% threshold",
                    isPositive = false,
                    batteryPercent = pct,
                    accentColor = if (pct <= 10) AuraRed else AuraAmber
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
                    label = "Upcoming Alarm",
                    triggerTimeMs = triggerMs,
                    minutesRemaining = mins,
                    formattedTime = fmt
                )
            )
        }
    }
}
