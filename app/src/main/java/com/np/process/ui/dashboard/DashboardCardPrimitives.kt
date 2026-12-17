package com.np.process.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/dashboard.md#3-capabilities
@Composable
internal fun DashboardGradientProgressBar(
    progress: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val fillStartColor =
        if (isDark) {
            Color(0xFF4589EB)
        } else {
            primary.copy(alpha = 0.72f)
        }

    Canvas(modifier = modifier.height(8.dp)) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val trackHeightPx = size.height
        val corner = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(size.width, trackHeightPx),
            cornerRadius = corner,
        )

        if (clamped > 0f) {
            val minFill = trackHeightPx.coerceAtMost(size.width)
            val fillWidth = (size.width * clamped).coerceIn(minFill, size.width)
            drawRoundRect(
                brush = Brush.horizontalGradient(colors = listOf(fillStartColor, primary)),
                topLeft = Offset.Zero,
                size = Size(fillWidth, trackHeightPx),
                cornerRadius = corner,
            )
        }
    }
}

@Composable
internal fun DashboardTintedPill(
    text: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.9f else 0.78f),
        border =
            BorderStroke(
                ProcessSpacing.hairline,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            ),
    ) {
        Text(
            text = text,
            style = ProcessTokens.textStyles.pillLabel,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
