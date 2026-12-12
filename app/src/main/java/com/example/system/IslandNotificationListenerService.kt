package com.example.system

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.Color
import com.example.NotchAuraApp
import com.example.data.IslandStateStore
import com.example.model.IslandActivity
import com.example.model.LiveTaskCategory
import com.example.model.RecordingMode
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class IslandNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = pushActiveMedia()
        override fun onMetadataChanged(metadata: MediaMetadata?) = pushActiveMedia()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachMediaController(controllers?.firstOrNull())
    }

    private val store: IslandStateStore?
        get() = (application as? NotchAuraApp)?.islandStateStore

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        store?.setListenerConnected(true)
        setupMediaSessionTracking()
        runCatching {
            activeNotifications?.forEach { processPostedNotification(it, isInitialScan = true) }
        }
    }

    override fun onListenerDisconnected() {
        store?.setListenerConnected(false)
        detachMediaController()
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        processPostedNotification(sbn, isInitialScan = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        replyActions.remove(sbn.key)
        callActions.remove(sbn.key)
        store?.removeActivity("live_${sbn.key}")
        store?.removeActivity("call_${sbn.key}")
        store?.removeActivity("notif_${sbn.key}")
    }

    private fun setupMediaSessionTracking() {
        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = msm
            val cn = ComponentName(this, IslandNotificationListenerService::class.java)
            msm.addOnActiveSessionsChangedListener(sessionsListener, cn)
            attachMediaController(msm.getActiveSessions(cn).firstOrNull())
        }
    }

    private fun attachMediaController(controller: MediaController?) {
        if (activeController?.sessionToken == controller?.sessionToken) {
            pushActiveMedia()
            return
        }
        activeController?.unregisterCallback(mediaCallback)
        activeController = controller
        controller?.registerCallback(mediaCallback)
        pushActiveMedia()
    }

    private fun detachMediaController() {
        activeController?.unregisterCallback(mediaCallback)
        activeController = null
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
    }

    private fun pushActiveMedia() {
        val ctrl = activeController ?: return
        val meta = ctrl.metadata ?: return
        val pb = ctrl.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ctrl.packageName
        val duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(1L)
        val pos = pb?.position ?: 0L
        val progress = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

        val rawArt = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val tinyArt = rawArt?.let { downscaleSquare(it, 112) }

        store?.pushActivity(
            IslandActivity.MediaActivity(
                id = "media_player",
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                progress = progress,
                artwork = tinyArt,
                packageName = ctrl.packageName
            )
        )
    }

    private fun processPostedNotification(sbn: StatusBarNotification, isInitialScan: Boolean) {
        if (sbn.packageName == packageName) return
        val notif = sbn.notification ?: return
        val extras = notif.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val pkg = sbn.packageName.lowercase()

        // 1. Calls (CallStyle or CATEGORY_CALL)
        if (notif.category == Notification.CATEGORY_CALL) {
            handleCallNotification(sbn, notif, title, text)
            return
        }

        // 2. Alarms (Upcoming alarm notifications from Clock apps)
        if (notif.category == Notification.CATEGORY_ALARM || pkg.contains("deskclock") || pkg.contains("clock")) {
            val combined = "$title $text".lowercase()
            if (combined.contains("upcoming") || combined.contains("alarm") || combined.contains("dismiss")) {
                val triggerAt = notif.`when`.takeIf { it > System.currentTimeMillis() }
                    ?: (System.currentTimeMillis() + 10 * 60_000L)
                val mins = ((triggerAt - System.currentTimeMillis()) / 60_000L).toInt().coerceIn(1, 120)
                val fmt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(triggerAt))
                store?.pushActivity(
                    IslandActivity.AlarmCountdownActivity(
                        label = title.ifBlank { "Upcoming Alarm" },
                        triggerTimeMs = triggerAt,
                        minutesRemaining = mins,
                        formattedTime = fmt
                    )
                )
                return
            }
        }

        // 3. System Screen Recording / Screenshot notifications
        if (pkg == "com.android.systemui" || pkg.contains("screenrecorder") || pkg.contains("screenshot")) {
            val combined = "$title $text".lowercase()
            if (combined.contains("recording") && (combined.contains("tap to stop") || combined.contains("in progress"))) {
                store?.startOrUpdateRecording(RecordingMode.SCREEN)
                return
            }
            if (!isInitialScan && (combined.contains("screenshot saved") || combined.contains("screen recording saved"))) {
                store?.pushActivity(
                    IslandActivity.CaptureCompleteActivity(
                        id = "capture_notif_${sbn.key}",
                        isVideo = combined.contains("recording"),
                        fileName = title.ifBlank { "Capture Saved" },
                        folderName = "System Captures"
                    )
                )
                return
            }
        }

        // 4. Live Activities (progress bars, downloads, uploads, installs, rides, deliveries, transfers)
        val maxProg = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val curProg = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indet = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val liveCat = classifyLiveCategory(pkg, notif.category, "$title $text", maxProg > 0 || indet)
        if (liveCat != null) {
            val progress = if (maxProg > 0) (curProg.toFloat() / maxProg.toFloat()).coerceIn(0f, 1f) else 0.4f
            store?.pushActivity(
                IslandActivity.LiveTaskActivity(
                    id = "live_${sbn.key}",
                    category = liveCat,
                    title = title.ifBlank { liveCat.label },
                    subtitle = text.ifBlank { "${(progress * 100).toInt()}%" },
                    progress = progress,
                    isIndeterminate = indet,
                    etaText = if (maxProg > 0) "${(progress * 100).toInt()}%" else "Live",
                    packageName = sbn.packageName,
                    accentColor = categoryColor(liveCat)
                )
            )
            return
        }

        // 5. Notification Banner with Quick Reply actions
        if (!isInitialScan && (title.isNotEmpty() || text.isNotEmpty())) {
            val replyAction = findReplyAction(notif)
            if (replyAction != null) {
                replyActions[sbn.key] = replyAction
            }
            val appLabel = resolveAppLabel(sbn.packageName)
            store?.pushActivity(
                IslandActivity.NotificationBannerActivity(
                    id = "notif_${sbn.key}",
                    appName = appLabel,
                    sender = title.ifBlank { appLabel },
                    message = text.ifBlank { "New notification" },
                    canQuickReply = replyAction != null,
                    notificationKey = sbn.key
                )
            )
        }
    }

    private fun handleCallNotification(
        sbn: StatusBarNotification,
        notif: Notification,
        title: String,
        text: String
    ) {
        val actions = notif.actions?.toList().orEmpty()
        var answerAction: Notification.Action? = null
        var declineAction: Notification.Action? = null

        actions.forEach { act ->
            val label = act.title?.toString()?.lowercase().orEmpty()
            when {
                label.contains("answer") || label.contains("accept") -> answerAction = act
                label.contains("decline") || label.contains("reject") || label.contains("hang") || label.contains("end") -> {
                    declineAction = act
                }
            }
        }
        callActions[sbn.key] = CallActionBundle(answerAction, declineAction)

        val isIncoming = answerAction != null || text.lowercase().contains("incoming")
        store?.pushActivity(
            IslandActivity.CallActivity(
                id = "call_${sbn.key}",
                callerName = title.ifBlank { "Incoming Call" },
                subtitle = text.ifBlank { if (isIncoming) "Incoming call" else "Ongoing call" },
                isIncoming = isIncoming,
                notificationKey = sbn.key
            )
        )
    }

    private fun classifyLiveCategory(
        pkg: String,
        category: String?,
        combinedText: String,
        hasProgress: Boolean
    ): LiveTaskCategory? {
        val lower = combinedText.lowercase()
        return when {
            pkg.contains("uber") || pkg.contains("lyft") || pkg.contains("ola") || lower.contains("driver") || lower.contains("arriving") ->
                LiveTaskCategory.RIDE
            pkg.contains("doordash") || pkg.contains("ubereats") || pkg.contains("swiggy") || pkg.contains("zomato") ||
                lower.contains("deliver") || lower.contains("courier") || lower.contains("order is") ->
                LiveTaskCategory.DELIVERY
            lower.contains("quick share") || lower.contains("nearby") || pkg.contains("nearby") ->
                LiveTaskCategory.QUICK_SHARE
            lower.contains("install") || pkg.contains("packageinstaller") || (pkg.contains("vending") && hasProgress) ->
                LiveTaskCategory.INSTALL
            lower.contains("upload") -> LiveTaskCategory.UPLOAD
            lower.contains("copying") -> LiveTaskCategory.COPY
            lower.contains("moving") -> LiveTaskCategory.MOVE
            lower.contains("deleting") -> LiveTaskCategory.DELETE
            lower.contains("transfer") -> LiveTaskCategory.TRANSFER
            lower.contains("download") || pkg.contains("providers.downloads") -> LiveTaskCategory.DOWNLOAD
            hasProgress || category == Notification.CATEGORY_PROGRESS -> LiveTaskCategory.TRANSFER
            else -> null
        }
    }

    private fun categoryColor(cat: LiveTaskCategory): Color = when (cat) {
        LiveTaskCategory.DELIVERY, LiveTaskCategory.RIDE -> AuraAmber
        LiveTaskCategory.DOWNLOAD, LiveTaskCategory.INSTALL -> AuraCyan
        LiveTaskCategory.UPLOAD, LiveTaskCategory.QUICK_SHARE, LiveTaskCategory.TRANSFER -> AuraEmerald
        LiveTaskCategory.COPY, LiveTaskCategory.MOVE -> AuraViolet
        LiveTaskCategory.DELETE -> Color(0xFFFB7185)
    }

    private fun findReplyAction(notif: Notification): Notification.Action? {
        return notif.actions?.firstOrNull { action ->
            action.remoteInputs?.isNotEmpty() == true
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
    }

    private fun downscaleSquare(src: Bitmap, maxDim: Int): Bitmap {
        return if (src.width <= maxDim && src.height <= maxDim) src
        else Bitmap.createScaledBitmap(src, maxDim, maxDim, true)
    }

    data class CallActionBundle(
        val answer: Notification.Action?,
        val decline: Notification.Action?
    )

    companion object {
        @Volatile
        private var instance: IslandNotificationListenerService? = null

        private val replyActions = ConcurrentHashMap<String, Notification.Action>()
        private val callActions = ConcurrentHashMap<String, CallActionBundle>()

        fun dispatchMediaPlayPause(): Boolean {
            val ctrl = instance?.activeController ?: return false
            val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
            return true
        }

        fun dispatchMediaNext(): Boolean {
            val ctrl = instance?.activeController ?: return false
            ctrl.transportControls.skipToNext()
            return true
        }

        fun dispatchMediaPrevious(): Boolean {
            val ctrl = instance?.activeController ?: return false
            ctrl.transportControls.skipToPrevious()
            return true
        }

        fun triggerCallAnswer(key: String?): Boolean {
            val bundle = key?.let { callActions[it] } ?: return false
            return runCatching {
                bundle.answer?.actionIntent?.send()
                bundle.answer != null
            }.getOrDefault(false)
        }

        fun triggerCallDecline(key: String?): Boolean {
            val bundle = key?.let { callActions[it] } ?: return false
            return runCatching {
                bundle.decline?.actionIntent?.send()
                bundle.decline != null
            }.getOrDefault(false)
        }

        fun sendQuickReply(context: Context, key: String?, text: String): Boolean {
            val action = key?.let { replyActions[it] } ?: return false
            val inputs = action.remoteInputs ?: return false
            return runCatching {
                val intent = Intent()
                val bundle = Bundle()
                inputs.forEach { ri -> bundle.putCharSequence(ri.resultKey, text) }
                RemoteInput.addResultsToIntent(inputs, intent, bundle)
                action.actionIntent.send(context, 0, intent)
                true
            }.getOrDefault(false)
        }

        fun dismissNotification(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }
    }
}
