package com.example.ui.island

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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.ScreenLockPortrait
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
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.R
import com.example.data.IslandStateStore
import com.example.data.SystemControlState
import com.example.model.ActivityType
import com.example.model.IslandActivity
import com.example.model.LiveTaskCategory
import com.example.model.ManeuverType
import com.example.model.RecordingMode
import com.example.system.SystemHardwareController
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosFieldBg
import com.example.ui.theme.IosGray
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosPillSurface
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosRed
import com.example.ui.theme.IosRedSolid
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.IosTeal
import com.example.ui.theme.IosYellow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ExpandedActivityCard(
    activity: IslandActivity?,
    systemState: SystemControlState,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController,
    onCollapse: () -> Unit,
    onRequestTextInputFocus: (Boolean) -> Unit
) {
    if (activity == null) return
    val interactionKeepOpenModifier = Modifier.pointerInput(activity.id) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed }) {
                    stateStore.cancelAutoCollapseOnUserInteraction()
                }
            }
        }
    }
    if (activity is IslandActivity.SystemPopupActivity) {
        when (activity.activityType) {
            ActivityType.FLASHLIGHT -> {
                Box(modifier = interactionKeepOpenModifier) {
                    FlashlightExpandedContent(
                        systemState = systemState,
                        hardwareController = hardwareController
                    )
                }
                return
            }
            ActivityType.CHARGING_STATE, ActivityType.LOW_BATTERY -> {
                Box(modifier = interactionKeepOpenModifier) {
                    ChargingWidePillContent(
                        popup = activity,
                        systemState = systemState,
                        hardwareController = hardwareController
                    )
                }
                return
            }
            else -> {
                Box(modifier = interactionKeepOpenModifier) {
                    MinHeightPopupPillContent(popup = activity)
                }
                return
            }
        }
    }
    if (activity is IslandActivity.BluetoothDeviceActivity) {
        Box(modifier = interactionKeepOpenModifier) {
            BluetoothMinHeightPillContent(bt = activity)
        }
        return
    }
    if (activity is IslandActivity.CaptureCompleteActivity) {
        Box(modifier = interactionKeepOpenModifier) {
            CaptureMinHeightPillContent(
                capture = activity,
                stateStore = stateStore,
                onCollapse = onCollapse
            )
        }
        return
    }
    if (activity is IslandActivity.CallActivity && activity.isIncoming) {
        Box(
            modifier = interactionKeepOpenModifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            IncomingCallPillContent(call = activity, hardwareController = hardwareController)
        }
        return
    }
    Column(
        modifier = interactionKeepOpenModifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                onRequestTextInputFocus = { focused ->
                    if (focused) stateStore.cancelAutoCollapseOnUserInteraction()
                    onRequestTextInputFocus(focused)
                }
            )
            is IslandActivity.AlarmCountdownActivity -> AlarmExpandedContent(activity, stateStore, hardwareController)
            is IslandActivity.LiveTaskActivity -> LiveTaskExpandedContent(activity, stateStore)
            else -> Unit
        }
    }
}

