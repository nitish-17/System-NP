package com.np.process.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

enum class ProcessTone {
    Neutral,
    Accent,
    Success,
    Warning,
    Danger,
}

@Composable
internal fun ProcessTone.containerColor(): Color {
    val semantic = ProcessTokens.colors
    return when (this) {
        ProcessTone.Neutral -> semantic.mutedTagContainer
        ProcessTone.Accent -> semantic.infoContainer
        ProcessTone.Success -> semantic.successContainer
        ProcessTone.Warning -> semantic.warningContainer
        ProcessTone.Danger -> semantic.dangerContainer
    }
}

@Composable
internal fun ProcessTone.contentColor(): Color {
    val semantic = ProcessTokens.colors
    return when (this) {
        ProcessTone.Neutral -> semantic.onMutedTagContainer
        ProcessTone.Accent -> semantic.onInfoContainer
        ProcessTone.Success -> semantic.onSuccessContainer
        ProcessTone.Warning -> semantic.onWarningContainer
        ProcessTone.Danger -> semantic.onDangerContainer
    }
}

// State: state/_app.md#4-design--interaction-system
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProcessCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isCircular: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val uncheckedBorder = MaterialTheme.colorScheme.outline
    val checkColor = MaterialTheme.colorScheme.onPrimary
    val semanticsModifier =
        if (contentDescription != null) {
            modifier.semantics { this.contentDescription = contentDescription }
        } else {
            modifier
        }
    val clickModifier =
        if (onLongClick != null) {
            Modifier.combinedClickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = { onCheckedChange(!checked) },
                onLongClick = onLongClick,
            )
        } else {
            Modifier.clickable(
                enabled = enabled,
                role = Role.Checkbox,
                onClick = { onCheckedChange(!checked) },
            )
        }
    val shape = if (isCircular) CircleShape else RoundedCornerShape(5.dp)
    val boxModifier =
        if (checked) {
            Modifier
                .size(20.dp)
                .background(color = accentColor, shape = shape)
                .drawWithCache {
                    val checkPath =
                        Path().apply {
                            moveTo(size.width * 0.27f, size.height * 0.52f)
                            lineTo(size.width * 0.44f, size.height * 0.69f)
                            lineTo(size.width * 0.74f, size.height * 0.34f)
                        }
                    val checkStroke =
                        Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        )
                    onDrawBehind {
                        drawPath(path = checkPath, color = checkColor, style = checkStroke)
                    }
                }
        } else {
            Modifier
                .size(20.dp)
                .border(width = 1.6.dp, color = uncheckedBorder, shape = shape)
        }
    Box(
        modifier =
            semanticsModifier
                .size(ProcessSpacing.minTouchTarget)
                .clip(CircleShape)
                .then(clickModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = boxModifier)
    }
}

@Composable
fun ProcessStatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: ProcessTone = ProcessTone.Neutral,
    showDot: Boolean = false,
) {
    val bg = tone.containerColor()
    val fg = tone.contentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showDot) {
                Box(
                    modifier =
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(fg),
                )
            }
            Text(
                text = text,
                style = ProcessTokens.textStyles.pillLabel,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ProcessChevron(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier =
            modifier
                .size(14.dp)
                .drawWithCache {
                    val path =
                        Path().apply {
                            moveTo(size.width * 0.35f, size.height * 0.22f)
                            lineTo(size.width * 0.68f, size.height * 0.50f)
                            lineTo(size.width * 0.35f, size.height * 0.78f)
                        }
                    val stroke =
                        Stroke(
                            width = 1.7.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        )
                    onDrawBehind {
                        drawPath(path = path, color = color, style = stroke)
                    }
                },
    )
}

@Composable
fun ProcessMoveArrowButton(
    isUp: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier =
            modifier
                .size(36.dp)
                .clip(CircleShape)
                .semantics { this.contentDescription = contentDescription }
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(14.dp)
                    .drawWithCache {
                        val path =
                            Path().apply {
                                if (isUp) {
                                    moveTo(size.width * 0.22f, size.height * 0.65f)
                                    lineTo(size.width * 0.50f, size.height * 0.35f)
                                    lineTo(size.width * 0.78f, size.height * 0.65f)
                                } else {
                                    moveTo(size.width * 0.22f, size.height * 0.35f)
                                    lineTo(size.width * 0.50f, size.height * 0.65f)
                                    lineTo(size.width * 0.78f, size.height * 0.35f)
                                }
                            }
                        val stroke =
                            Stroke(
                                width = 1.7.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                        onDrawBehind {
                            drawPath(path = path, color = tint, style = stroke)
                        }
                    },
        )
    }
}
