package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.example.model.ActivityType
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
    val canExpandPrimary = stateStore.isExpandable(primaryActivity)
    val isExpanded = expandedActivityId != null && primaryActivity != null && canExpandPrimary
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

    val isSquareFlashlight = isExpanded &&
        primaryActivity is IslandActivity.SystemPopupActivity &&
        primaryActivity.activityType == ActivityType.FLASHLIGHT
    val isMinHeightPill = isExpanded && isMinHeightExpandedActivity(primaryActivity)
    val isIncomingCallPill = isExpanded &&
        primaryActivity is IslandActivity.CallActivity &&
        primaryActivity.isIncoming
    val isHotspotOnlyCompact = !isExpanded &&
        primaryActivity is IslandActivity.SystemPopupActivity &&
        primaryActivity.activityType == ActivityType.HOTSPOT_STATUS &&
        primaryActivity.isPositive
    val isBatteryCompactPopup = !isExpanded &&
        primaryActivity is IslandActivity.SystemPopupActivity &&
        (primaryActivity.activityType == ActivityType.CHARGING_STATE ||
            primaryActivity.activityType == ActivityType.LOW_BATTERY)
    val isLabeledCompactPopup = !isExpanded &&
        primaryActivity is IslandActivity.SystemPopupActivity &&
        (primaryActivity.activityType == ActivityType.DND_STATUS ||
            primaryActivity.activityType == ActivityType.WIFI_STATUS ||
            primaryActivity.activityType == ActivityType.NFC_STATUS ||
            primaryActivity.activityType == ActivityType.DEBUGGING_STATUS ||
            primaryActivity.activityType == ActivityType.BATTERY_SAVER)

    val baseIdleWidth = (if (isNotchMode) 152.dp else 122.dp) * settings.widthScale
    val hotspotCompactWidth = (if (isNotchMode) 158.dp else 134.dp) * settings.widthScale
    val compactActiveWidth = (if (isNotchMode) 226.dp else 210.dp) * settings.widthScale
    val wideCompactPopupWidth = (if (isNotchMode) 254.dp else 238.dp) * settings.widthScale
    val targetWidth = when {
        isSquareFlashlight -> 214.dp
        isIncomingCallPill -> 346.dp
        isMinHeightPill -> 328.dp
        isExpanded -> 350.dp
        isHotspotOnlyCompact -> hotspotCompactWidth
        isBatteryCompactPopup || isLabeledCompactPopup -> wideCompactPopupWidth
        primaryActivity != null -> compactActiveWidth
        else -> baseIdleWidth
    }

    val animatedWidth = animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isMinHeightPill || isIncomingCallPill) Spring.StiffnessMedium else Spring.StiffnessMediumLow
        ),
        label = "island_width"
    ).value

    val compactHeight = settings.heightDp.dp
    val yOffset = if (isNotchMode) 0.dp else settings.offsetYdp.dp
    val xOffset = settings.offsetXdp.dp

    val shape = if (isNotchMode) {
        Iphone13NotchShape(
            earRadiusDp = if (isExpanded && !isMinHeightPill && !isIncomingCallPill) 12.dp else 10.dp,
            bottomRadiusDp = when {
                isSquareFlashlight -> 44.dp
                isIncomingCallPill -> 28.dp
                isMinHeightPill -> 24.dp
                isExpanded -> 28.dp
                else -> settings.cornerRadiusDp.dp.coerceAtMost(22.dp)
            }
        )
    } else {
        RoundedCornerShape(
            when {
                isSquareFlashlight -> 44.dp
                isIncomingCallPill -> 32.dp
                isMinHeightPill -> 28.dp
                isExpanded -> 28.dp
                else -> settings.cornerRadiusDp.dp
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = yOffset, bottom = 14.dp)
            .offset(x = xOffset),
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
                            dampingRatio = Spring.DampingRatioNoBouncy,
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
                            } else if (primaryActivity != null && canExpandPrimary) {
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
                            } else if (primaryActivity != null && canExpandPrimary) {
                                stateStore.setExpandedActivity(primaryActivity.id)
                            } else {
                                idleBounce = true
                            }
                        }
                    )
                    .testTag("dynamic_island_capsule"),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isExpanded,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(180)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                            (fadeOut(animationSpec = tween(110)) +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(130)))
                    },
                    label = "island_content_transition"
                ) { expanded ->
                    if (expanded) {
                        ExpandedActivityCard(
                            activity = primaryActivity,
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
                            systemState = systemState,
                            isNotchMode = isNotchMode,
                            compactHeight = compactHeight
                        )
                    }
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
    systemState: SystemControlState,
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
        // Clean 2-slot HIG Compact Layout: Left glyph/label + Right indicator/label (no middle crowding)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Call",
                        tint = IosGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    if (primaryActivity.isIncoming) {
                        Text(
                            text = primaryActivity.callerName,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 92.dp)
                        )
                    } else {
                        CompactCallTimerBadge(primaryActivity)
                    }
                }
                is IslandActivity.RecordingActivity -> {
                    if (primaryActivity.mode == RecordingMode.SCREEN) {
                        ScreenRecordingRedCircle(size = 16.dp)
                    } else {
                        AnimatedAudioVisualizer(
                            isPlaying = !primaryActivity.isPaused,
                            barColor = IosRed,
                            barCount = 4,
                            maxHeight = 14.dp
                        )
                    }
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
                            tint = IosGreen,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                is IslandActivity.TimerActivity -> {
                    CompactTimerProgressRing(primaryActivity)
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
                    when (primaryActivity.activityType) {
                        ActivityType.CHARGING_STATE,
                        ActivityType.LOW_BATTERY -> {
                            Text(
                                text = primaryActivity.title,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        ActivityType.HOTSPOT_STATUS -> {
                            HotspotChainIcon(
                                color = if (primaryActivity.isPositive) IosGreen else IosGray,
                                size = 21.dp
                            )
                        }
                        ActivityType.RINGER_MODE -> {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(primaryActivity.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = systemPopupIcon(primaryActivity.activityType, primaryActivity.stateVariant),
                                    contentDescription = primaryActivity.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        ActivityType.DND_STATUS -> {
                            if (primaryActivity.isPositive) {
                                Box(
                                    modifier = Modifier
                                        .size(21.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = systemPopupIcon(primaryActivity.activityType, primaryActivity.stateVariant),
                                        contentDescription = primaryActivity.title,
                                        tint = primaryActivity.accentColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = systemPopupIcon(primaryActivity.activityType, primaryActivity.stateVariant),
                                    contentDescription = primaryActivity.title,
                                    tint = IosGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Do Not Disturb",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 112.dp)
                            )
                        }
                        ActivityType.WIFI_STATUS,
                        ActivityType.NFC_STATUS,
                        ActivityType.DEBUGGING_STATUS,
                        ActivityType.BATTERY_SAVER -> {
                            Icon(
                                imageVector = systemPopupIcon(primaryActivity.activityType, primaryActivity.stateVariant),
                                contentDescription = primaryActivity.title,
                                tint = primaryActivity.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            val compactLabel = when (primaryActivity.activityType) {
                                ActivityType.DEBUGGING_STATUS -> "ADB"
                                ActivityType.BATTERY_SAVER -> "Low Power"
                                else -> primaryActivity.title
                            }
                            Text(
                                text = compactLabel,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 92.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = systemPopupIcon(primaryActivity.activityType, primaryActivity.stateVariant),
                                contentDescription = primaryActivity.title,
                                tint = primaryActivity.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right compact indicator + Privacy Dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // The iOS hotspot capsule is intentionally just the green chain glyph
            // on the left, with the rest of the black Dynamic Island left empty.
            if (!(primaryActivity is IslandActivity.SystemPopupActivity &&
                    primaryActivity.activityType == ActivityType.HOTSPOT_STATUS &&
                    primaryActivity.isPositive)
            ) {
                PrivacyDotsIndicator(privacyStatus = privacyStatus)
            }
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
                is IslandActivity.NotificationBannerActivity -> {
                    Text(
                        text = primaryActivity.sender,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 96.dp)
                    )
                }
                is IslandActivity.SystemPopupActivity -> {
                    if (primaryActivity.activityType == ActivityType.CHARGING_STATE ||
                        primaryActivity.activityType == ActivityType.LOW_BATTERY
                    ) {
                        val isLow = primaryActivity.activityType == ActivityType.LOW_BATTERY
                        val pct = primaryActivity.batteryPercent ?: systemState.batteryLevel
                        val accent = when {
                            isLow -> IosRed
                            primaryActivity.isPositive -> IosGreen
                            else -> IosOrange
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "$pct%",
                                color = if (isLow || primaryActivity.isPositive) accent else IosGray,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            IosHorizontalBatteryIcon(
                                percent = pct,
                                isCharging = !isLow && primaryActivity.isPositive,
                                fillColor = accent,
                                width = 24.dp,
                                height = 12.dp
                            )
                        }
                    } else if (primaryActivity.activityType == ActivityType.HOTSPOT_STATUS) {
                        if (!primaryActivity.isPositive) {
                            Text(
                                text = "Off",
                                color = IosGray,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                    } else {
                        val rightText = when {
                            primaryActivity.activityType == ActivityType.FLASHLIGHT -> {
                                if (systemState.flashlightOn) "${(systemState.flashlightBrightness * 100).toInt().coerceIn(1, 100)}%" else "Off"
                            }
                            primaryActivity.activityType == ActivityType.RINGER_MODE -> primaryActivity.title
                            primaryActivity.activityType == ActivityType.DND_STATUS -> {
                                if (primaryActivity.isPositive) "On" else "Off"
                            }
                            primaryActivity.batteryPercent != null -> "${primaryActivity.batteryPercent}%"
                            else -> primaryActivity.subtitle
                        }
                        val rightPositive = if (primaryActivity.activityType == ActivityType.FLASHLIGHT) {
                            systemState.flashlightOn
                        } else {
                            primaryActivity.isPositive
                        }
                        Text(
                            text = rightText,
                            color = if (rightPositive) primaryActivity.accentColor else IosGray,
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp)
                        )
                    }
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
            }
        }
    }
}

private fun isMinHeightExpandedActivity(activity: IslandActivity?): Boolean = when (activity) {
    is IslandActivity.BluetoothDeviceActivity -> true
    is IslandActivity.CaptureCompleteActivity -> true
    is IslandActivity.SystemPopupActivity -> activity.activityType != ActivityType.FLASHLIGHT
    else -> false
}

@Composable
private fun CompactTimerProgressRing(timer: IslandActivity.TimerActivity) {
    var remMs by remember(timer.endTimeMs, timer.isPaused, timer.remainingWhenPausedMs) {
        mutableLongStateOf(
            if (timer.isPaused) timer.remainingWhenPausedMs
            else (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        )
    }
    LaunchedEffect(timer.endTimeMs, timer.isPaused) {
        if (!timer.isPaused) {
            while (true) {
                remMs = (timer.endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
                delay(500L)
            }
        }
    }
    val progress = (remMs.toFloat() / timer.totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    CircularProgressIndicator(
        progress = { progress },
        modifier = Modifier.size(16.dp),
        color = IosOrange,
        trackColor = IosOrange.copy(alpha = 0.24f),
        strokeWidth = 2.4.dp,
        strokeCap = StrokeCap.Round
    )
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
                if (activity.mode == RecordingMode.SCREEN) {
                    ScreenRecordingRedCircle(size = 18.dp)
                } else {
                    AnimatedAudioVisualizer(
                        isPlaying = !activity.isPaused,
                        barColor = IosRed,
                        barCount = 4,
                        maxHeight = 14.dp
                    )
                }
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
                if (activity.activityType == ActivityType.HOTSPOT_STATUS) {
                    HotspotChainIcon(
                        color = if (activity.isPositive) IosGreen else IosGray,
                        size = 18.dp
                    )
                } else {
                    Icon(
                        imageVector = systemPopupIcon(activity.activityType, activity.stateVariant),
                        contentDescription = activity.title,
                        tint = activity.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
