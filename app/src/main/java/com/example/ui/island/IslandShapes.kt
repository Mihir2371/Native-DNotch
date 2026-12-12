package com.example.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.PrivacyStatus
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraEmerald
import com.example.ui.theme.AuraOrange

/**
 * Custom iPhone 13-style Notch shape designed to cleanly mask waterdroplet / punch-hole cutouts:
 * Flat top edge with smooth concave top ears curving into a rounded bottom capsule.
 */
class Iphone13NotchShape(
    private val earRadiusDp: Dp = 10.dp,
    private val bottomRadiusDp: Dp = 20.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val ear = with(density) { earRadiusDp.toPx() }.coerceAtMost(size.width * 0.14f)
        val br = with(density) { bottomRadiusDp.toPx() }
            .coerceAtMost((size.width - ear * 2f) * 0.45f)
            .coerceAtMost(size.height * 0.7f)

        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            // Right top ear curving inward
            cubicTo(
                size.width - ear * 0.45f, 0f,
                size.width - ear, ear * 0.35f,
                size.width - ear, ear
            )
            // Right side down to bottom corner
            lineTo(size.width - ear, size.height - br)
            // Bottom-right corner
            cubicTo(
                size.width - ear, size.height,
                size.width - ear - br * 0.45f, size.height,
                size.width - ear - br, size.height
            )
            // Bottom edge
            lineTo(ear + br, size.height)
            // Bottom-left corner
            cubicTo(
                ear + br * 0.45f, size.height,
                ear, size.height,
                ear, size.height - br
            )
            // Left side up to top ear
            lineTo(ear, ear)
            // Left top ear curving outward to top-left
            cubicTo(
                ear, ear * 0.35f,
                ear * 0.45f, 0f,
                0f, 0f
            )
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun AnimatedAudioVisualizer(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    maxHeight: Dp = 16.dp
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val fractions = List(barCount) { idx ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = if (isPlaying) 1.0f else 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 360 + idx * 110,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq_bar_$idx"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        fractions.forEach { anim ->
            val h = maxHeight * (if (isPlaying) anim.value else 0.25f)
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h.coerceAtLeast(4.dp))
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun PrivacyDotsIndicator(
    privacyStatus: PrivacyStatus,
    modifier: Modifier = Modifier
) {
    if (!privacyStatus.hasAny) return
    val pulseTransition = rememberInfiniteTransition(label = "privacy_pulse")
    val alpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "privacy_alpha"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (privacyStatus.micActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AuraOrange.copy(alpha = alpha))
            )
        }
        if (privacyStatus.cameraActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AuraEmerald.copy(alpha = alpha))
            )
        }
        if (privacyStatus.locationActive) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AuraCyan.copy(alpha = alpha))
            )
        }
    }
}
