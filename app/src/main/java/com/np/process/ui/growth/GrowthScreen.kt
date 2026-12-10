package com.np.process.ui.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.theme.ProcessSpacing

// State: state/growth.md#4-screen-states
@Composable
fun GrowthScreen(
    uiState: GrowthUiState,
    activeSectionId: SectionId?,
    onEvent: (GrowthEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        GrowthUiState.Loading -> ProcessLoadingState(modifier = modifier)
        is GrowthUiState.Error ->
            ProcessErrorState(
                message = uiState.message,
                onRetry = { onEvent(GrowthEvent.RetryLoad) },
                modifier = modifier,
            )
        is GrowthUiState.Content -> {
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

                when (activeSectionId) {
                    ScreenRegistry.GROWTH_SECTION_VENTURES ->
                        VenturesSectionContent(state = uiState, onEvent = onEvent)
                    ScreenRegistry.GROWTH_SECTION_CERTS_TALKS ->
                        CertsTalksSectionContent(state = uiState, onEvent = onEvent)
                    else ->
                        UpskillingSectionContent(state = uiState, onEvent = onEvent)
                }
            }

            uiState.activeEditor?.let { editor ->
                GrowthEditorCoordinator(state = uiState, editor = editor, onEvent = onEvent)
            }

            uiState.pendingDelete?.let { pending ->
                DeleteGrowthDialog(
                    target = pending,
                    onConfirm = { onEvent(GrowthEvent.ConfirmDelete) },
                    onDismiss = { onEvent(GrowthEvent.CancelDelete) },
                )
            }
        }
    }
}

@Composable
private fun UpskillingSectionContent(
    state: GrowthUiState.Content,
    onEvent: (GrowthEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Learning Topics",
        count = state.topics.size,
        actionLabel = "+ Topic",
        onAction = { onEvent(GrowthEvent.OpenTopicEditor()) },
    )

    if (state.topics.isEmpty()) {
        ProcessEmptyState(
            title = "No learning topics yet",
            description = "Queue skills, books, or courses you want to master.",
            actionLabel = "Add First Topic",
            onAction = { onEvent(GrowthEvent.OpenTopicEditor()) },
        )
    } else {
        ProcessGroupedCard {
            state.topics.forEachIndexed { idx, topic ->
                if (idx > 0) ProcessInsetDivider(startIndent = 56.dp)
                val nextStatus =
                    if (topic.status == LearningTopicStatus.COMPLETED) {
                        LearningTopicStatus.IN_PROGRESS
                    } else {
                        LearningTopicStatus.COMPLETED
                    }
                LearningTopicRow(
                    topic = topic,
                    onLogSession = { onEvent(GrowthEvent.OpenStudyEditor(prefillTopicTitle = topic.title)) },
                    onToggleCompleted = { onEvent(GrowthEvent.SetTopicStatus(topic.id, nextStatus)) },
                    onEdit = { onEvent(GrowthEvent.OpenTopicEditor(topic)) },
                )
            }
        }
    }

    ProcessSectionHeader(
        title = "Study Log",
        count = state.studySessions.size,
        actionLabel = "+ Study",
        onAction = { onEvent(GrowthEvent.OpenStudyEditor()) },
    )

    if (state.studySessions.isEmpty()) {
        ProcessEmptyState(
            title = "No study sessions logged yet",
            description = "Log focused study blocks to track your learning consistency.",
            actionLabel = "Log First Session",
            onAction = { onEvent(GrowthEvent.OpenStudyEditor()) },
        )
    } else {
        ProcessGroupedCard {
            state.studySessions.forEachIndexed { idx, session ->
                if (idx > 0) ProcessInsetDivider()
                StudySessionRow(
                    session = session,
                    today = state.today,
                    onEdit = { onEvent(GrowthEvent.OpenStudyEditor(session = session)) },
                )
            }
        }
    }
}

@Composable
private fun VenturesSectionContent(
    state: GrowthUiState.Content,
    onEvent: (GrowthEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Ventures & Bets",
        count = state.ventures.size,
        actionLabel = "+ Venture",
        onAction = { onEvent(GrowthEvent.OpenVentureEditor()) },
    )

    if (state.ventures.isEmpty()) {
        ProcessEmptyState(
            title = "No ventures yet",
            description = "Track side projects, experiments, or product ideas here.",
            actionLabel = "Add First Venture",
            onAction = { onEvent(GrowthEvent.OpenVentureEditor()) },
        )
    } else {
        val updatesByVenture =
            remember(state.ventureUpdates) {
                state.ventureUpdates
                    .sortedWith(
                        compareByDescending<VentureUpdate> { it.date }
                            .thenByDescending { it.updatedAtEpochMillis }
                            .thenByDescending { it.id.value },
                    ).groupBy { it.ventureId }
            }
        ProcessGroupedCard {
            state.ventures.forEachIndexed { idx, venture ->
                if (idx > 0) ProcessInsetDivider()
                val updates = updatesByVenture[venture.id].orEmpty()
                VentureItemRow(
                    venture = venture,
                    updates = updates,
                    today = state.today,
                    expanded = venture.id in state.expandedVentureIds,
                    onToggleExpanded = { onEvent(GrowthEvent.ToggleVentureExpanded(venture.id)) },
                    onLogProgress = { onEvent(GrowthEvent.OpenVentureUpdateEditor(venture)) },
                    onEditVenture = { onEvent(GrowthEvent.OpenVentureEditor(venture)) },
                    onEditUpdate = { upd -> onEvent(GrowthEvent.OpenVentureUpdateEditor(venture, upd)) },
                )
            }
        }
    }
}

@Composable
private fun CertsTalksSectionContent(
    state: GrowthUiState.Content,
    onEvent: (GrowthEvent) -> Unit,
) {
    ProcessSectionHeader(
        title = "Certs & Talks",
        count = state.certTalks.size,
        actionLabel = "+ Add",
        onAction = { onEvent(GrowthEvent.OpenCertTalkEditor()) },
    )

    if (state.certTalks.isEmpty()) {
        ProcessEmptyState(
            title = "No milestones yet",
            description = "Track certifications, exams, or talks & workshops here.",
            actionLabel = "Add First Milestone",
            onAction = { onEvent(GrowthEvent.OpenCertTalkEditor()) },
        )
    } else {
        ProcessGroupedCard {
            state.certTalks.forEachIndexed { idx, item ->
                if (idx > 0) ProcessInsetDivider(startIndent = 56.dp)
                CertTalkItemRow(
                    item = item,
                    onToggleDone = { onEvent(GrowthEvent.SetCertTalkDone(item.id, done = !item.isDone)) },
                    onEdit = { onEvent(GrowthEvent.OpenCertTalkEditor(item)) },
                )
            }
        }
    }
}
