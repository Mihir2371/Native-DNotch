package com.example.system

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.example.data.IslandActionDelegate
import com.example.data.IslandStateStore
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosRed

class SystemHardwareController(
    private val context: Context,
    private val stateStore: IslandStateStore
) : IslandActionDelegate {

    private var backCameraId: String? = null

    private var maxTorchLevel: Int = 1

    init {
        findTorchCameraId()
    }

    private fun findTorchCameraId() {
        runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            val id = cm.cameraIdList.firstOrNull { camId ->
                val chars = cm.getCameraCharacteristics(camId)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            } ?: cm.cameraIdList.firstOrNull { camId ->
                cm.getCameraCharacteristics(camId).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            backCameraId = id
            if (id != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val maxLvl = cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                maxTorchLevel = maxLvl.coerceAtLeast(1)
                stateStore.updateSystemState { it.copy(flashlightMaxLevel = maxTorchLevel) }
            }
        }
    }

    fun triggerHaptic(heavy: Boolean = false) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = if (heavy) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (heavy) 24L else 12L)
            }
        }
    }

    override fun toggleFlashlight() {
        triggerHaptic()
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val camId = backCameraId
        val next = !stateStore.systemState.value.flashlightOn
        val brightness = stateStore.systemState.value.flashlightBrightness.coerceIn(0.15f, 1.0f)
        var toggled = false
        if (cm != null && camId != null) {
            toggled = runCatching {
                if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchLevel > 1) {
                    val level = (brightness * maxTorchLevel).toInt().coerceIn(1, maxTorchLevel)
                    cm.turnOnTorchWithStrengthLevel(camId, level)
                } else {
                    cm.setTorchMode(camId, next)
                }
                true
            }.getOrDefault(false)
        }
        stateStore.updateSystemState { it.copy(flashlightOn = next, flashlightBrightness = brightness) }
        if (!toggled || !next) {
            pushFlashlightActivity(isOn = next, brightness = brightness)
        }
    }

    override fun setFlashlightBrightness(brightness: Float) {
        val clamped = brightness.coerceIn(0.05f, 1.0f)
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val camId = backCameraId
        if (cm != null && camId != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchLevel > 1) {
                    val level = (clamped * maxTorchLevel).toInt().coerceIn(1, maxTorchLevel)
                    cm.turnOnTorchWithStrengthLevel(camId, level)
                } else {
                    cm.setTorchMode(camId, true)
                }
            }
        }
        stateStore.updateSystemState {
            it.copy(flashlightOn = true, flashlightBrightness = clamped)
        }
        pushFlashlightActivity(isOn = true, brightness = clamped)
    }

    private fun pushFlashlightActivity(isOn: Boolean, brightness: Float) {
        val pct = (brightness * 100).toInt().coerceIn(1, 100)
        stateStore.pushActivity(
            IslandActivity.SystemPopupActivity(
                id = "popup_flashlight",
                activityType = ActivityType.FLASHLIGHT,
                title = "Flashlight",
                subtitle = if (isOn) "$pct%" else "Off",
                isPositive = isOn,
                expiresAtMs = if (isOn) Long.MAX_VALUE else System.currentTimeMillis() + 3_500L,
                accentColor = IosBlue
            )
        )
    }

    override fun toggleWifi() {
        triggerHaptic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val panelIntent = Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(panelIntent)
            }
        } else {
            @Suppress("DEPRECATION")
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wm != null) {
                @Suppress("DEPRECATION")
                wm.isWifiEnabled = !wm.isWifiEnabled
            }
        }
    }

    override fun toggleBluetooth() {
        triggerHaptic()
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter
        val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

        var handled = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && hasPerm && adapter != null) {
            @Suppress("DEPRECATION")
            handled = runCatching {
                if (adapter.isEnabled) adapter.disable() else adapter.enable()
            }.getOrDefault(false)
        }
        if (!handled) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    override fun toggleRotationLock() {
        triggerHaptic()
        if (Settings.System.canWrite(context)) {
            val currentAutoRotate = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
            }.getOrDefault(1)
            val newAutoRotate = if (currentAutoRotate == 1) 0 else 1
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, newAutoRotate)
            val locked = newAutoRotate == 0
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
        } else {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    override fun toggleBatterySaver() {
        triggerHaptic()
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun openCamera() {
        triggerHaptic()
        runCatching {
            context.startActivity(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun mediaPlayPause() {
        triggerHaptic()
        if (!IslandNotificationListenerService.dispatchMediaPlayPause()) {
            stateStore.toggleInMemoryMediaPlayback()
        }
    }

    override fun mediaNext() {
        triggerHaptic()
        IslandNotificationListenerService.dispatchMediaNext()
    }

    override fun mediaPrevious() {
        triggerHaptic()
        IslandNotificationListenerService.dispatchMediaPrevious()
    }

    override fun callAnswer(notificationKey: String?) {
        triggerHaptic(heavy = true)
        val answered = IslandNotificationListenerService.triggerCallAnswer(notificationKey)
        if (!answered && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
                @Suppress("MissingPermission")
                runCatching { tm?.acceptRingingCall() }
            }
        }
        val activeCall = stateStore.activities.value.filterIsInstance<IslandActivity.CallActivity>().firstOrNull()
        if (activeCall != null) {
            stateStore.pushActivity(
                activeCall.copy(
                    isIncoming = false,
                    subtitle = "mobile",
                    startedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    override fun callDecline(notificationKey: String?) {
        triggerHaptic(heavy = true)
        IslandNotificationListenerService.triggerCallDecline(notificationKey)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
                @Suppress("MissingPermission")
                runCatching { tm?.endCall() }
            }
        }
        val activeCall = stateStore.activities.value.filterIsInstance<IslandActivity.CallActivity>().firstOrNull()
        if (activeCall != null) {
            stateStore.removeActivity(activeCall.id)
        }
    }

    override fun callEnd(notificationKey: String?) {
        callDecline(notificationKey)
    }

    override fun callToggleMute(notificationKey: String?) {
        triggerHaptic()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val activeCall = stateStore.activities.value.filterIsInstance<IslandActivity.CallActivity>().firstOrNull()
        val nextMuted = !(activeCall?.isMuted ?: false)
        runCatching { audioManager?.isMicrophoneMute = nextMuted }
        if (activeCall != null) {
            stateStore.pushActivity(activeCall.copy(isMuted = nextMuted))
        }
    }

    override fun callToggleSpeaker(notificationKey: String?) {
        triggerHaptic()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val activeCall = stateStore.activities.value.filterIsInstance<IslandActivity.CallActivity>().firstOrNull()
        val nextSpeaker = !(activeCall?.isSpeakerOn ?: false)
        @Suppress("DEPRECATION")
        runCatching { audioManager?.isSpeakerphoneOn = nextSpeaker }
        if (activeCall != null) {
            stateStore.pushActivity(activeCall.copy(isSpeakerOn = nextSpeaker))
        }
    }

    override fun sendQuickReply(notificationKey: String?, replyText: String) {
        if (replyText.isBlank()) return
        triggerHaptic(heavy = true)
        IslandNotificationListenerService.sendQuickReply(context, notificationKey, replyText)
        stateStore.activities.value
            .filterIsInstance<IslandActivity.NotificationBannerActivity>()
            .firstOrNull { it.notificationKey == notificationKey || notificationKey == null }
            ?.let { banner ->
                stateStore.removeActivity(banner.id)
                stateStore.pushActivity(
                    IslandActivity.SystemPopupActivity(
                        id = "reply_sent_${System.currentTimeMillis()}",
                        activityType = ActivityType.NOTIFICATION_BANNER,
                        title = "Sent",
                        subtitle = "To ${banner.sender}",
                        isPositive = true,
                        accentColor = IosGreen
                    )
                )
            }
    }

    override fun dismissNotification(notificationKey: String?) {
        triggerHaptic()
        if (notificationKey != null) {
            IslandNotificationListenerService.dismissNotification(notificationKey)
        }
        stateStore.activities.value
            .filterIsInstance<IslandActivity.NotificationBannerActivity>()
            .firstOrNull { it.notificationKey == notificationKey || notificationKey == null }
            ?.let { stateStore.removeActivity(it.id) }
    }
}
