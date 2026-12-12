package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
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
import com.example.R
import com.example.data.IslandStateStore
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
import com.example.ui.theme.IosYellow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun ExpandedActivityCard(
    activity: IslandActivity?,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController,
    onCollapse: () -> Unit,
    onRequestTextInputFocus: (Boolean) -> Unit
) {
    if (activity == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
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
            is IslandActivity.CaptureCompleteActivity -> CaptureExpandedContent(activity, stateStore, onCollapse)
            is IslandActivity.LiveTaskActivity -> LiveTaskExpandedContent(activity, stateStore)
            is IslandActivity.BluetoothDeviceActivity -> BluetoothDeviceExpandedContent(activity)
            is IslandActivity.SystemPopupActivity -> SystemPopupExpandedContent(activity, hardwareController)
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
                Icon(
                    imageVector = if (rec.mode == RecordingMode.SCREEN) Icons.Filled.Videocam else Icons.Filled.Mic,
                    contentDescription = rec.mode.label,
                    tint = IosRed,
                    modifier = Modifier.size(22.dp)
                )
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
            AnimatedAudioVisualizer(
                isPlaying = !rec.isPaused,
                barColor = IosRed,
                barCount = 4,
                maxHeight = 18.dp
            )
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
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(IosGreen.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                if (nav.turnIconBitmap != null) {
                    Image(
                        bitmap = nav.turnIconBitmap.asImageBitmap(),
                        contentDescription = nav.instruction,
                        modifier = Modifier.size(32.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = maneuverIcon(nav.maneuver),
                        contentDescription = nav.instruction,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Column {
                Text(
                    text = nav.distanceText,
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                Text(
                    text = nav.instruction,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (nav.destination.isNotBlank()) "${nav.etaText} • ${nav.destination}" else nav.etaText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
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

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (timer.isPaused) "${timer.label} Paused" else timer.label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = IosOrange
            )
            Text(
                text = formatSeconds(remainingMs / 1000L),
                style = TextStyle(
                    color = IosOrange,
                    fontSize = 30.sp,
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
private fun CaptureExpandedContent(
    capture: IslandActivity.CaptureCompleteActivity,
    stateStore: IslandStateStore,
    onCollapse: () -> Unit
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
                    contentDescription = "Capture thumbnail",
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
                        .background(IosGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (capture.isVideo) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                        contentDescription = "Capture saved",
                        tint = IosGreen
                    )
                }
            }
            Column {
                Text(
                    text = if (capture.isVideo) "Screen Recording Saved" else "Screenshot Saved",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = "Saved to ${capture.folderName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IosCircleActionButton(
            icon = Icons.Filled.Check,
            bg = IosGreen.copy(alpha = 0.22f),
            iconTint = IosGreen,
            size = 38.dp,
            contentDesc = "Done",
            onClick = {
                stateStore.removeActivity(capture.id)
                onCollapse()
            }
        )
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
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(IosPillSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Headphones, contentDescription = bt.deviceName, tint = Color.White)
            }
            Column {
                Text(
                    text = if (bt.isConnected) "Connected" else "Disconnected",
                    style = MaterialTheme.typography.labelMedium,
                    color = IosGray
                )
                Text(
                    text = bt.deviceName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }
        }
        bt.batteryPercent?.let { pct ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp)) {
                CircularProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.size(40.dp),
                    color = if (pct <= 20) IosRed else IosGreen,
                    trackColor = IosPillSurface,
                    strokeWidth = 3.5.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$pct",
                    style = TextStyle(
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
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
                    .background(popup.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = systemPopupIcon(popup.activityType),
                    contentDescription = popup.title,
                    tint = popup.accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column {
                Text(
                    text = popup.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = popup.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (popup.activityType == ActivityType.LOW_BATTERY) IosRed else IosGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        when {
            popup.activityType == ActivityType.LOW_BATTERY -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(IosYellow)
                        .clickable { hardwareController.toggleBatterySaver() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Low Power Mode",
                        color = Color.Black,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
            popup.batteryPercent != null -> {
                Text(
                    text = "${popup.batteryPercent}%",
                    style = TextStyle(
                        color = popup.accentColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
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

fun systemPopupIcon(type: ActivityType): ImageVector = when (type) {
    ActivityType.WIFI_STATUS -> Icons.Filled.Wifi
    ActivityType.VPN_STATUS -> Icons.Filled.VpnKey
    ActivityType.BLUETOOTH_STATUS, ActivityType.BLUETOOTH_DEVICE -> Icons.Filled.Bluetooth
    ActivityType.NFC_STATUS -> Icons.Filled.Nfc
    ActivityType.FLASHLIGHT -> Icons.Filled.FlashlightOn
    ActivityType.ROTATION_LOCK -> Icons.Filled.ScreenLockPortrait
    ActivityType.DEBUGGING_STATUS -> Icons.Filled.DeveloperMode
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
