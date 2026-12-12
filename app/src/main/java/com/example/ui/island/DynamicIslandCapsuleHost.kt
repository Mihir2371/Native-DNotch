package com.example.ui.island

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraOrange
import com.example.ui.theme.AuraRed
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.IslandPitchBlack
import com.example.ui.theme.IslandRimGlow
import com.example.ui.theme.TextPrimary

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
    val isExpanded = expandedActivityId != null
    val isNotchMode = settings.styleMode == IslandStyleMode.IPHONE_13_NOTCH

    val maxBubbles = settings.splitBubbleMode.maxBubbles
    val secondaryBubbles = if (!isExpanded && activities.size > 1 && maxBubbles > 1) {
        activities.drop(1).take(maxBubbles - 1)
    } else {
        emptyList()
    }

    val baseIdleWidth = (if (isNotchMode) 152.dp else 124.dp) * settings.widthScale
    val compactActiveWidth = (if (isNotchMode) 224.dp else 206.dp) * settings.widthScale
    val targetWidth = when {
        isExpanded -> 356.dp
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
            bottomRadiusDp = if (isExpanded) 28.dp else settings.cornerRadiusDp.dp.coerceAtMost(22.dp)
        )
    } else {
        RoundedCornerShape(if (isExpanded) 30.dp else settings.cornerRadiusDp.dp)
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
            if (secondaryBubbles.size >= 2) {
                SatelliteActivityBubble(
                    activity = secondaryBubbles[1],
                    heightDp = compactHeight,
                    onClick = {
                        if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic()
                        stateStore.setExpandedActivity(secondaryBubbles[1].id)
                    }
                )
            }

            // Main Dynamic Island / iPhone 13 Notch Capsule
            Box(
                modifier = Modifier
                    .width(animatedWidth)
                    .widthIn(max = 380.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .shadow(elevation = if (isNotchMode) 6.dp else 12.dp, shape = shape)
                    .clip(shape)
                    .background(IslandPitchBlack)
                    .then(
                        if (!isNotchMode) {
                            Modifier.border(0.8.dp, IslandRimGlow, shape)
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
                            } else {
                                stateStore.setExpandedActivity(primaryActivity?.id ?: "shortcuts_panel")
                            }
                        },
                        onLongClick = {
                            if (settings.hapticFeedbackEnabled) hardwareController.triggerHaptic(heavy = true)
                            stateStore.setExpandedActivity(
                                if (isExpanded) null else (primaryActivity?.id ?: "shortcuts_panel")
                            )
                        }
                    )
                    .testTag("dynamic_island_capsule"),
                contentAlignment = Alignment.Center
            ) {
                if (isExpanded) {
                    ExpandedActivityCard(
                        activity = if (expandedActivityId == "shortcuts_panel") null else primaryActivity,
                        shortcuts = settings.enabledShortcuts,
                        systemState = systemState,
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
    compactHeight: androidx.compose.ui.unit.Dp
) {
    val horizontalPad = if (isNotchMode) 16.dp else 12.dp

    if (primaryActivity == null) {
        // Idle capsule / iPhone 13 Notch with subtle camera lens ring + iOS privacy dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(compactHeight)
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isNotchMode) {
                // Speaker slit + camera lens aesthetic for waterdroplet mask
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1A1E29))
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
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
                        .background(Color(0xFF111520))
                        .border(1.dp, Color(0xFF1F273B), CircleShape)
                )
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
        // Left compact icon / album art
        when (primaryActivity) {
            is IslandActivity.MediaActivity -> {
                if (primaryActivity.artwork != null) {
                    Image(
                        bitmap = primaryActivity.artwork.asImageBitmap(),
                        contentDescription = "Media art",
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_album_cover),
                        contentDescription = "Media art",
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            is IslandActivity.CallActivity -> {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Call",
                    tint = primaryActivity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.RecordingActivity -> {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(AuraRed)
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
                        tint = AuraEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            is IslandActivity.TimerActivity -> {
                Icon(
                    imageVector = Icons.Filled.HourglassBottom,
                    contentDescription = "Timer",
                    tint = AuraOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Stopwatch",
                    tint = primaryActivity.accentColor,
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
                    tint = AuraOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = "Bluetooth",
                    tint = primaryActivity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.CaptureCompleteActivity -> {
                Icon(
                    imageVector = if (primaryActivity.isVideo) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                    contentDescription = "Capture",
                    tint = AuraViolet,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.NotificationBannerActivity -> {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notification",
                    tint = primaryActivity.accentColor,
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

        // Center concise title
        Text(
            text = primaryActivity.badgeTitle,
            color = TextPrimary,
            fontSize = 12.sp,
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
                        barColor = primaryActivity.accentColor,
                        maxHeight = 14.dp
                    )
                }
                is IslandActivity.CallActivity -> {
                    AnimatedAudioVisualizer(
                        isPlaying = true,
                        barColor = AuraEmerald,
                        maxHeight = 14.dp
                    )
                }
                is IslandActivity.NavigationActivity -> {
                    Text(
                        text = primaryActivity.distanceText,
                        color = AuraEmerald,
                        style = MaterialTheme.typography.labelSmall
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
                        modifier = Modifier.size(16.dp),
                        color = primaryActivity.accentColor,
                        trackColor = Color(0xFF283044),
                        strokeWidth = 2.2.dp
                    )
                }
                is IslandActivity.BluetoothDeviceActivity -> {
                    primaryActivity.batteryPercent?.let {
                        Text("$it%", color = AuraEmerald, style = MaterialTheme.typography.labelSmall)
                    }
                }
                is IslandActivity.SystemPopupActivity -> {
                    primaryActivity.batteryPercent?.let {
                        Text("$it%", color = primaryActivity.accentColor, style = MaterialTheme.typography.labelSmall)
                    }
                }
                is IslandActivity.RecordingActivity -> {
                    Text(
                        text = if (primaryActivity.isPaused) "PAUSED" else "REC",
                        color = AuraRed,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                else -> {}
            }
        }
    }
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
        color = AuraOrange,
        style = MaterialTheme.typography.labelSmall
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
        color = sw.accentColor,
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
private fun SatelliteActivityBubble(
    activity: IslandActivity,
    heightDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(heightDp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(IslandPitchBlack)
            .border(0.8.dp, IslandRimGlow, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (activity) {
            is IslandActivity.MediaActivity -> {
                AnimatedAudioVisualizer(
                    isPlaying = activity.isPlaying,
                    barColor = activity.accentColor,
                    barCount = 3,
                    maxHeight = 14.dp
                )
            }
            is IslandActivity.LiveTaskActivity -> {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { activity.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(22.dp),
                        color = activity.accentColor,
                        trackColor = Color(0xFF242B3A),
                        strokeWidth = 2.2.dp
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
                Icon(Icons.Filled.Call, contentDescription = "Call", tint = AuraEmerald, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.RecordingActivity -> {
                Icon(
                    imageVector = if (activity.mode == RecordingMode.SCREEN) Icons.Filled.Videocam else Icons.Filled.Mic,
                    contentDescription = "Recording",
                    tint = AuraRed,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.NavigationActivity -> {
                Icon(
                    imageVector = maneuverIcon(activity.maneuver),
                    contentDescription = activity.instruction,
                    tint = AuraEmerald,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.TimerActivity -> {
                Icon(
                    imageVector = Icons.Filled.HourglassBottom,
                    contentDescription = "Timer",
                    tint = AuraOrange,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Stopwatch",
                    tint = activity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.AlarmCountdownActivity -> {
                Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = AuraOrange, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                Icon(Icons.Filled.Headphones, contentDescription = "Bluetooth", tint = activity.accentColor, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.NotificationBannerActivity -> {
                Icon(Icons.Filled.Notifications, contentDescription = "Alert", tint = activity.accentColor, modifier = Modifier.size(16.dp))
            }
            is IslandActivity.CaptureCompleteActivity -> {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = "Capture", tint = AuraViolet, modifier = Modifier.size(16.dp))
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
