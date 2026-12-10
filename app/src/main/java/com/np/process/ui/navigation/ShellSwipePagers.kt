package com.np.process.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.ui.theme.ProcessSpacing

private const val VIRTUAL_PAGER_COUNT = 100_000

// State: state/navigation-shell.md#3-swipe--system-back-rules
@Composable
fun PinnedCircularPager(
    state: ProcessUiState.Content,
    onSelectScreen: (ScreenId) -> Unit,
    pageContent: @Composable (ScreenDescriptor) -> Unit,
) {
    val pinnedIds = remember(state.pinnedScreens) { state.pinnedScreens.map { it.id } }
    val latestScreens by rememberUpdatedState(state.pinnedScreens)
    val latestPinnedIds by rememberUpdatedState(pinnedIds)
    val latestActiveId by rememberUpdatedState(state.activeScreen.id)
    val isProgrammaticSync = remember { booleanArrayOf(false) }

    val initialPage =
        remember {
            val activeIndex = pinnedIds.indexOf(state.activeScreen.id).coerceAtLeast(0)
            val center = VIRTUAL_PAGER_COUNT / 2
            val alignedCenter = center - (center % pinnedIds.size)
            alignedCenter + activeIndex
        }
    val pagerState =
        rememberPagerState(
            initialPage = initialPage,
            pageCount = { VIRTUAL_PAGER_COUNT },
        )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .collect { page ->
                if (isProgrammaticSync[0]) return@collect
                val ids = latestPinnedIds
                if (ids.isEmpty()) return@collect
                val settledScreenId = ids[page % ids.size]
                if (settledScreenId != latestActiveId) {
                    onSelectScreen(settledScreenId)
                }
            }
    }

    LaunchedEffect(state.activeScreen.id, pinnedIds) {
        val size = pinnedIds.size
        val targetIndex = pinnedIds.indexOf(state.activeScreen.id)
        if (targetIndex >= 0 && size > 0) {
            val currentIndex = pagerState.currentPage % size
            if (currentIndex != targetIndex) {
                val forwardDelta = (targetIndex - currentIndex + size) % size
                val delta = if (forwardDelta <= size / 2) forwardDelta else forwardDelta - size
                isProgrammaticSync[0] = true
                try {
                    pagerState.scrollToPage((pagerState.currentPage + delta).coerceIn(0, VIRTUAL_PAGER_COUNT - 1))
                } finally {
                    isProgrammaticSync[0] = false
                }
            }
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1,
    ) { page ->
        val screens = latestScreens
        if (screens.isNotEmpty()) {
            pageContent(screens[page % screens.size])
        }
    }
}

@Composable
fun RareScreenSwipeContainer(
    activeScreen: ScreenDescriptor,
    onRareSwipe: () -> Unit,
    screenContent: @Composable (ScreenDescriptor) -> Unit,
) {
    key(activeScreen.id) {
        val pagerState =
            rememberPagerState(
                initialPage = 1,
                pageCount = { 3 },
            )

        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }
                .collect { page ->
                    if (page != 1) {
                        onRareSwipe()
                    }
                }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
        ) { page ->
            if (page == 1) {
                screenContent(activeScreen)
            } else {
                RareSwipeReturnPage()
            }
        }
    }
}

@Composable
private fun RareSwipeReturnPage() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(ProcessSpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_screen_screens_list),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = "Screens List",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Return to all screens",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
