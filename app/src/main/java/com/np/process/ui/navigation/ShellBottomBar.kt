package com.np.process.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/navigation-shell.md#2-navigation-elements
@Composable
fun ShellBottomBar(
    pinnedScreens: List<ScreenDescriptor>,
    activeScreenId: ScreenId,
    onSelectScreen: (ScreenId) -> Unit,
    onCreateFocusScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = ProcessSpacing.hairline,
                color = ProcessTokens.colors.hairlineDivider,
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoxWithConstraints(modifier = Modifier.weight(1f).height(56.dp)) {
                    val fitsEvenly =
                        pinnedScreens.size <= 5 &&
                            maxWidth >= (pinnedScreens.size * 56).dp + 24.dp

                    if (fitsEvenly) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = ProcessSpacing.md),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            pinnedScreens.forEach { screen ->
                                BottomBarTabItem(
                                    screen = screen,
                                    isSelected = screen.id == activeScreenId,
                                    onClick = { onSelectScreen(screen.id) },
                                    modifier = Modifier.width(56.dp).height(48.dp),
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                            contentPadding = PaddingValues(horizontal = ProcessSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items(pinnedScreens, key = { it.id.value }) { screen ->
                                BottomBarTabItem(
                                    screen = screen,
                                    isSelected = screen.id == activeScreenId,
                                    onClick = { onSelectScreen(screen.id) },
                                    modifier = Modifier.width(56.dp).height(48.dp),
                                )
                            }
                        }
                    }
                }

                VerticalDivider(
                    modifier = Modifier.height(24.dp),
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Box(
                    modifier =
                        Modifier
                            .width(48.dp)
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .semantics { this.contentDescription = "Add screen" }
                            .clickable(role = Role.Button, onClick = onCreateFocusScreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarTabItem(
    screen: ScreenDescriptor,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .width(46.dp)
                    .height(34.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            ScreenIconGlyph(
                icon = screen.icon,
                contentDescription = screen.title,
                tint =
                    if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.size(22.dp),
            )
        }
        if (isSelected) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
