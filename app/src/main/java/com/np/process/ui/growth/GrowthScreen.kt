package com.np.process.ui.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureSection
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.ui.common.DynamicFocusSubTabsSection
import com.np.process.ui.common.DynamicSectionControlsRow
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.WeeklyPracticeDaysCard
import com.np.process.ui.theme.ProcessSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// State: state/growth.md#4-screen-states
@Composable
fun GrowthScreen(
    uiState: GrowthUiState,
    activeSectionId: SectionId?,
    onEvent: (GrowthEvent) -> Unit,
    modifier: Modifier = Modifier,
    effects: Flow<GrowthEffect> = emptyFlow(),
    onSelectSection: (SectionId) -> Unit = {},
    onSliceFocus: (AdventureSection, AdventureFocus) -> Unit = { _, _ -> },
    onOpenPipeline: () -> Unit = {},
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is GrowthEffect.SelectSection -> onSelectSection(effect.sectionId)
            }
        }
    }

    when (uiState) {
        GrowthUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is GrowthUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(GrowthEvent.RetryLoad) },
                modifier = modifier,
            )
        is GrowthUiState.Content -> {
            val activeAdventure = GrowthPolicies.resolveSection(uiState.sections, activeSectionId)

            Column(
                modifier =
                    modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = ProcessSpacing.screenHorizontal,
                            vertical = ProcessSpacing.screenVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sectionGap),
            ) {
                if (uiState.inlineErrorMessage != null) {
                    ProcessInlineErrorBanner(
                        message = uiState.inlineErrorMessage,
                        onDismiss = { onEvent(GrowthEvent.DismissInlineError) },
                    )
                }

                if (activeAdventure == null) {
                    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md)) {
                            ProcessEmptyState(
                                title = "No adventures yet",
                                description = "Create an adventure section (such as App Dev) to track schedules and focus sub-tabs.",
                                insideCard = false,
                            )
                            Button(
                                onClick = { onEvent(GrowthEvent.OpenAdventureEditor()) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("+ Add Adventure")
                            }
                        }
                    }
                } else {
                    DynamicSectionControlsRow(
                        addLabel = "+ Adventure",
                        onAddSection = { onEvent(GrowthEvent.OpenAdventureEditor()) },
                        onRenameSection = { onEvent(GrowthEvent.OpenAdventureEditor(activeAdventure)) },
                        onDeleteSection = { onEvent(GrowthEvent.RequestDeleteAdventure(activeAdventure)) },
                    )

                    WeeklyPracticeDaysCard(
                        sectionName = activeAdventure.name,
                        selectedDays = activeAdventure.scheduleDays,
                        onToggleDay = { day -> onEvent(GrowthEvent.TogglePracticeDay(activeAdventure.id, day)) },
                    )

                    val focuses = GrowthPolicies.focusesForAdventure(uiState.focuses, activeAdventure.id)
                    val selectedId = uiState.selectedFocusIds[activeAdventure.id]
                    val activeFocus = focuses.firstOrNull { it.id == selectedId } ?: focuses.firstOrNull()
                    val focusItems =
                        activeFocus?.let { uiState.focusNextActionsByFocusId[it.id.value] } ?: NextActionParentItems()

                    DynamicFocusSubTabsSection(
                        focuses = focuses,
                        activeFocus = activeFocus,
                        focusIdOf = { it.id.value },
                        focusNameOf = { it.name },
                        emptyTitle = "No ${activeAdventure.name.lowercase()} focuses yet",
                        emptyDescription = "Add a focus sub-tab to slice Next-Actions into the Pipeline.",
                        itemsForActive = focusItems,
                        onSelectFocus = { focus -> onEvent(GrowthEvent.SelectFocus(activeAdventure.id, focus.id)) },
                        onAddFocus = { onEvent(GrowthEvent.OpenFocusEditor(activeAdventure)) },
                        onSliceFocus = { focus -> onSliceFocus(activeAdventure, focus) },
                        onRenameFocus = { focus -> onEvent(GrowthEvent.OpenFocusEditor(activeAdventure, focus)) },
                        onDeleteFocus = { focus ->
                            onEvent(GrowthEvent.RequestDeleteFocus(focus, activeAdventure.name))
                        },
                        onOpenPipeline = onOpenPipeline,
                    )
                }
            }

            uiState.activeEditor?.let { editor ->
                GrowthEditorHost(
                    editor = editor,
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { target ->
                DeleteGrowthDialog(
                    target = target,
                    onConfirm = { onEvent(GrowthEvent.ConfirmDelete) },
                    onDismiss = { onEvent(GrowthEvent.CancelDelete) },
                )
            }
        }
    }
}
