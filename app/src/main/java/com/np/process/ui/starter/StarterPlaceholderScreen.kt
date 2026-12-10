package com.np.process.ui.starter

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.theme.ProcessSpacing

// State: state/navigation-shell.md#4-starter-placeholder-screens
@Composable
fun StarterPlaceholderScreen(
    screen: ScreenDescriptor,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = ProcessSpacing.screenHorizontal,
                    vertical = ProcessSpacing.screenVertical,
                ),
    ) {
        ProcessEmptyState(
            title = screen.title,
            description = "Placeholder screen — ready to replace with real tracking and stats.",
            insideCard = true,
        )
    }
}
