package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

private val TopGroupedShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
private val BottomGroupedShape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)

fun LazyListScope.processSectionHeaderItem(
    key: Any,
    title: String,
    count: Int? = null,
    uppercase: Boolean = true,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    topSpacing: Dp = 0.dp,
) {
    item(key = key, contentType = "section_header") {
        ProcessSectionHeader(
            title = title,
            count = count,
            uppercase = uppercase,
            actionLabel = actionLabel,
            onAction = onAction,
            modifier = Modifier.padding(top = topSpacing, bottom = 6.dp),
        )
    }
}

fun LazyListScope.processSectionSpacer(
    key: Any,
    height: Dp = ProcessSpacing.sectionGap,
) {
    item(key = key, contentType = "section_spacer") {
        Spacer(modifier = Modifier.height(height))
    }
}

fun <T> LazyListScope.groupedCardItems(
    items: List<T>,
    key: (Int, T) -> Any,
    contentType: (Int, T) -> Any? = { _, _ -> "grouped_row" },
    dividerIndent: Dp = ProcessSpacing.rowHorizontal,
    itemContent: @Composable (index: Int, item: T) -> Unit,
) {
    itemsIndexed(
        items = items,
        key = key,
        contentType = contentType,
    ) { index, item ->
        GroupedCardRowSurface(
            isFirst = index == 0,
            isLast = index == items.lastIndex,
            dividerIndent = dividerIndent,
        ) {
            itemContent(index, item)
        }
    }
}

@Composable
internal fun GroupedCardRowSurface(
    isFirst: Boolean,
    isLast: Boolean,
    dividerIndent: Dp = ProcessSpacing.rowHorizontal,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = ProcessTokens.colors.cardBorder,
    content: @Composable () -> Unit,
) {
    if (isFirst && isLast) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(ProcessSpacing.hairline, borderColor),
        ) {
            content()
        }
        return
    }

    val shape =
        when {
            isFirst -> TopGroupedShape
            isLast -> BottomGroupedShape
            else -> RectangleShape
        }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor)
                .drawWithCache {
                    val strokePx = ProcessSpacing.hairline.toPx()
                    val half = strokePx / 2f
                    val radius = (10.dp.toPx() - half).coerceAtLeast(0f)
                    val stroke = Stroke(width = strokePx)
                    val w = size.width
                    val h = size.height
                    val edgePath =
                        when {
                            isFirst ->
                                Path().apply {
                                    moveTo(half, h)
                                    lineTo(half, half + radius)
                                    arcTo(Rect(half, half, half + 2f * radius, half + 2f * radius), 180f, 90f, false)
                                    lineTo(w - half - radius, half)
                                    arcTo(Rect(w - half - 2f * radius, half, w - half, half + 2f * radius), 270f, 90f, false)
                                    lineTo(w - half, h)
                                }
                            isLast ->
                                Path().apply {
                                    moveTo(half, 0f)
                                    lineTo(half, h - half - radius)
                                    arcTo(Rect(half, h - half - 2f * radius, half + 2f * radius, h - half), 180f, -90f, false)
                                    lineTo(w - half - radius, h - half)
                                    arcTo(Rect(w - half - 2f * radius, h - half - 2f * radius, w - half, h - half), 90f, -90f, false)
                                    lineTo(w - half, 0f)
                                }
                            else -> null
                        }
                    onDrawWithContent {
                        drawContent()
                        if (edgePath != null) {
                            drawPath(path = edgePath, color = borderColor, style = stroke)
                        } else {
                            drawLine(borderColor, Offset(half, 0f), Offset(half, h), strokeWidth = strokePx)
                            drawLine(borderColor, Offset(w - half, 0f), Offset(w - half, h), strokeWidth = strokePx)
                        }
                    }
                },
    ) {
        content()
        if (!isLast) {
            ProcessInsetDivider(startIndent = dividerIndent)
        }
    }
}
