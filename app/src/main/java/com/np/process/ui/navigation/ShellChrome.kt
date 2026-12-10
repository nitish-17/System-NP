package com.np.process.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/navigation-shell.md#2-navigation-elements
@Composable
fun ShellTopBar(
    title: String,
    visibleSections: List<ScreenSection>,
    activeSectionId: SectionId?,
    onMenuClick: () -> Unit,
    onSectionClick: (SectionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sectionListState = rememberLazyListState()
    val activeSectionIndex = visibleSections.indexOfFirst { it.id == activeSectionId }

    LaunchedEffect(visibleSections, activeSectionIndex) {
        if (activeSectionIndex >= 0) {
            sectionListState.scrollToItem(activeSectionIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = ProcessSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMenuClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = "Open sidebar",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(ProcessSpacing.xs))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (visibleSections.size > 1) {
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                LazyRow(
                    state = sectionListState,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                    contentPadding = PaddingValues(horizontal = ProcessSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(visibleSections, key = { it.id.value }) { section ->
                        val isSelected = section.id == activeSectionId
                        SectionTabPill(
                            title = section.title,
                            selected = isSelected,
                            onClick = { onSectionClick(section.id) },
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
        }
    }
}

@Composable
private fun SectionTabPill(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier =
            Modifier
                .heightIn(min = 32.dp)
                .clip(shape)
                .clickable(role = Role.Tab, onClick = onClick),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border =
            if (selected) {
                BorderStroke(ProcessSpacing.hairline, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            } else {
                null
            },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 1,
            )
        }
    }
}
