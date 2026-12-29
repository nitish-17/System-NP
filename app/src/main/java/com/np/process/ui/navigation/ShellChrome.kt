package com.np.process.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.UnderlineTabStrip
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
    onTrailingSectionAction: (() -> Unit)? = null,
    trailingSectionIcon: ImageVector = Icons.Outlined.Add,
    trailingSectionTint: Color = Color.Unspecified,
    trailingSectionContentDescription: String = "Add",
    onRenameSection: ((ScreenSection) -> Unit)? = null,
    onDeleteSection: ((ScreenSection) -> Unit)? = null,
) {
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
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
            if (visibleSections.isNotEmpty()) {
                UnderlineTabStrip(
                    tabs = visibleSections,
                    selectedTabId = activeSectionId?.value,
                    tabIdOf = { it.id.value },
                    tabLabelOf = { it.title },
                    onSelectTab = { section -> onSectionClick(section.id) },
                    onRenameTab = onRenameSection,
                    onDeleteTab = onDeleteSection,
                    onTrailingAction = onTrailingSectionAction,
                    trailingIcon = trailingSectionIcon,
                    trailingTint = trailingSectionTint,
                    trailingContentDescription = trailingSectionContentDescription,
                    contentPadding = PaddingValues(horizontal = ProcessSpacing.xs),
                )
            }
        }
    }
}
