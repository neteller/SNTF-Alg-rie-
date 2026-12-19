package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings

/**
 * Minimalist animated sky/night theme toggle inspired by the attached reference shots:
 * - Day: vibrant sky-blue pill, warm peach sun on the left with 3 crisp white cloud streaks.
 * - Night: deep slate-navy pill, twinkling white stars on the left, warm cream crescent moon with craters on the right.
 */
@Composable
fun DayNightThemeToggle(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "theme_progress"
    )
    val trackColor by animateColorAsState(
        targetValue = if (isDark) Color(0xFF1C2C3D) else Color(0xFF2896DA),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "theme_track_color"
    )
    val orbColor by animateColorAsState(
        targetValue = if (isDark) Color(0xFFFDE8B6) else Color(0xFFFFD094),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "theme_orb_color"
    )
    val strings = LocalAppStrings.current
    val contentDesc = if (isDark) strings.switchToLightMode else strings.switchToDarkMode

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .width(64.dp)
            .clip(CircleShape)
            .semantics { contentDescription = contentDesc }
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .testTag("theme_toggle_switch"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(60.dp)
                .height(31.dp)
        ) {
            val w = size.width
            val h = size.height
            val corner = h / 2f

            // Pill background
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Twinkling stars (visible in dark mode)
            val starAlpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
            if (starAlpha > 0.01f) {
                val starColor = Color.White.copy(alpha = starAlpha)
                val starScale = 0.65f + 0.35f * starAlpha
                val stars = listOf(
                    Triple(0.20f, 0.33f, h * 0.055f),
                    Triple(0.39f, 0.25f, h * 0.095f),
                    Triple(0.31f, 0.50f, h * 0.048f),
                    Triple(0.18f, 0.69f, h * 0.088f),
                    Triple(0.35f, 0.69f, h * 0.055f)
                )
                stars.forEach { (fx, fy, r) ->
                    drawCircle(
                        color = starColor,
                        radius = r * starScale,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }

            // Orb position sliding smoothly left (day) <-> right (night)
            val orbRadius = h * 0.355f
            val leftX = h * 0.44f
            val rightX = w - h * 0.42f
            val orbCenterX = leftX + (rightX - leftX) * progress
            val orbCenterY = h * 0.50f

            if (progress < 0.08f) {
                // Full warm sun circle
                drawCircle(
                    color = orbColor,
                    radius = orbRadius,
                    center = Offset(orbCenterX, orbCenterY)
                )
            } else {
                // Smooth morph from full sun to crescent moon via Path.Op.Difference
                val moonPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = orbCenterX - orbRadius,
                            top = orbCenterY - orbRadius,
                            right = orbCenterX + orbRadius,
                            bottom = orbCenterY + orbRadius
                        )
                    )
                }
                val cutoutRadius = orbRadius * 0.90f
                val cutoutShift = (1f - progress) * (orbRadius * 1.9f) + orbRadius * 0.46f
                val cutoutCenterX = orbCenterX - cutoutShift * 0.85f
                val cutoutCenterY = orbCenterY - orbRadius * 0.26f * progress
                val cutoutPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cutoutCenterX - cutoutRadius,
                            top = cutoutCenterY - cutoutRadius,
                            right = cutoutCenterX + cutoutRadius,
                            bottom = cutoutCenterY + cutoutRadius
                        )
                    )
                }
                val crescent = Path().apply {
                    op(moonPath, cutoutPath, PathOperation.Difference)
                }
                drawPath(path = crescent, color = orbColor)

                // Soft moon craters (fade in as night completes)
                val craterAlpha = ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)
                if (craterAlpha > 0.02f) {
                    val craterColor = Color(0xFFE7CA95).copy(alpha = craterAlpha)
                    drawCircle(
                        color = craterColor,
                        radius = orbRadius * 0.22f,
                        center = Offset(orbCenterX + orbRadius * 0.62f, orbCenterY + orbRadius * 0.06f)
                    )
                    drawCircle(
                        color = craterColor,
                        radius = orbRadius * 0.14f,
                        center = Offset(orbCenterX + orbRadius * 0.22f, orbCenterY + orbRadius * 0.48f)
                    )
                }
            }

            // Crisp cloud streaks across sun (visible in day mode)
            val cloudAlpha = (1f - progress / 0.65f).coerceIn(0f, 1f)
            if (cloudAlpha > 0.02f) {
                val driftX = -w * 0.18f * progress
                val cloudColor = Color.White.copy(alpha = cloudAlpha)
                // Upper cloud streak
                drawOval(
                    color = cloudColor,
                    topLeft = Offset(w * 0.04f + driftX, h * 0.27f),
                    size = Size(w * 0.40f, h * 0.095f)
                )
                // Middle wide cloud streak
                drawOval(
                    color = cloudColor,
                    topLeft = Offset(w * 0.07f + driftX, h * 0.44f),
                    size = Size(w * 0.46f, h * 0.115f)
                )
                // Lower small cloud streak
                drawOval(
                    color = cloudColor,
                    topLeft = Offset(w * 0.06f + driftX, h * 0.63f),
                    size = Size(w * 0.36f, h * 0.088f)
                )
            }
        }
    }
}
