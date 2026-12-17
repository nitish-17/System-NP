package com.np.process.ui.navigation

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import kotlin.math.ceil

// State: state/dashboard.md#3-capabilities
@Composable
internal fun XpRewardBanner(
    banner: XpRewardBannerState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reward = banner.reward
    val label =
        if (reward.leveledUp) {
            "+${reward.xpEarned} XP · LEVEL ${reward.newLevel}!"
        } else {
            "+${reward.xpEarned} XP · LEVELED UP!!"
        }
    val glowBlue = MaterialTheme.colorScheme.primary
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val animProgress = remember(banner.id) { Animatable(0f) }

    LaunchedEffect(banner.id, banner.phase) {
        val isDismissing = banner.phase == XpBannerPhase.DISMISSING
        animProgress.animateTo(
            targetValue = if (isDismissing) 0f else 1f,
            animationSpec =
                tween(
                    durationMillis = NavigationShellViewModel.XP_BANNER_FADE_MS.toInt(),
                    easing = if (isDismissing) LinearEasing else FastOutSlowInEasing,
                ),
        )
    }

    val glassBrush =
        remember(isDark) {
            if (isDark) {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFF2B5691).copy(alpha = 0.94f),
                            Color(0xFF1B3A69).copy(alpha = 0.95f),
                            Color(0xFF13294B).copy(alpha = 0.96f),
                        ),
                )
            } else {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFFFFFFFF).copy(alpha = 0.97f),
                            Color(0xFFEAF3FF).copy(alpha = 0.96f),
                            Color(0xFFD9EAFF).copy(alpha = 0.96f),
                        ),
                )
            }
        }
    val glassBorder =
        remember(isDark, glowBlue) {
            if (isDark) {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFFC9E2FF),
                            glowBlue.copy(alpha = 0.90f),
                            Color(0xFF3E84ED),
                        ),
                )
            } else {
                Brush.verticalGradient(
                    colors =
                        listOf(
                            Color(0xFF93C5FD),
                            Color(0xFF60A5FA),
                            glowBlue,
                        ),
                )
            }
        }
    val textColor = if (isDark) Color(0xFFF0F7FF) else Color(0xFF0A3275)

    Box(
        modifier =
            modifier
                .padding(horizontal = ProcessSpacing.lg, vertical = 10.dp)
                .graphicsLayer {
                    val t = animProgress.value
                    alpha = t
                    val scale = 0.94f + 0.06f * t
                    scaleX = scale
                    scaleY = scale
                    translationY = -10.dp.toPx() * (1f - t)
                }
                .drawWithCache {
                    val w = size.width.toInt().coerceAtLeast(1)
                    val h = size.height.toInt().coerceAtLeast(1)
                    val radiusPx = h / 2f
                    val blurPx = 14.dp.toPx()
                    val offsetYPx = 3.dp.toPx()
                    val padPx = ceil(blurPx * 1.6f).toInt()
                    val bitmap = Bitmap.createBitmap(w + padPx * 2, h + padPx * 2, Bitmap.Config.ARGB_8888)
                    val fwCanvas = android.graphics.Canvas(bitmap)
                    val glowPaint =
                        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color =
                                glowBlue
                                    .copy(alpha = if (isDark) 0.46f else 0.28f)
                                    .toArgb()
                            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                        }
                    fwCanvas.drawRoundRect(
                        padPx.toFloat(),
                        padPx.toFloat() + offsetYPx,
                        (padPx + w).toFloat(),
                        (padPx + h).toFloat() + offsetYPx,
                        radiusPx,
                        radiusPx,
                        glowPaint,
                    )
                    val glowBitmap = bitmap.asImageBitmap()
                    onDrawBehind {
                        drawImage(
                            image = glowBitmap,
                            topLeft = Offset(-padPx.toFloat(), -padPx.toFloat()),
                        )
                    }
                },
    ) {
        Surface(
            onClick = onDismiss,
            enabled = banner.phase == XpBannerPhase.SHOWING,
            modifier =
                Modifier
                    .widthIn(min = 196.dp, max = 332.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "$label. Tap to dismiss."
                    },
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, glassBorder),
            shadowElevation = 0.dp,
        ) {
            Box(
                modifier =
                    Modifier
                        .background(brush = glassBrush)
                        .drawWithCache {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            val highlightStroke =
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            Color.White.copy(alpha = if (isDark) 0.26f else 0.85f),
                                            Color.Transparent,
                                        ),
                                )
                            onDrawWithContent {
                                drawContent()
                                drawRoundRect(
                                    brush = highlightStroke,
                                    cornerRadius = corner,
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style =
                        ProcessTokens.textStyles.labelTabular.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                        ),
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
