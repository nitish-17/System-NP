package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/focus-screens.md#3-capabilities
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T, K : Any> UnderlineTabStrip(
    tabs: List<T>,
    selectedTabId: K?,
    tabIdOf: (T) -> K,
    tabLabelOf: (T) -> String,
    onSelectTab: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onRenameTab: ((T) -> Unit)? = null,
    onDeleteTab: ((T) -> Unit)? = null,
    onTrailingAction: (() -> Unit)? = null,
    trailingIcon: ImageVector = Icons.Outlined.Add,
    trailingTint: Color = Color.Unspecified,
    trailingContentDescription: String = "Add",
) {
    val listState = rememberLazyListState()
    val selectedIndex = tabs.indexOfFirst { tabIdOf(it) == selectedTabId }
    var menuTabId by remember { mutableStateOf<K?>(null) }
    val hasTabActions = onRenameTab != null || onDeleteTab != null

    LaunchedEffect(tabs, selectedIndex) {
        if (selectedIndex >= 0) {
            listState.scrollToItem(selectedIndex)
        }
        if (menuTabId != null && tabs.none { tabIdOf(it) == menuTabId }) {
            menuTabId = null
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = contentPadding,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                items(
                    items = tabs,
                    key = { tab -> tabIdOf(tab) },
                ) { tab ->
                    val tabId = tabIdOf(tab)
                    val selected = tabId == selectedTabId
                    val tabModifier =
                        if (hasTabActions) {
                            Modifier.combinedClickable(
                                role = Role.Tab,
                                onClick = {
                                    if (selected) {
                                        menuTabId = tabId
                                    } else {
                                        onSelectTab(tab)
                                    }
                                },
                                onLongClick = {
                                    if (!selected) {
                                        onSelectTab(tab)
                                    }
                                    menuTabId = tabId
                                },
                            )
                        } else {
                            Modifier.clickable(role = Role.Tab) { onSelectTab(tab) }
                        }

                    Box(modifier = Modifier.width(IntrinsicSize.Max)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().then(tabModifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .heightIn(min = 38.dp)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tabLabelOf(tab),
                                    style =
                                        MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                    color =
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                        ),
                            )
                        }

                        if (hasTabActions) {
                            TabActionsPopupMenu(
                                expanded = menuTabId == tabId,
                                onDismiss = { menuTabId = null },
                                onRename =
                                    onRenameTab?.let { callback ->
                                        {
                                            menuTabId = null
                                            callback(tab)
                                        }
                                    },
                                onDelete =
                                    onDeleteTab?.let { callback ->
                                        {
                                            menuTabId = null
                                            callback(tab)
                                        }
                                    },
                            )
                        }
                    }
                }
            }

            if (onTrailingAction != null) {
                val resolvedTint =
                    if (trailingTint != Color.Unspecified) {
                        trailingTint
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VerticalDivider(
                        modifier = Modifier.height(20.dp),
                        thickness = ProcessSpacing.hairline,
                        color = ProcessTokens.colors.hairlineDivider,
                    )
                    Box(
                        modifier =
                            Modifier
                                .width(44.dp)
                                .heightIn(min = 38.dp)
                                .semantics { this.contentDescription = trailingContentDescription }
                                .clickable(role = Role.Button, onClick = onTrailingAction),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            tint = resolvedTint,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
    }
}

@Composable
private fun TabActionsPopupMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
    ) {
        if (onRename != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Rename",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                },
                onClick = onRename,
            )
        }
        if (onRename != null && onDelete != null) {
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
        }
        if (onDelete != null) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ProcessTokens.colors.danger,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = ProcessTokens.colors.danger,
                        modifier = Modifier.size(17.dp),
                    )
                },
                onClick = onDelete,
            )
        }
    }
}
