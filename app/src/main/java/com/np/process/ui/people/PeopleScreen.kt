package com.np.process.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.people.PeoplePolicies
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.theme.ProcessSpacing

// State: state/people.md#4-screen-states
@Composable
fun PeopleScreen(
    uiState: PeopleUiState,
    activeSectionId: SectionId?,
    onEvent: (PeopleEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        PeopleUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is PeopleUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(PeopleEvent.RetryLoad) },
                modifier = modifier,
            )
        is PeopleUiState.Content -> {
            val peopleById = uiState.people.associateBy { it.id }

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
                        onDismiss = { onEvent(PeopleEvent.DismissInlineError) },
                    )
                }

                when (activeSectionId) {
                    ScreenRegistry.PEOPLE_SECTION_CATCH_UPS ->
                        CatchUpsSectionContent(state = uiState, peopleById = peopleById, onEvent = onEvent)
                    ScreenRegistry.PEOPLE_SECTION_OCCASIONS ->
                        OccasionsSectionContent(state = uiState, onEvent = onEvent)
                    else ->
                        CirclesSectionContent(state = uiState, onEvent = onEvent)
                }
            }

            uiState.activeEditor?.let { editor ->
                val editingPerson =
                    (editor as? ActivePeopleEditor.PersonEditor)?.personId?.let { id ->
                        uiState.people.firstOrNull { it.id == id }
                    }
                val editingCatchUp =
                    (editor as? ActivePeopleEditor.CatchUpEditor)?.catchUpId?.let { id ->
                        uiState.catchUps.firstOrNull { it.id == id }
                    }
                val editingOccasion =
                    (editor as? ActivePeopleEditor.OccasionEditor)?.occasionId?.let { id ->
                        uiState.occasions.firstOrNull { it.id == id }
                    }

                PeopleEditorHost(
                    editor = editor,
                    people = uiState.people,
                    today = uiState.today,
                    onDeletePerson =
                        editingPerson?.let { person ->
                            {
                                onEvent(PeopleEvent.CloseEditor)
                                onEvent(PeopleEvent.RequestDeletePerson(person))
                            }
                        },
                    onDeleteCatchUp =
                        editingCatchUp?.let { log ->
                            {
                                val personName = peopleById[log.personId]?.name ?: "Contact"
                                onEvent(PeopleEvent.CloseEditor)
                                onEvent(PeopleEvent.RequestDeleteCatchUp(log, personName))
                            }
                        },
                    onDeleteOccasion =
                        editingOccasion?.let { occasion ->
                            {
                                onEvent(PeopleEvent.CloseEditor)
                                onEvent(PeopleEvent.RequestDeleteOccasion(occasion))
                            }
                        },
                    onEvent = onEvent,
                )
            }

            uiState.pendingDelete?.let { pending ->
                DeletePeopleDialog(
                    target = pending,
                    onConfirm = { onEvent(PeopleEvent.ConfirmDelete) },
                    onDismiss = { onEvent(PeopleEvent.CancelDelete) },
                )
            }
        }
    }
}

@Composable
private fun CirclesSectionContent(
    state: PeopleUiState.Content,
    onEvent: (PeopleEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Social Circles",
        count = state.people.size,
        actionLabel = "+ Person",
        onAction = { onEvent(PeopleEvent.OpenPersonEditor()) },
    )

    if (state.people.isEmpty()) {
        ProcessEmptyState(
            title = "No contacts tracked yet",
            description = "Add family, relatives, or close friends with optional catch-up cadence.",
            actionLabel = "Add First Person",
            onAction = { onEvent(PeopleEvent.OpenPersonEditor()) },
        )
    } else {
        val latestByPerson = remember(state.catchUps) { PeoplePolicies.latestCatchUpDateByPerson(state.catchUps) }
        ProcessGroupedCard {
            state.people.forEachIndexed { idx, person ->
                if (idx > 0) ProcessInsetDivider()
                PersonItemRow(
                    person = person,
                    latestCatchUpDate = latestByPerson[person.id],
                    today = state.today,
                    onLogCatchUp = { onEvent(PeopleEvent.OpenCatchUpEditor(prefillPersonId = person.id)) },
                    onEdit = { onEvent(PeopleEvent.OpenPersonEditor(person)) },
                )
            }
        }
    }
}

@Composable
private fun CatchUpsSectionContent(
    state: PeopleUiState.Content,
    peopleById: Map<PersonId, PersonRecord>,
    onEvent: (PeopleEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Catch-Ups",
        count = state.catchUps.size,
        actionLabel = "+ Catch-Up",
        onAction = { onEvent(PeopleEvent.OpenCatchUpEditor()) },
    )

    if (state.catchUps.isEmpty()) {
        ProcessEmptyState(
            title = "No catch-ups logged yet",
            description = "Log calls, visits, or messages to stay on top of your relationships.",
            actionLabel = "Log First Catch-Up",
            onAction = { onEvent(PeopleEvent.OpenCatchUpEditor()) },
        )
    } else {
        ProcessGroupedCard {
            state.catchUps.forEachIndexed { idx, log ->
                if (idx > 0) ProcessInsetDivider()
                val personName = peopleById[log.personId]?.name ?: "Contact"
                CatchUpItemRow(
                    log = log,
                    personName = personName,
                    today = state.today,
                    onEdit = { onEvent(PeopleEvent.OpenCatchUpEditor(log = log)) },
                )
            }
        }
    }
}

@Composable
private fun OccasionsSectionContent(
    state: PeopleUiState.Content,
    onEvent: (PeopleEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Occasions",
        count = state.occasions.size,
        actionLabel = "+ Occasion",
        onAction = { onEvent(PeopleEvent.OpenOccasionEditor()) },
    )

    if (state.occasions.isEmpty()) {
        ProcessEmptyState(
            title = "No occasions saved yet",
            description = "Track birthdays, functions, or get-togethers.",
            actionLabel = "Add First Occasion",
            onAction = { onEvent(PeopleEvent.OpenOccasionEditor()) },
        )
    } else {
        ProcessGroupedCard {
            state.occasions.forEachIndexed { idx, occasion ->
                if (idx > 0) ProcessInsetDivider()
                OccasionItemRow(
                    occasion = occasion,
                    today = state.today,
                    onEdit = { onEvent(PeopleEvent.OpenOccasionEditor(occasion)) },
                )
            }
        }
    }
}
