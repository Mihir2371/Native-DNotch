package com.example.ui.island

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslandStateStore
import com.example.data.SystemControlState
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.LiveTaskCategory
import com.example.model.ManeuverType
import com.example.model.RecordingMode
import com.example.model.ShortcutAction
import com.example.system.SystemHardwareController
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraOrange
import com.example.ui.theme.AuraRed
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun ExpandedActivityCard(
    activity: IslandActivity?,
    shortcuts: List<ShortcutAction>,
    systemState: SystemControlState,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController,
    onCollapse: () -> Unit,
    onRequestTextInputFocus: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (activity) {
            is IslandActivity.CallActivity -> CallExpandedContent(activity, hardwareController)
            is IslandActivity.MediaActivity -> MediaExpandedContent(activity, hardwareController)
            is IslandActivity.RecordingActivity -> RecordingExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.NavigationActivity -> NavigationExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.TimerActivity -> TimerExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.StopwatchActivity -> StopwatchExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.NotificationBannerActivity -> NotificationExpandedContent(
                banner = activity,
                hardwareController = hardwareController,
                onRequestTextInputFocus = onRequestTextInputFocus
            )
            is IslandActivity.AlarmCountdownActivity -> AlarmExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.CaptureCompleteActivity -> CaptureExpandedContent(activity, stateStore)
            is IslandActivity.LiveTaskActivity -> LiveTaskExpandedContent(activity, stateStore)
            is IslandActivity.BluetoothDeviceActivity -> BluetoothDeviceExpandedContent(activity)
            is IslandActivity.SystemPopupActivity -> SystemPopupExpandedContent(activity, hardwareController)
            null -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${systemState.batteryLevel}% Battery",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuraEmerald
                    )
                }
            }
        }

        // Animated interactive shortcuts row inside expanded island
        InteractiveShortcutsBar(
            shortcuts = shortcuts,
            systemState = systemState,
            stateStore = stateStore,
            hardwareController = hardwareController,
            onAfterAction = { if (activity == null) onCollapse() }
        )
    }
}

