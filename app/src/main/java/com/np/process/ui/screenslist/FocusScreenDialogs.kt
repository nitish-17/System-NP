package com.np.process.ui.screenslist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.navigation.FocusScreenIconCatalog
import com.np.process.domain.navigation.ScreenIconRef
import com.np.process.ui.common.ProcessConfirmDialog
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.navigation.FocusScreenEditorState
import com.np.process.ui.navigation.PendingDeleteFocusScreen
import com.np.process.ui.navigation.ScreenIconGlyph
import com.np.process.ui.navigation.ShellEvent
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/screens-list.md#3-user-actions
@Composable
internal fun FocusScreenEditorDialog(
    state: FocusScreenEditorState,
    onEvent: (ShellEvent) -> Unit,
    onRequestDelete: (() -> Unit)? = null,
) {
    val selectedOption = remember(state.iconKey) { FocusScreenIconCatalog.findByKey(state.iconKey) }
    val matchingIcons = remember(state.iconSearchQuery) { FocusScreenIconCatalog.search(state.iconSearchQuery) }

    ProcessFormDialog(
        title = if (state.isEdit) "Edit Screen" else "New Screen",
        confirmLabel = if (state.isEdit) "Save" else "Create",
        isSaving = state.isSaving,
        errorMessage = state.saveError,
        onDismiss = { onEvent(ShellEvent.CloseFocusScreenEditor) },
        onConfirm = { onEvent(ShellEvent.SaveFocusScreenEditor) },
        onDelete = if (state.isEdit) onRequestDelete else null,
    ) {
        OutlinedTextField(
            value = state.nameInput,
            onValueChange = { onEvent(ShellEvent.UpdateFocusScreenName(it)) },
            label = { Text("Screen name") },
            placeholder = { Text("e.g. Work Projects, Reading, Hobbies") },
            isError = state.nameError != null,
            supportingText = state.nameError?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEvent(ShellEvent.SaveFocusScreenEditor) }),
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ScreenIconGlyph(
                        icon = ScreenIconRef.Library(state.iconKey),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = selectedOption?.label ?: state.iconKey,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            OutlinedTextField(
                value = state.iconSearchQuery,
                onValueChange = { onEvent(ShellEvent.UpdateFocusScreenIconQuery(it)) },
                placeholder = { Text("Search ${FocusScreenIconCatalog.allIcons.size} icons...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon =
                    if (state.iconSearchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onEvent(ShellEvent.UpdateFocusScreenIconQuery("")) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                shape = MaterialTheme.shapes.small,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
            ) {
                if (matchingIcons.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No matching icons",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 46.dp),
                        modifier = Modifier.fillMaxWidth().height(190.dp).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(matchingIcons, key = { it.key }) { option ->
                            val selected = option.key == state.iconKey
                            val shape = MaterialTheme.shapes.small
                            Box(
                                modifier =
                                    Modifier
                                        .size(44.dp)
                                        .clip(shape)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                        ).border(
                                            width = if (selected) 1.5.dp else ProcessSpacing.hairline,
                                            color =
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    ProcessTokens.colors.hairlineDivider
                                                },
                                            shape = shape,
                                        ).clickable(role = Role.RadioButton) {
                                            onEvent(ShellEvent.SelectFocusScreenIcon(option.key))
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                ScreenIconGlyph(
                                    icon = ScreenIconRef.Library(option.key),
                                    contentDescription = option.label,
                                    tint =
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeleteFocusScreenDialog(
    pending: PendingDeleteFocusScreen,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val screen = pending.screen
    ProcessConfirmDialog(
        title = "Delete screen",
        message =
            "Delete \"${screen.name}\"? This removes its tabs and sub-tabs. " +
                "Linked Next-Actions, time logs, and earned XP will be kept.",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
