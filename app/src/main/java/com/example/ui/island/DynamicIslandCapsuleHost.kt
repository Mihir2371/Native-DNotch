package com.example.ui.island

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IslandStateStore
import com.example.data.SystemControlState
import com.example.model.IslandActivity
import com.example.model.IslandSettings
import com.example.model.IslandStyleMode
import com.example.model.PrivacyStatus
import com.example.model.RecordingMode
import com.example.system.SystemHardwareController
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGray
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosPillSurface
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosRed
import com.example.ui.theme.IslandPitchBlack
import com.example.ui.theme.IslandRimGlow
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandCapsuleHost(
    settings: IslandSettings,
    activities: List<IslandActivity>,
    expandedActivityId: String?,
    privacyStatus: PrivacyStatus,
    systemState: SystemControlState,
    stateStore: IslandStateStore,
    hardwareController: SystemHardwareController,
    onRequestTextInputFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryActivity = activities.firstOrNull { it.id == expandedActivityId } ?: activities.firstOrNull()
    val isExpanded = expandedActivityId != null && primaryActivity != null
    val isNotchMode = settings.styleMode == IslandStyleMode.IPHONE_13_NOTCH

    val maxBubbles = settings.splitBubbleMode.maxBubbles
    val secondaryBubbles = if (!isExpanded && activities.size > 1 && maxBubbles > 1) {
        activities.drop(1).take(maxBubbles - 1)
    } else {
        emptyList()
    }

    var idleBounce by remember { mutableStateOf(false) }
    LaunchedEffect(idleBounce) {
        if (idleBounce) {
            delay(180L)
            idleBounce = false
        }
    }
    val bounceScale by animateFloatAsState(
        targetValue = if (idleBounce) 1.05f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "idle_bounce"
    )

    val baseIdleWidth = (if (isNotchMode) 152.dp else 122.dp) * settings.widthScale
    val compactActiveWidth = (if (isNotchMode) 226.dp else 210.dp) * settings.widthScale
    val targetWidth = when {
        isExpanded -> 360.dp
        primaryActivity != null -> compactActiveWidth
        else -> baseIdleWidth
    }

    val animatedWidth = animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "island_width"
    ).value

    val compactHeight = settings.heightDp.dp
    val yOffset = if (isNotchMode) 0.dp else settings.offsetYdp.dp
    val xOffset = settings.offsetXdp.dp

    val shape = if (isNotchMode) {
        Iphone13NotchShape(
            earRadiusDp = if (isExpanded) 12.dp else 10.dp,
            bottomRadiusDp = if (isExpanded) 32.dp else settings.cornerRadiusDp.dp.coerceAtMost(22.dp)
        )
    } else {
        RoundedCornerShape(if (isExpanded) 34.dp else settings.cornerRadiusDp.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset(x = xOffset, y = yOffset),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left split satellite bubble (Triple mode when 3 activities are active)
            AnimatedVisibility(
                visible = secondaryBubbles.size >= 2,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                secondaryBubbles.getOrNull(1)?.let { leftBubble ->
                    SatelliteActivityBubble(
                        activity = leftBubble,
                        heightDp = compactHeight,
                        onClick = {
                            if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic()
                            stateStore.setExpandedActivity(leftBubble.id)
                        }
                    )
                }
            }

            // Main Dynamic Island / iPhone 13 Notch Capsule
            Box(
                modifier = Modifier
                    .scale(bounceScale)
                    .width(animatedWidth)
                    .widthIn(max = 382.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .shadow(elevation = if (isNotchMode) 6.dp else 14.dp, shape = shape)
                    .clip(shape)
                    .background(IslandPitchBlack)
                    .then(
                        if (!isNotchMode) {
                            Modifier.border(0.6.dp, IslandRimGlow, shape)
                        } else {
                            Modifier
                        }
                    )
                    .combinedClickable(
                        onClick = {
                            if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic()
                            if (isExpanded) {
                                onRequestTextInputFocus(false)
                                stateStore.setExpandedActivity(null)
                            } else if (primaryActivity != null) {
                                stateStore.setExpandedActivity(primaryActivity.id)
                            } else {
                                idleBounce = true
                            }
                        },
                        onLongClick = {
                            if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic(heavy = true)
                            if (isExpanded) {
                                onRequestTextInputFocus(false)
                                stateStore.setExpandedActivity(null)
                            } else if (primaryActivity != null) {
                                stateStore.setExpandedActivity(primaryActivity.id)
                            } else {
                                idleBounce = true
                            }
                        }
                    )
                    .testTag("dynamic_island_capsule"),
                contentAlignment = Alignment.Center
            ) {
                if (isExpanded) {
                    ExpandedActivityCard(
                        activity = primaryActivity,
                        stateStore = stateStore,
                        hardwareController = hardwareController,
                        onCollapse = {
                            onRequestTextInputFocus(false)
                            stateStore.setExpandedActivity(null)
                        },
                        onRequestTextInputFocus = onRequestTextInputFocus
                    )
                } else {
                    CompactIslandContent(
                        primaryActivity = primaryActivity,
                        privacyStatus = privacyStatus,
                        isNotchMode = isNotchMode,
                        compactHeight = compactHeight
                    )
                }
            }

            // Right split satellite bubble (Dual & Triple modes)
            AnimatedVisibility(
                visible = secondaryBubbles.isNotEmpty(),
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                secondaryBubbles.firstOrNull()?.let { rightBubble ->
                    SatelliteActivityBubble(
                        activity = rightBubble,
                        heightDp = compactHeight,
                        onClick = {
                            if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic()
                            stateStore.setExpandedActivity(rightBubble.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    primaryActivity: IslandActivity?,
    privacyStatus: PrivacyStatus,
    isNotchMode: Boolean,
    compactHeight: Dp
) {
    val horizontalPad = if (isNotchMode) 16.dp else 12.dp

    if (primaryActivity == null) {
        // Idle Dynamic Island / iPhone 13 Notch with camera sensor cutout + iOS privacy dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(compactHeight)
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isNotchMode) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF151820))
                )
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrivacyDotsIndicator(privacyStatus = privacyStatus)
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0D14))
                        .border(0.9.dp, Color(0xFF1A202E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF132238))
                    )
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(compactHeight)
            .padding(horizontal = horizontalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left compact glyph / artwork
        when (primaryActivity) {
            is IslandActivity.MediaActivity -> {
                if (primaryActivity.artwork != null) {
                    Image(
                        bitmap = primaryActivity.artwork.asImageBitmap(),
                        contentDescription = "Album art",
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_album_cover),
                        contentDescription = "Album art",
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            is IslandActivity.CallActivity -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Call",
                        tint = IosGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    if (!primaryActivity.isIncoming) {
                        CompactCallTimerBadge(primaryActivity)
                    }
                }
            }
            is IslandActivity.RecordingActivity -> {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(IosRed)
                )
            }
            is IslandActivity.NavigationActivity -> {
                if (primaryActivity.turnIconBitmap != null) {
                    Image(
                        bitmap = primaryActivity.turnIconBitmap.asImageBitmap(),
                        contentDescription = "Turn direction",
                        modifier = Modifier.size(18.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = maneuverIcon(primaryActivity.maneuver),
                        contentDescription = primaryActivity.instruction,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            is IslandActivity.TimerActivity -> {
                Icon(
                    imageVector = Icons.Filled.HourglassBottom,
                    contentDescription = "Timer",
                    tint = IosOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Stopwatch",
                    tint = IosOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.LiveTaskActivity -> {
                Icon(
                    imageVector = liveCategoryIcon(primaryActivity.category),
                    contentDescription = primaryActivity.category.label,
                    tint = primaryActivity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.AlarmCountdownActivity -> {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = "Alarm",
                    tint = IosOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = "Bluetooth Device",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.CaptureCompleteActivity -> {
                Icon(
                    imageVector = if (primaryActivity.isVideo) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                    contentDescription = "Capture",
                    tint = IosGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.NotificationBannerActivity -> {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notification",
                    tint = IosBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.SystemPopupActivity -> {
                Icon(
                    imageVector = systemPopupIcon(primaryActivity.activityType),
                    contentDescription = primaryActivity.title,
                    tint = primaryActivity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Center concise iOS text
        Text(
            text = when (primaryActivity) {
                is IslandActivity.CallActivity -> if (primaryActivity.isIncoming) primaryActivity.callerName else ""
                is IslandActivity.TimerActivity -> "Timer"
                else -> primaryActivity.badgeTitle
            },
            color = if (primaryActivity is IslandActivity.TimerActivity) IosOrange else TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )

        // Right compact indicator + Privacy Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PrivacyDotsIndicator(privacyStatus = privacyStatus)
            when (primaryActivity) {
                is IslandActivity.MediaActivity -> {
                    AnimatedAudioVisualizer(
                        isPlaying = primaryActivity.isPlaying,
                        barColor = IosPink,
                        barCount = 5,
                        maxHeight = 14.dp
                    )
                }
                is IslandActivity.CallActivity -> {
                    if (primaryActivity.isIncoming) {
                        Text(
                            text = "Incoming",
                            color = IosGreen,
                            style = MaterialTheme.typography.labelSmall
                        )
                    } else {
                        AnimatedAudioVisualizer(
                            isPlaying = true,
                            barColor = IosGreen,
                            barCount = 5,
                            maxHeight = 14.dp
                        )
                    }
                }
                is IslandActivity.NavigationActivity -> {
                    Text(
                        text = primaryActivity.distanceText,
                        color = IosGreen,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                is IslandActivity.TimerActivity -> {
                    CompactTimerBadge(primaryActivity)
                }
                is IslandActivity.StopwatchActivity -> {
                    CompactStopwatchBadge(primaryActivity)
                }
                is IslandActivity.LiveTaskActivity -> {
                    CircularProgressIndicator(
                        progress = { primaryActivity.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(17.dp),
                        color = primaryActivity.accentColor,
                        trackColor = IosPillSurface,
                        strokeWidth = 2.4.dp,
                        strokeCap = StrokeCap.Round
                    )
                }
                is IslandActivity.BluetoothDeviceActivity -> {
                    primaryActivity.batteryPercent?.let { pct ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.size(14.dp),
                                color = if (pct <= 20) IosRed else IosGreen,
                                trackColor = IosPillSurface,
                                strokeWidth = 2.2.dp,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "$pct%",
                                color = IosGreen,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
                is IslandActivity.SystemPopupActivity -> {
                    val rightText = primaryActivity.batteryPercent?.let { "$it%" } ?: primaryActivity.subtitle
                    Text(
                        text = rightText,
                        color = if (primaryActivity.isPositive) primaryActivity.accentColor else IosGray,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is IslandActivity.AlarmCountdownActivity -> {
                    Text(
                        text = "in ${primaryActivity.minutesRemaining}m",
                        color = IosOrange,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
                    )
                }
                is IslandActivity.CaptureCompleteActivity -> {
                    Text(
                        text = "Saved",
                        color = IosGreen,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                is IslandActivity.RecordingActivity -> {
                    CompactRecordingBadge(primaryActivity)
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun CompactCallTimerBadge(call: IslandActivity.CallActivity) {
    var elapsedSec by remember(call.startedAtMs) {
        mutableLongStateOf(((System.currentTimeMillis() - call.startedAtMs) / 1000L).coerceAtLeast(0L))
    }
    LaunchedEffect(call.startedAtMs) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - call.startedAtMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    Text(
        text = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60),
        color = IosGreen,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    )
}

@Composable
private fun CompactRecordingBadge(rec: IslandActivity.RecordingActivity) {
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
        }
    }
    Text(
        text = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60),
        color = IosRed,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    )
}

@Composable
private fun CompactTimerBadge(timer: IslandActivity.TimerActivity) {
    var remSec by remember(timer.endTimeMs, timer.isPaused, timer.remainingWhenPausedMs) {
        mutableLongStateOf(
            (if (timer.isPaused) timer.remainingWhenPausedMs else (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)) / 1000L
        )
    }
    LaunchedEffect(timer.endTimeMs, timer.isPaused) {
        if (!timer.isPaused) {
            while (true) {
                remSec = (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L
                delay(500L)
            }
        }
    }
    Text(
        text = "%02d:%02d".format(remSec / 60, remSec % 60),
        color = IosOrange,
        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    )
}

@Composable
private fun CompactStopwatchBadge(sw: IslandActivity.StopwatchActivity) {
    var elapsedSec by remember(sw.startedAtMs, sw.isPaused, sw.accumulatedMs) {
        mutableLongStateOf(
            (if (sw.isPaused) sw.accumulatedMs else sw.accumulatedMs + (System.currentTimeMillis() - sw.startedAtMs).coerceAtLeast(0L)) / 1000L
        )
    }
    LaunchedEffect(sw.startedAtMs, sw.isPaused, sw.accumulatedMs) {
        if (!sw.isPaused) {
            while (true) {
                elapsedSec = (sw.accumulatedMs + (System.currentTimeMillis() - sw.startedAtMs).coerceAtLeast(0L)) / 1000L
                delay(500L)
            }
        }
    }
    Text(
        text = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60),
        color = IosOrange,
        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    )
}

@Composable
private fun SatelliteActivityBubble(
    activity: IslandActivity,
    heightDp: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(heightDp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(IslandPitchBlack)
            .border(0.6.dp, IslandRimGlow, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (activity) {
            is IslandActivity.MediaActivity -> {
                AnimatedAudioVisualizer(
                    isPlaying = activity.isPlaying,
                    barColor = IosPink,
                    barCount = 4,
                    maxHeight = 14.dp
                )
            }
            is IslandActivity.LiveTaskActivity -> {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { activity.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(22.dp),
                        color = activity.accentColor,
                        trackColor = IosPillSurface,
                        strokeWidth = 2.2.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Icon(
                        imageVector = liveCategoryIcon(activity.category),
                        contentDescription = activity.category.label,
                        tint = activity.accentColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            is IslandActivity.CallActivity -> {
                Icon(Icons.Filled.Call, contentDescription = "Call", tint = IosGreen, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.RecordingActivity -> {
                Icon(
                    imageVector = if (activity.mode == RecordingMode.SCREEN) Icons.Filled.Videocam else Icons.Filled.Mic,
                    contentDescription = "Recording",
                    tint = IosRed,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.NavigationActivity -> {
                Icon(
                    imageVector = maneuverIcon(activity.maneuver),
                    contentDescription = activity.instruction,
                    tint = IosGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.TimerActivity -> {
                Icon(
                    imageVector = Icons.Filled.HourglassBottom,
                    contentDescription = "Timer",
                    tint = IosOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Stopwatch",
                    tint = IosOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.AlarmCountdownActivity -> {
                Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = IosOrange, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                Icon(Icons.Filled.Headphones, contentDescription = "Bluetooth", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.NotificationBannerActivity -> {
                Icon(Icons.Filled.Notifications, contentDescription = "Notification", tint = IosBlue, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.CaptureCompleteActivity -> {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = "Capture", tint = IosGreen, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.SystemPopupActivity -> {
                Icon(
                    imageVector = systemPopupIcon(activity.activityType),
                    contentDescription = activity.title,
                    tint = activity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
