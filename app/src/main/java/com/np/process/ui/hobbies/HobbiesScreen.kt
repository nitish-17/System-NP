package com.np.process.ui.hobbies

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
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbySection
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

// State: state/hobbies.md#4-screen-states
@Composable
fun HobbiesScreen(
    uiState: HobbiesUiState,
    activeSectionId: SectionId?,
    onEvent: (HobbiesEvent) -> Unit,
    modifier: Modifier = Modifier,
    effects: Flow<HobbiesEffect> = emptyFlow(),
    onSelectSection: (SectionId) -> Unit = {},
    onSliceFocus: (HobbySection, HobbyFocus) -> Unit = { _, _ -> },
    onOpenPipeline: () -> Unit = {},
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is HobbiesEffect.SelectSection -> onSelectSection(effect.sectionId)
            }
        }
    }

    when (uiState) {
        HobbiesUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is HobbiesUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(HobbiesEvent.RetryLoad) },
                modifier = modifier,
            )
        is HobbiesUiState.Content -> {
            val activeHobby = HobbiesPolicies.resolveSection(uiState.sections, activeSectionId)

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
                        onDismiss = { onEvent(HobbiesEvent.DismissInlineError) },
                    )
                }

                if (activeHobby == null) {
                    ProcessGroupedCard(contentPadding = PaddingValues(ProcessSpacing.cardPadding)) {
                        Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.md)) {
                            ProcessEmptyState(
                                title = "No hobbies yet",
                                description = "Create a hobby section (such as Music, Art, or Gaming) to track schedules and focus sub-tabs.",
                                insideCard = false,
                            )
                            Button(
                                onClick = { onEvent(HobbiesEvent.OpenHobbyEditor()) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("+ Add Hobby")
                            }
                        }
                    }
                } else {
                    DynamicSectionControlsRow(
                        addLabel = "+ Hobby",
                        onAddSection = { onEvent(HobbiesEvent.OpenHobbyEditor()) },
                        onRenameSection = { onEvent(HobbiesEvent.OpenHobbyEditor(activeHobby)) },
                        onDeleteSection = { onEvent(HobbiesEvent.RequestDeleteHobby(activeHobby)) },
                    )

                    WeeklyPracticeDaysCard(
                        sectionName = activeHobby.name,
                        selectedDays = activeHobby.scheduleDays,
                        onToggleDay = { day -> onEvent(HobbiesEvent.TogglePracticeDay(activeHobby.id, day)) },
                    )

                    val focuses = HobbiesPolicies.focusesForHobby(uiState.focuses, activeHobby.id)
                    val selectedId = uiState.selectedFocusIds[activeHobby.id]
                    val activeFocus = focuses.firstOrNull { it.id == selectedId } ?: focuses.firstOrNull()
                    val focusItems =
                        activeFocus?.let { uiState.focusNextActionsByFocusId[it.id.value] } ?: NextActionParentItems()

                    DynamicFocusSubTabsSection(
                        focuses = focuses,
                        activeFocus = activeFocus,
                        focusIdOf = { it.id.value },
                        focusNameOf = { it.name },
                        emptyTitle = "No ${activeHobby.name.lowercase()} focuses yet",
                        emptyDescription = "Add a focus sub-tab to slice Next-Actions into the Pipeline.",
                        itemsForActive = focusItems,
                        onSelectFocus = { focus -> onEvent(HobbiesEvent.SelectFocus(activeHobby.id, focus.id)) },
                        onAddFocus = { onEvent(HobbiesEvent.OpenFocusEditor(activeHobby)) },
                        onSliceFocus = { focus -> onSliceFocus(activeHobby, focus) },
                        onRenameFocus = { focus -> onEvent(HobbiesEvent.OpenFocusEditor(activeHobby, focus)) },
                        onDeleteFocus = { focus ->
                            onEvent(HobbiesEvent.RequestDeleteFocus(focus, activeHobby.name))
                        },
                        onOpenPipeline = onOpenPipeline,
                    )
                }
            }

            uiState.activeEditor?.let { editor ->
                HobbyEditorHost(
                    editor = editor,
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { target ->
                DeleteHobbyDialog(
                    target = target,
                    onConfirm = { onEvent(HobbiesEvent.ConfirmDelete) },
                    onDismiss = { onEvent(HobbiesEvent.CancelDelete) },
                )
            }
        }
    }
}
