package com.np.process.ui.screenslist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenKind
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.groupedCardItems
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.common.processSectionSpacer
import com.np.process.ui.theme.ProcessSpacing

// State: state/screens-list.md#2-layout--grouping
@Composable
fun ScreensListScreen(
    rareScreens: List<ScreenDescriptor>,
    pinnedScreens: List<ScreenDescriptor>,
    canUnpinScreensList: Boolean,
    onOpenScreen: (ScreenId) -> Unit,
    onPinScreen: (ScreenId) -> Unit,
    onUnpinScreen: (ScreenId) -> Unit,
    onMoveUp: (ScreenId) -> Unit,
    onMoveDown: (ScreenId) -> Unit,
    onEditFocusScreen: (ScreenId) -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                horizontal = ProcessSpacing.screenHorizontal,
                vertical = ProcessSpacing.screenVertical,
            ),
    ) {
        processSectionHeaderItem(
            key = "rare_header",
            title = "Rare Screens",
            count = rareScreens.size,
        )
        if (rareScreens.isEmpty()) {
            item(key = "rare_empty", contentType = "empty_card") {
                ProcessEmptyState(
                    title = "All screens are pinned",
                    description = "All screens are pinned to the bottom bar.",
                    insideCard = true,
                )
            }
        } else {
            groupedCardItems(
                items = rareScreens,
                key = { _, screen -> "rare_${screen.id.value}" },
                contentType = { _, _ -> "rare_row" },
                dividerIndent = 42.dp,
            ) { _, screen ->
                RareScreenRow(
                    screen = screen,
                    onOpen = { onOpenScreen(screen.id) },
                    onPin = { onPinScreen(screen.id) },
                    onEdit =
                        if (screen.kind == ScreenKind.FOCUS_SCREEN) {
                            { onEditFocusScreen(screen.id) }
                        } else {
                            null
                        },
                )
            }
        }

        processSectionSpacer(key = "screens_gap")

        processSectionHeaderItem(
            key = "pinned_header",
            title = "Selected (Bottom Bar)",
            count = pinnedScreens.size,
        )
        groupedCardItems(
            items = pinnedScreens,
            key = { _, screen -> "pinned_${screen.id.value}" },
            contentType = { _, _ -> "pinned_row" },
            dividerIndent = 42.dp,
        ) { index, screen ->
            val canUnpin =
                screen.id != ScreenRegistry.SCREENS_LIST || canUnpinScreensList
            PinnedScreenRow(
                screen = screen,
                position = index + 1,
                isScreenOne = index == 0,
                canMoveUp = index > 0,
                canMoveDown = index < pinnedScreens.lastIndex,
                canUnpin = canUnpin,
                onOpen = { onOpenScreen(screen.id) },
                onMoveUp = { onMoveUp(screen.id) },
                onMoveDown = { onMoveDown(screen.id) },
                onUnpin = { onUnpinScreen(screen.id) },
                onEdit =
                    if (screen.kind == ScreenKind.FOCUS_SCREEN) {
                        { onEditFocusScreen(screen.id) }
                    } else {
                        null
                    },
            )
        }
    }
}