@Composable
private fun IncomingCallPillContent(
    call: IslandActivity.CallActivity,
    hardwareController: SystemHardwareController
) {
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
                    .background(IosPillSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = call.callerName.take(1).uppercase(),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }
            Column {
                Text(
                    text = call.subtitle.ifBlank { "mobile" },
                    style = TextStyle(fontSize = 11.5.sp),
                    color = IosGray,
                    maxLines = 1
                )
                Text(
                    text = call.callerName,
                    style = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IosCircleActionButton(
                icon = Icons.Filled.CallEnd,
                bg = IosRedSolid,
                size = 40.dp,
                contentDesc = "Decline",
                onClick = { hardwareController.callDecline(call.notificationKey) }
            )
            IosCircleActionButton(
                icon = Icons.Filled.Call,
                bg = IosGreen,
                size = 40.dp,
                contentDesc = "Accept",
                onClick = { hardwareController.callAnswer(call.notificationKey) }
            )
        }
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(IosPillSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = call.callerName.take(1).uppercase(),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    )
                }
                Column {
                    Text(
                        text = if (call.isIncoming) "Incoming Call" else call.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = IosGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = call.callerName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (call.isIncoming) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IosCircleActionButton(
                        icon = Icons.Filled.CallEnd,
                        bg = IosRedSolid,
                        size = 46.dp,
                        contentDesc = "Decline",
                        onClick = { hardwareController.callDecline(call.notificationKey) }
                    )
                    IosCircleActionButton(
                        icon = Icons.Filled.Call,
                        bg = IosGreen,
                        size = 46.dp,
                        contentDesc = "Accept",
                        onClick = { hardwareController.callAnswer(call.notificationKey) }
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatSeconds(elapsedSec),
                        style = TextStyle(
                            color = IosGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    AnimatedAudioVisualizer(
                        isPlaying = true,
                        barColor = IosGreen,
                        barCount = 5,
                        maxHeight = 16.dp
                    )
                }
            }
        }

        if (!call.isIncoming) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosCircleActionButton(
                    icon = if (call.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    bg = if (call.isMuted) Color.White else IosPillSurface,
                    iconTint = if (call.isMuted) Color.Black else Color.White,
                    size = 46.dp,
                    contentDesc = "Mute",
                    onClick = { hardwareController.callToggleMute(call.notificationKey) }
                )
                IosCircleActionButton(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    bg = if (call.isSpeakerOn) Color.White else IosPillSurface,
                    iconTint = if (call.isSpeakerOn) Color.Black else Color.White,
                    size = 46.dp,
                    contentDesc = "Speaker",
                    onClick = { hardwareController.callToggleSpeaker(call.notificationKey) }
                )
                IosCircleActionButton(
                    icon = Icons.Filled.CallEnd,
                    bg = IosRedSolid,
                    size = 46.dp,
                    contentDesc = "End Call",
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
    val totalSec = 214L
    val elapsedSec = (totalSec * media.progress.coerceIn(0f, 1f)).toLong()
    val remainingSec = (totalSec - elapsedSec).coerceAtLeast(0L)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (media.artwork != null) {
                Image(
                    bitmap = media.artwork.asImageBitmap(),
                    contentDescription = "Album artwork",
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_album_cover),
                    contentDescription = "Album artwork",
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = IosGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedAudioVisualizer(
                isPlaying = media.isPlaying,
                barColor = IosPink,
                barCount = 6,
                maxHeight = 20.dp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatSeconds(elapsedSec),
                style = TextStyle(color = IosGray, fontSize = 11.sp, fontFeatureSettings = "tnum")
            )
            LinearProgressIndicator(
                progress = { media.progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = Color.White,
                trackColor = IosPillSurface,
                strokeCap = StrokeCap.Round
            )
            Text(
                text = "-${formatSeconds(remainingSec)}",
                style = TextStyle(color = IosGray, fontSize = 11.sp, fontFeatureSettings = "tnum")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { hardwareController.mediaPrevious() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { hardwareController.mediaPlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { hardwareController.mediaNext() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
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
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(IosRed.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (rec.mode == RecordingMode.SCREEN) {
                    ScreenRecordingRedCircle(size = 24.dp)
                } else {
                    AnimatedAudioVisualizer(
                        isPlaying = !rec.isPaused,
                        barColor = IosRed,
                        barCount = 4,
                        maxHeight = 20.dp
                    )
                }
            }
            Column {
                Text(
                    text = if (rec.isPaused) "${rec.mode.label} • Paused" else rec.mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = IosRed
                )
                Text(
                    text = formatSeconds(elapsedSec),
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (rec.mode == RecordingMode.VOICE) {
                AnimatedAudioVisualizer(
                    isPlaying = !rec.isPaused,
                    barColor = IosRed,
                    barCount = 4,
                    maxHeight = 18.dp
                )
            }
            IosCircleActionButton(
                icon = if (rec.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                bg = IosPillSurface,
                size = 40.dp,
                contentDesc = if (rec.isPaused) "Resume" else "Pause",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.toggleRecordingPause()
                }
            )
            IosCircleActionButton(
                icon = Icons.Filled.Stop,
                bg = IosRedSolid,
                size = 40.dp,
                contentDesc = "Stop",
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
                    text = banner.appName,
                    style = MaterialTheme.typography.labelMedium,
                    color = IosBlue
                )
                Text(
                    text = banner.sender,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = banner.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IosCircleActionButton(
                icon = Icons.Filled.Close,
                bg = IosPillSurface,
                size = 34.dp,
                contentDesc = "Dismiss",
                onClick = { hardwareController.dismissNotification(banner.notificationKey) }
            )
        }

        if (banner.canQuickReply) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(IosFieldBg)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (replyText.isEmpty()) {
                        Text(
                            text = "Message",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IosGray
                        )
                    }
                    BasicTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(IosBlue),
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
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (replyText.isNotBlank()) IosBlue else IosPillSurface)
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
                        contentDescription = "Send",
                        tint = if (replyText.isNotBlank()) Color.White else IosGray,
                        modifier = Modifier.size(15.dp)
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(IosOrange.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = IosOrange, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    text = "${alarm.label} • ${alarm.formattedTime}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = "In ${alarm.minutesRemaining} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosOrange
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(IosPillSurface)
                .clickable {
                    hardwareController.triggerHaptic()
                    stateStore.removeActivity(alarm.id)
                }
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text("Dismiss", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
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
            if (nav.turnIconBitmap != null) {
                Image(
                    bitmap = nav.turnIconBitmap.asImageBitmap(),
                    contentDescription = nav.instruction,
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Icon(
                    imageVector = maneuverIcon(nav.maneuver),
                    contentDescription = nav.instruction,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Column {
                Text(
                    text = nav.distanceText,
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                Text(
                    text = nav.instruction,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = IosGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (nav.destination.isNotBlank()) "${nav.etaText} • ${nav.destination}" else nav.etaText,
                    style = TextStyle(fontSize = 12.sp),
                    color = IosGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(IosRedSolid)
                .clickable {
                    hardwareController.triggerHaptic(heavy = true)
                    stateStore.exitNavigation()
                }
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Text("End", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        }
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

    // Authentic iOS Clock Timer Dynamic Island layout: left action circles, right amber label & tabular countdown
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosCircleActionButton(
                icon = if (timer.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                bg = IosOrange.copy(alpha = 0.28f),
                iconTint = IosOrange,
                size = 46.dp,
                contentDesc = if (timer.isPaused) "Resume" else "Pause",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.toggleTimerPause()
                }
            )
            IosCircleActionButton(
                icon = Icons.Filled.Close,
                bg = IosPillSurface,
                iconTint = Color.White,
                size = 46.dp,
                contentDesc = "Cancel",
                onClick = {
                    hardwareController.triggerHaptic(heavy = true)
                    stateStore.stopTimer()
                }
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(IosPillSurface)
                    .clickable {
                        hardwareController.triggerHaptic()
                        stateStore.addOneMinuteToTimer()
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text("+1m", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (timer.isPaused) "Paused" else timer.label,
                style = TextStyle(
                    color = IosOrange,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.padding(bottom = 5.dp)
            )
            Text(
                text = formatSeconds(remainingMs / 1000L),
                style = TextStyle(
                    color = IosOrange,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum"
                )
            )
        }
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IosCircleActionButton(
                icon = Icons.Filled.Flag,
                bg = IosPillSurface,
                iconTint = Color.White,
                size = 44.dp,
                contentDesc = "Lap",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.lapStopwatch()
                }
            )
            IosCircleActionButton(
                icon = if (sw.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                bg = IosOrange.copy(alpha = 0.28f),
                iconTint = IosOrange,
                size = 44.dp,
                contentDesc = if (sw.isPaused) "Start" else "Pause",
                onClick = {
                    hardwareController.triggerHaptic()
                    stateStore.toggleStopwatchPause()
                }
            )
            IosCircleActionButton(
                icon = Icons.Filled.Close,
                bg = IosPillSurface,
                iconTint = Color.White,
                size = 44.dp,
                contentDesc = "Stop",
                onClick = {
                    hardwareController.triggerHaptic(heavy = true)
                    stateStore.stopStopwatch()
                }
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = sw.lastLapText ?: if (sw.isPaused) "Stopwatch Paused" else "Stopwatch",
                style = MaterialTheme.typography.labelMedium,
                color = if (sw.lastLapText != null) IosGray else IosOrange,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatMillisTenths(elapsedMs),
                style = TextStyle(
                    color = IosOrange,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

@Composable
private fun CaptureMinHeightPillContent(
    capture: IslandActivity.CaptureCompleteActivity,
    stateStore: IslandStateStore,
    onCollapse: () -> Unit
) {
    val reveal = remember(capture.id) { Animatable(0f) }
    LaunchedEffect(capture.id) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * -8.dp.toPx()
                },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (capture.isVideo) IosRed else IosGreen)
                )
                Text(
                    text = if (capture.isVideo) "Screen Recording" else "Screenshot",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (capture.isVideo) IosRed else IosGreen
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = if (capture.isVideo) "Recording saved" else "Screenshot saved",
                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(IosGreen.copy(alpha = 0.2f))
                .clickable {
                    stateStore.removeActivity(capture.id)
                    onCollapse()
                }
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * 8.dp.toPx()
                },
            contentAlignment = Alignment.Center
        ) {
            if (capture.thumbnail != null) {
                Image(
                    bitmap = capture.thumbnail.asImageBitmap(),
                    contentDescription = "Capture thumbnail",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = if (capture.isVideo) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                    contentDescription = "Capture saved",
                    tint = IosGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveTaskExpandedContent(
    task: IslandActivity.LiveTaskActivity,
    stateStore: IslandStateStore
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        .background(task.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = liveCategoryIcon(task.category),
                        contentDescription = task.category.label,
                        tint = task.accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IosGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (task.etaText.isNotBlank()) {
                    Text(
                        text = task.etaText,
                        style = TextStyle(
                            color = task.accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                IosCircleActionButton(
                    icon = Icons.Filled.Close,
                    bg = IosPillSurface,
                    size = 32.dp,
                    contentDesc = "Dismiss",
                    onClick = { stateStore.removeActivity(task.id) }
                )
            }
        }
        LinearProgressIndicator(
            progress = { task.progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = task.accentColor,
            trackColor = IosPillSurface,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun BluetoothMinHeightPillContent(bt: IslandActivity.BluetoothDeviceActivity) {
    val reveal = remember(bt.id, bt.deviceName, bt.isConnected) { Animatable(0f) }
    LaunchedEffect(bt.id, bt.deviceName, bt.isConnected) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * -8.dp.toPx()
                }
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Headphones,
                    contentDescription = bt.deviceName,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = bt.deviceName,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (bt.isConnected) "Connected" else "Disconnected",
                    style = TextStyle(fontSize = 11.5.sp),
                    color = IosGray,
                    maxLines = 1
                )
            }
        }
        bt.batteryPercent?.let { pct ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer {
                        alpha = reveal.value
                        translationX = (1f - reveal.value) * 8.dp.toPx()
                    }
            ) {
                CircularProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.size(32.dp),
                    color = if (pct <= 20) IosRed else IosGreen,
                    trackColor = IosPillSurface,
                    strokeWidth = 3.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$pct",
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
private fun MinHeightPopupPillContent(popup: IslandActivity.SystemPopupActivity) {
    val reveal = remember(popup.id, popup.title, popup.subtitle, popup.stateVariant, popup.isPositive) {
        Animatable(0f)
    }
    LaunchedEffect(popup.id, popup.title, popup.subtitle, popup.stateVariant, popup.isPositive) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
        )
    }

    val isRinger = popup.activityType == ActivityType.RINGER_MODE
    val isDndOn = popup.activityType == ActivityType.DND_STATUS && popup.isPositive
    val isHotspotOn = popup.activityType == ActivityType.HOTSPOT_STATUS && popup.isPositive

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * -10.dp.toPx()
                }
        ) {
            when {
                isHotspotOn -> {
                    HotspotChainIcon(
                        color = IosGreen,
                        size = 25.dp
                    )
                }
                isRinger -> {
                    // Authentic iOS Silent/Ring red horizontal capsule badge
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(popup.accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = systemPopupIcon(popup.activityType, popup.stateVariant),
                            contentDescription = popup.title,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                isDndOn -> {
                    // Authentic iOS white circle with purple/indigo crescent moon
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = systemPopupIcon(popup.activityType, popup.stateVariant),
                            contentDescription = popup.title,
                            tint = popup.accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isHotspotOn) popup.accentColor else popup.accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = systemPopupIcon(popup.activityType, popup.stateVariant),
                            contentDescription = popup.title,
                            tint = if (isHotspotOn) Color.White else popup.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!isRinger && !isHotspotOn) {
                Text(
                    text = popup.title,
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val statusText = when {
            isRinger -> popup.title
            popup.batteryPercent != null -> "${popup.batteryPercent}%"
            else -> popup.subtitle
        }
        val statusColor = when {
            isRinger -> popup.accentColor
            popup.isPositive -> popup.accentColor
            else -> IosGray
        }

        Text(
            text = statusText,
            style = TextStyle(
                color = statusColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(end = 4.dp)
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * 10.dp.toPx()
                }
        )
    }
}

@Composable
private fun ChargingWidePillContent(
    popup: IslandActivity.SystemPopupActivity,
    systemState: SystemControlState,
    hardwareController: SystemHardwareController
) {
    val isLowBattery = popup.activityType == ActivityType.LOW_BATTERY
    val pct = (popup.batteryPercent ?: systemState.batteryLevel).coerceIn(0, 100)
    val isCharging = !isLowBattery && popup.isPositive
    val accent = when {
        isLowBattery -> IosRed
        isCharging -> IosGreen
        else -> IosOrange
    }

    val reveal = remember(popup.id, popup.isPositive, pct) { Animatable(0f) }
    LaunchedEffect(popup.id, popup.isPositive, pct) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .then(
                if (isLowBattery) Modifier.clickable { hardwareController.toggleBatterySaver() }
                else Modifier
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = popup.title,
            color = TextPrimary,
            style = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .graphicsLayer {
                    alpha = reveal.value
                    translationX = (1f - reveal.value) * -10.dp.toPx()
                }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.graphicsLayer {
                alpha = reveal.value
                translationX = (1f - reveal.value) * 10.dp.toPx()
            }
        ) {
            Text(
                text = "$pct%",
                color = accent,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
            IosHorizontalBatteryIcon(
                percent = pct,
                isCharging = isCharging,
                fillColor = accent,
                width = 27.dp,
                height = 13.5.dp
            )
        }
    }
}

@Composable
fun IosHorizontalBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    fillColor: Color = IosGreen,
    width: Dp = 27.dp,
    height: Dp = 13.5.dp,
    modifier: Modifier = Modifier
) {
    val targetFraction = (percent.coerceIn(0, 100) / 100f).coerceIn(0.06f, 1f)
    val animatedFill = remember(percent, isCharging) {
        Animatable((targetFraction - 0.28f).coerceAtLeast(0.06f))
    }
    LaunchedEffect(percent, isCharging) {
        animatedFill.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
    }

    val shimmerOffset = if (isCharging) {
        val transition = rememberInfiniteTransition(label = "battery_shimmer")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        ).value
    } else {
        -1f
    }

    Canvas(modifier = modifier.size(width = width + 3.dp, height = height)) {
        val gap = 1.4.dp.toPx()
        val nubWidth = 2.dp.toPx()
        val bodyWidth = size.width - nubWidth - gap
        val bodyHeight = size.height
        if (bodyWidth <= 1f || bodyHeight <= 1f) return@Canvas
        val corner = (bodyHeight * 0.30f).coerceAtLeast(3.dp.toPx())

        // Ambient green charging glow behind the battery shell
        if (isCharging) {
            drawRoundRect(
                color = fillColor.copy(alpha = 0.22f),
                topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()),
                size = Size(bodyWidth + 2.dp.toPx(), bodyHeight + 2.dp.toPx()),
                cornerRadius = CornerRadius(corner + 1.dp.toPx(), corner + 1.dp.toPx())
            )
        }

        // Unfilled battery track
        drawRoundRect(
            color = Color(0xFF3A3A3C).copy(alpha = 0.65f),
            topLeft = Offset.Zero,
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(corner, corner)
        )

        // Subtle outer border matching iOS battery glyph
        drawRoundRect(
            color = if (percent >= 98) fillColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.38f),
            topLeft = Offset.Zero,
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 1.dp.toPx())
        )

        // Animated green / accent fill inside battery
        val fillWidth = (bodyWidth * animatedFill.value).coerceIn(0f, bodyWidth)
        clipRect(left = 0f, top = 0f, right = fillWidth, bottom = bodyHeight) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(corner, corner)
            )
            if (isCharging && shimmerOffset >= -0.35f) {
                val bandWidth = bodyWidth * 0.42f
                val startX = bodyWidth * shimmerOffset - bandWidth * 0.5f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.38f),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = startX + bandWidth
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, bodyHeight)
                )
            }
        }

        // Right-side battery terminal nub
        val nubHeight = bodyHeight * 0.40f
        val nubTop = (bodyHeight - nubHeight) / 2f
        drawRoundRect(
            color = if (percent >= 98 && isCharging) fillColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.45f),
            topLeft = Offset(bodyWidth + gap, nubTop),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(nubWidth, nubWidth)
        )
    }
}

@Composable
private fun FlashlightExpandedContent(
    systemState: SystemControlState,
    hardwareController: SystemHardwareController
) {
    val isOn = systemState.flashlightOn
    var sliderBrightness by remember(systemState.flashlightBrightness) {
        androidx.compose.runtime.mutableFloatStateOf(systemState.flashlightBrightness.coerceIn(0.05f, 1.0f))
    }
    var lastHapticBucket by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val displayFraction = if (isOn) sliderBrightness else 0f
    val pct = if (isOn) (sliderBrightness * 100).roundToInt().coerceIn(1, 100) else 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(214.dp),
        contentAlignment = Alignment.Center
    ) {
        // iOS Flashlight ambient beam cone radiating inside the square Dynamic Island
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isOn) {
                val coneAlpha = (0.12f + 0.24f * displayFraction).coerceIn(0.08f, 0.36f)
                val beamPath = Path().apply {
                    moveTo(size.width * 0.42f, size.height * 0.14f)
                    lineTo(size.width * 0.58f, size.height * 0.14f)
                    lineTo(size.width * 0.92f, size.height * 0.96f)
                    lineTo(size.width * 0.08f, size.height * 0.96f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = coneAlpha),
                            IosTeal.copy(alpha = coneAlpha * 0.45f),
                            Color.Transparent
                        )
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top title + live percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Flashlight",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary
                )
                Text(
                    text = if (isOn) "$pct%" else "Off",
                    style = TextStyle(
                        color = if (isOn) IosTeal else IosGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            // Center iOS vertical draggable/tappable brightness control pill
            Box(
                modifier = Modifier
                    .width(66.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(IosFieldBg)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val raw = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                            val clamped = raw.coerceIn(0.08f, 1.0f)
                            sliderBrightness = clamped
                            hardwareController.triggerHaptic()
                            hardwareController.setFlashlightBrightness(clamped)
                        }
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ ->
                            change.consume()
                            val raw = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            val clamped = raw.coerceIn(0.08f, 1.0f)
                            sliderBrightness = clamped
                            val bucket = (clamped * 10).roundToInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                hardwareController.triggerHaptic()
                            }
                            hardwareController.setFlashlightBrightness(clamped)
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                if (displayFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(displayFraction.coerceIn(0.08f, 1.0f))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White,
                                        Color(0xFFD6F3FF)
                                    )
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = "Flashlight brightness",
                        tint = if (displayFraction > 0.45f) Color(0xFF0A0D14) else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Bottom quick On/Off pill button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isOn) Color.White else IosPillSurface)
                    .clickable { hardwareController.toggleFlashlight() }
                    .padding(horizontal = 22.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isOn) "Turn Off" else "Turn On",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isOn) Color.Black else Color.White
                )
            }
        }
    }
}

@Composable
fun ScreenRecordingRedCircle(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(IosRed)
    )
}

@Composable
fun HotspotChainIcon(
    color: Color,
    size: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        if (s <= 1f) return@Canvas

        // Two clean, interlocking capsule links in the familiar iOS
        // Personal Hotspot silhouette.
        val linkWidth = s * 0.60f
        val linkHeight = s * 0.34f
        val strokeWidth = s * 0.105f
        val corner = CornerRadius(linkHeight / 2f, linkHeight / 2f)
        val centerOffset = s * 0.115f

        rotate(degrees = -42f, pivot = center) {
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - centerOffset - linkWidth / 2f,
                    center.y - centerOffset - linkHeight / 2f),
                size = Size(linkWidth, linkHeight),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x + centerOffset - linkWidth / 2f,
                    center.y + centerOffset - linkHeight / 2f),
                size = Size(linkWidth, linkHeight),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun IosCircleActionButton(
    icon: ImageVector,
    bg: Color,
    contentDesc: String,
    iconTint: Color = Color.White,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(size * 0.5f)
        )
    }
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

fun systemPopupIcon(type: ActivityType, stateVariant: Int = 0): ImageVector = when (type) {
    ActivityType.WIFI_STATUS -> Icons.Filled.Wifi
    ActivityType.VPN_STATUS -> Icons.Filled.VpnKey
    ActivityType.BLUETOOTH_STATUS, ActivityType.BLUETOOTH_DEVICE -> Icons.Filled.Bluetooth
    ActivityType.NFC_STATUS -> Icons.Filled.Nfc
    ActivityType.FLASHLIGHT -> Icons.Filled.FlashlightOn
    ActivityType.ROTATION_LOCK -> Icons.Filled.ScreenLockPortrait
    ActivityType.DEBUGGING_STATUS -> Icons.Filled.DeveloperMode
    ActivityType.RINGER_MODE -> when (stateVariant) {
        2 -> Icons.Filled.NotificationsOff
        1 -> Icons.Filled.Vibration
        else -> Icons.Filled.NotificationsActive
    }
    ActivityType.DND_STATUS -> Icons.Filled.Bedtime
    ActivityType.HOTSPOT_STATUS -> Icons.Filled.WifiTethering
    ActivityType.CHARGING_STATE -> Icons.Filled.BatteryChargingFull
    ActivityType.BATTERY_SAVER -> Icons.Filled.BatterySaver
    ActivityType.LOW_BATTERY -> Icons.Filled.BatteryAlert
    ActivityType.ALARM_PRE_ALERT -> Icons.Filled.Alarm
    else -> Icons.Filled.Check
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