@Composable
private fun CallExpandedContent(
    call: IslandActivity.CallActivity,
    hardwareController: SystemHardwareController
) {
    var elapsedSec by remember(call.startedAtMs, call.isIncoming) { mutableLongStateOf(0L) }
    LaunchedEffect(call.startedAtMs, call.isIncoming) {
        if (!call.isIncoming) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - call.startedAtMs) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(call.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = call.callerName.take(1).uppercase(),
                    color = call.accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            Column {
                Text(
                    text = if (call.isIncoming) "Incoming Call" else formatSeconds(elapsedSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = call.accentColor
                )
                Text(
                    text = call.callerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = call.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (call.isIncoming) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleActionPill(
                    icon = Icons.Filled.CallEnd,
                    bg = AuraRed,
                    contentDesc = "Decline call",
                    onClick = { hardwareController.callDecline(call.notificationKey) }
                )
                CircleActionPill(
                    icon = Icons.Filled.Call,
                    bg = AuraEmerald,
                    contentDesc = "Answer call",
                    onClick = { hardwareController.callAnswer(call.notificationKey) }
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleActionPill(
                    icon = if (call.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    bg = if (call.isMuted) AuraAmber else Color(0xFF252B3B),
                    contentDesc = "Toggle mute",
                    onClick = { hardwareController.callToggleMute(call.notificationKey) }
                )
                CircleActionPill(
                    icon = Icons.Filled.VolumeUp,
                    bg = if (call.isSpeakerOn) AuraCyan else Color(0xFF252B3B),
                    contentDesc = "Toggle speaker",
                    onClick = { hardwareController.callToggleSpeaker(call.notificationKey) }
                )
                CircleActionPill(
                    icon = Icons.Filled.CallEnd,
                    bg = AuraRed,
                    contentDesc = "End call",
                    onClick = { hardwareController.callEnd(call.notificationKey) }
                )
            }
        }
    }
}

@Composable
private fun MediaExpandedContent(
    media: IslandActivity.MediaActivity,
    hardwareController: SystemHardwareController
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (media.artwork != null) {
                Image(
                    bitmap = media.artwork.asImageBitmap(),
                    contentDescription = "Album art",
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_album_cover),
                    contentDescription = "Album art",
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedAudioVisualizer(
                isPlaying = media.isPlaying,
                barColor = media.accentColor,
                maxHeight = 20.dp
            )
        }

        LinearProgressIndicator(
            progress = { media.progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = media.accentColor,
            trackColor = Color(0xFF232836)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleActionPill(
                icon = Icons.Filled.SkipPrevious,
                bg = Color(0xFF1F2433),
                contentDesc = "Previous track",
                onClick = { hardwareController.mediaPrevious() }
            )
            CircleActionPill(
                icon = if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                bg = TextPrimary,
                iconTint = Color.Black,
                contentDesc = "Play or pause",
                onClick = { hardwareController.mediaPlayPause() }
            )
            CircleActionPill(
                icon = Icons.Filled.SkipNext,
                bg = Color(0xFF1F2433),
                contentDesc = "Next track",
                onClick = { hardwareController.mediaNext() }
            )
        }
    }
}

@Composable
private fun RecordingExpandedContent(
    rec: IslandActivity.RecordingActivity,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController
) {
    var elapsedSec by remember(rec.startedAtMs, rec.isPaused, rec.accumulatedMs) {
        mutableLongStateOf(rec.accumulatedMs / 1000L)
    }
    LaunchedEffect(rec.startedAtMs, rec.isPaused) {
        if (!rec.isPaused) {
            while (true) {
                val ms = rec.accumulatedMs + (System.currentTimeMillis() - rec.startedAtMs).coerceAtLeast(0L)
                elapsedSec = ms / 1000L
                delay(500L)
            }
        } else {
            elapsedSec = rec.accumulatedMs / 1000L
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AuraRed.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (rec.mode == RecordingMode.SCREEN) Icons.Filled.Videocam else Icons.Filled.Mic,
                    contentDescription = rec.mode.label,
                    tint = AuraRed
                )
            }
            Column {
                Text(
                    text = if (rec.isPaused) "${rec.mode.label} • Paused" else "${rec.mode.label} • REC",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraRed
                )
                Text(
                    text = formatSeconds(elapsedSec),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleActionPill(
                icon = if (rec.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                bg = Color(0xFF252B3B),
                contentDesc = "Pause or resume recording",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.toggleRecordingPause()
                }
            )
            CircleActionPill(
                icon = Icons.Filled.Stop,
                bg = AuraRed,
                contentDesc = "Stop recording",
                onClick = {
                    hardwareController.triggerHaptic(heavy = true)
                    stateStore.stopRecording()
                }
            )
        }
    }
}

@Composable
private fun NotificationExpandedContent(
    banner: IslandActivity.NotificationBannerActivity,
    hardwareController: SystemHardwareController,
    onRequestTextInputFocus: (Boolean) -> Unit
) {
    var replyText by remember(banner.id) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = banner.appName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = banner.accentColor
                )
                Text(
                    text = banner.sender,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = banner.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CircleActionPill(
                icon = Icons.Filled.Close,
                bg = Color(0xFF1F2433),
                contentDesc = "Dismiss notification",
                onClick = { hardwareController.dismissNotification(banner.notificationKey) }
            )
        }

        if (banner.canQuickReply) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1A1F2C))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (replyText.isEmpty()) {
                        Text(
                            text = "Quick reply to ${banner.sender}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    BasicTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(AuraCyan),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                onRequestTextInputFocus(state.isFocused)
                            }
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (replyText.isNotBlank()) AuraCyan else Color(0xFF2B3245))
                        .clickable {
                            if (replyText.isNotBlank()) {
                                onRequestTextInputFocus(false)
                                hardwareController.sendQuickReply(banner.notificationKey, replyText)
                                replyText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send quick reply",
                        tint = if (replyText.isNotBlank()) Color.Black else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmExpandedContent(
    alarm: IslandActivity.AlarmCountdownActivity,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AuraOrange.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = AuraOrange)
            }
            Column {
                Text(
                    text = "${alarm.label} • ${alarm.formattedTime}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Rings in ${alarm.minutesRemaining} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuraOrange
                )
            }
        }
        CircleActionPill(
            icon = Icons.Filled.Close,
            bg = Color(0xFF252B3B),
            contentDesc = "Dismiss alarm alert",
            onClick = {
                hardwareController.triggerHaptic()
                stateStore.removeActivity(alarm.id)
            }
        )
    }
}

@Composable
private fun NavigationExpandedContent(
    nav: IslandActivity.NavigationActivity,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AuraEmerald.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (nav.turnIconBitmap != null) {
                    Image(
                        bitmap = nav.turnIconBitmap.asImageBitmap(),
                        contentDescription = nav.instruction,
                        modifier = Modifier.size(30.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = maneuverIcon(nav.maneuver),
                        contentDescription = nav.instruction,
                        tint = AuraEmerald,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "${nav.distanceText} • ${nav.etaText}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = nav.instruction,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (nav.destination.isNotBlank()) {
                    Text(
                        text = nav.destination,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        CircleActionPill(
            icon = Icons.Filled.Close,
            bg = AuraRed.copy(alpha = 0.22f),
            iconTint = AuraRed,
            contentDesc = "Exit navigation",
            onClick = {
                hardwareController.triggerHaptic(heavy = true)
                stateStore.exitNavigation()
            }
        )
    }
}

@Composable
private fun TimerExpandedContent(
    timer: IslandActivity.TimerActivity,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController
) {
    var remainingMs by remember(timer.endTimeMs, timer.isPaused, timer.remainingWhenPausedMs) {
        mutableLongStateOf(
            if (timer.isPaused) timer.remainingWhenPausedMs
            else (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        )
    }
    LaunchedEffect(timer.endTimeMs, timer.isPaused) {
        if (!timer.isPaused) {
            while (true) {
                remainingMs = (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
                delay(250L)
            }
        } else {
            remainingMs = timer.remainingWhenPausedMs
        }
    }
    val progress = (remainingMs.toFloat() / timer.totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AuraOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.HourglassBottom, contentDescription = "Timer", tint = AuraOrange)
                }
                Column {
                    Text(
                        text = if (timer.isPaused) "${timer.label} • Paused" else timer.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuraOrange
                    )
                    Text(
                        text = formatSeconds(remainingMs / 1000L),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CircleActionPill(
                    icon = Icons.Filled.Add,
                    bg = Color(0xFF252B3B),
                    contentDesc = "Add 1 minute",
                    onClick = {
                        hardwareController.triggerHaptic()
                        stateStore.addOneMinuteToTimer()
                    }
                )
                CircleActionPill(
                    icon = if (timer.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    bg = AuraOrange,
                    iconTint = Color.Black,
                    contentDesc = "Pause or resume timer",
                    onClick = {
                        hardwareController.triggerHaptic()
                        stateStore.toggleTimerPause()
                    }
                )
                CircleActionPill(
                    icon = Icons.Filled.Stop,
                    bg = Color(0xFF252B3B),
                    contentDesc = "Stop timer",
                    onClick = {
                        hardwareController.triggerHaptic(heavy = true)
                        stateStore.stopTimer()
                    }
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = AuraOrange,
            trackColor = Color(0xFF232836)
        )
    }
}

@Composable
private fun StopwatchExpandedContent(
    sw: IslandActivity.StopwatchActivity,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController
) {
    var elapsedMs by remember(sw.startedAtMs, sw.isPaused, sw.accumulatedMs) {
        mutableLongStateOf(
            if (sw.isPaused) sw.accumulatedMs
            else sw.accumulatedMs + (System.currentTimeMillis() - sw.startedAtMs).coerceAtLeast(0L)
        )
    }
    LaunchedEffect(sw.startedAtMs, sw.isPaused, sw.accumulatedMs) {
        if (!sw.isPaused) {
            while (true) {
                elapsedMs = sw.accumulatedMs + (System.currentTimeMillis() - sw.startedAtMs).coerceAtLeast(0L)
                delay(100L)
            }
        } else {
            elapsedMs = sw.accumulatedMs
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AuraCyan.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Timer, contentDescription = "Stopwatch", tint = AuraCyan)
            }
            Column {
                Text(
                    text = sw.lastLapText ?: if (sw.isPaused) "Stopwatch • Paused" else "Stopwatch",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuraCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatMillisTenths(elapsedMs),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CircleActionPill(
                icon = Icons.Filled.Flag,
                bg = Color(0xFF252B3B),
                contentDesc = "Lap stopwatch",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.lapStopwatch()
                }
            )
            CircleActionPill(
                icon = if (sw.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                bg = AuraCyan,
                iconTint = Color.Black,
                contentDesc = "Pause or resume stopwatch",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.toggleStopwatchPause()
                }
            )
            CircleActionPill(
                icon = Icons.Filled.Stop,
                bg = Color(0xFF252B3B),
                contentDesc = "Stop stopwatch",
                onClick = {
                    hardwareController.triggerHaptic(heavy = true)
                    stateStore.stopStopwatch()
                }
            )
        }
    }
}

@Composable
private fun CaptureExpandedContent(
    capture: IslandActivity.CaptureCompleteActivity,
    stateStore: IslandStateStore
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (capture.thumbnail != null) {
                Image(
                    bitmap = capture.thumbnail.asImageBitmap(),
                    contentDescription = "Capture preview",
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AuraViolet.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (capture.isVideo) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                        contentDescription = "Capture saved",
                        tint = AuraViolet
                    )
                }
            }
            Column {
                Text(
                    text = if (capture.isVideo) "Screen Recording Saved" else "Screenshot Saved",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${capture.fileName} • ${capture.folderName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        CircleActionPill(
            icon = Icons.Filled.CheckCircle,
            bg = AuraEmerald.copy(alpha = 0.2f),
            iconTint = AuraEmerald,
            contentDesc = "Acknowledge capture",
            onClick = { stateStore.removeActivity(capture.id) }
        )
    }
}

@Composable
private fun LiveTaskExpandedContent(
    task: IslandActivity.LiveTaskActivity,
    stateStore: IslandStateStore
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(task.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = liveCategoryIcon(task.category),
                        contentDescription = task.category.label,
                        tint = task.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "${task.category.label.uppercase()} • ${task.etaText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = task.accentColor
                    )
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CircleActionPill(
                icon = Icons.Filled.Close,
                bg = Color(0xFF232836),
                contentDesc = "Dismiss live activity",
                onClick = { stateStore.removeActivity(task.id) }
            )
        }
        LinearProgressIndicator(
            progress = { task.progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50)),
            color = task.accentColor,
            trackColor = Color(0xFF222836)
        )
    }
}

@Composable
private fun BluetoothDeviceExpandedContent(bt: IslandActivity.BluetoothDeviceActivity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(bt.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Headphones, contentDescription = "Bluetooth Device", tint = bt.accentColor)
            }
            Column {
                Text(
                    text = if (bt.isConnected) "Connected" else "Disconnected",
                    style = MaterialTheme.typography.labelSmall,
                    color = bt.accentColor
                )
                Text(
                    text = bt.deviceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }
        bt.batteryPercent?.let { pct ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(AuraEmerald.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuraEmerald
                )
            }
        }
    }
}

@Composable
private fun SystemPopupExpandedContent(
    popup: IslandActivity.SystemPopupActivity,
    hardwareController: SystemHardwareController
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(popup.accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = systemPopupIcon(popup.activityType),
                    contentDescription = popup.title,
                    tint = popup.accentColor
                )
            }
            Column {
                Text(
                    text = popup.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = popup.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (popup.activityType == ActivityType.LOW_BATTERY) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(AuraAmber)
                    .clickable { hardwareController.toggleBatterySaver() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("Saver", color = Color.Black, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun InteractiveShortcutsBar(
    shortcuts: List<ShortcutAction>,
    systemState: SystemControlState,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController,
    onAfterAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        shortcuts.take(6).forEach { action ->
            val isActive = when (action) {
                ShortcutAction.FLASHLIGHT -> systemState.flashlightOn
                ShortcutAction.WIFI -> systemState.wifiOn
                ShortcutAction.BLUETOOTH -> systemState.bluetoothOn
                ShortcutAction.ROTATION_LOCK -> systemState.rotationLocked
                ShortcutAction.BATTERY_SAVER -> systemState.batterySaverOn
                ShortcutAction.VOICE_RECORD, ShortcutAction.SCREEN_RECORD -> {
                    stateStore.activities.value.any { it is IslandActivity.RecordingActivity }
                }
                ShortcutAction.TIMER -> {
                    stateStore.activities.value.any { it is IslandActivity.TimerActivity }
                }
                ShortcutAction.STOPWATCH -> {
                    stateStore.activities.value.any { it is IslandActivity.StopwatchActivity }
                }
                ShortcutAction.CAMERA -> false
            }
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1.06f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "shortcut_scale"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(scale)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        when (action) {
                            ShortcutAction.FLASHLIGHT -> hardwareController.toggleFlashlight()
                            ShortcutAction.WIFI -> hardwareController.toggleWifi()
                            ShortcutAction.BLUETOOTH -> hardwareController.toggleBluetooth()
                            ShortcutAction.ROTATION_LOCK -> hardwareController.toggleRotationLock()
                            ShortcutAction.BATTERY_SAVER -> hardwareController.toggleBatterySaver()
                            ShortcutAction.VOICE_RECORD -> stateStore.startOrUpdateRecording(RecordingMode.VOICE)
                            ShortcutAction.SCREEN_RECORD -> stateStore.startOrUpdateRecording(RecordingMode.SCREEN)
                            ShortcutAction.TIMER -> stateStore.startTimer(5 * 60_000L, "5m Timer")
                            ShortcutAction.STOPWATCH -> stateStore.startStopwatch("Stopwatch")
                            ShortcutAction.CAMERA -> hardwareController.openCamera()
                        }
                        onAfterAction()
                    }
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isActive) AuraCyan else Color(0xFF1D2230))
                        .border(
                            width = 1.dp,
                            color = if (isActive) AuraCyan else Color(0xFF2D3548),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = shortcutIcon(action),
                        contentDescription = action.label,
                        tint = if (isActive) Color.Black else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = action.label,
                    fontSize = 9.sp,
                    color = if (isActive) AuraCyan else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CircleActionPill(
    icon: ImageVector,
    bg: Color,
    contentDesc: String,
    iconTint: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

fun shortcutIcon(action: ShortcutAction): ImageVector = when (action) {
    ShortcutAction.FLASHLIGHT -> Icons.Filled.FlashlightOn
    ShortcutAction.WIFI -> Icons.Filled.Wifi
    ShortcutAction.BLUETOOTH -> Icons.Filled.Bluetooth
    ShortcutAction.ROTATION_LOCK -> Icons.Filled.ScreenRotation
    ShortcutAction.BATTERY_SAVER -> Icons.Filled.BatterySaver
    ShortcutAction.VOICE_RECORD -> Icons.Filled.Mic
    ShortcutAction.SCREEN_RECORD -> Icons.Filled.Videocam
    ShortcutAction.TIMER -> Icons.Filled.HourglassBottom
    ShortcutAction.STOPWATCH -> Icons.Filled.Timer
    ShortcutAction.CAMERA -> Icons.Filled.CameraAlt
}

fun maneuverIcon(maneuver: ManeuverType): ImageVector = when (maneuver) {
    ManeuverType.STRAIGHT -> Icons.Filled.ArrowUpward
    ManeuverType.TURN_LEFT -> Icons.Filled.TurnLeft
    ManeuverType.TURN_RIGHT -> Icons.Filled.TurnRight
    ManeuverType.ROUNDABOUT -> Icons.Filled.RoundaboutRight
    ManeuverType.U_TURN -> Icons.Filled.UTurnLeft
    ManeuverType.ARRIVED -> Icons.Filled.Flag
}

fun liveCategoryIcon(cat: LiveTaskCategory): ImageVector = when (cat) {
    LiveTaskCategory.DELIVERY -> Icons.Filled.DeliveryDining
    LiveTaskCategory.RIDE -> Icons.Filled.LocalTaxi
    LiveTaskCategory.DOWNLOAD -> Icons.Filled.Download
    LiveTaskCategory.UPLOAD -> Icons.Filled.Upload
    LiveTaskCategory.INSTALL -> Icons.Filled.Download
    LiveTaskCategory.COPY -> Icons.Filled.FileCopy
    LiveTaskCategory.DELETE -> Icons.Filled.DeleteSweep
    LiveTaskCategory.MOVE -> Icons.Filled.SwapHoriz
    LiveTaskCategory.QUICK_SHARE -> Icons.Filled.Share
    LiveTaskCategory.TRANSFER -> Icons.Filled.SwapHoriz
}

fun systemPopupIcon(type: ActivityType): ImageVector = when (type) {
    ActivityType.WIFI_STATUS -> Icons.Filled.Wifi
    ActivityType.VPN_STATUS -> Icons.Filled.VpnKey
    ActivityType.BLUETOOTH_STATUS, ActivityType.BLUETOOTH_DEVICE -> Icons.Filled.Bluetooth
    ActivityType.NFC_STATUS -> Icons.Filled.Nfc
    ActivityType.FLASHLIGHT -> Icons.Filled.FlashlightOn
    ActivityType.ROTATION_LOCK -> Icons.Filled.ScreenRotation
    ActivityType.DEBUGGING_STATUS -> Icons.Filled.DeveloperMode
    ActivityType.CHARGING_STATE -> Icons.Filled.BatteryChargingFull
    ActivityType.BATTERY_SAVER -> Icons.Filled.BatterySaver
    ActivityType.LOW_BATTERY -> Icons.Filled.Warning
    ActivityType.ALARM_PRE_ALERT -> Icons.Filled.Alarm
    else -> Icons.Filled.CheckCircle
}

private fun formatSeconds(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun formatMillisTenths(ms: Long): String {
    val totalSec = ms / 1000L
    val m = totalSec / 60
    val s = totalSec % 60
    val tenths = (ms % 1000L) / 100L
    return "%02d:%02d.%d".format(m, s, tenths)
}
