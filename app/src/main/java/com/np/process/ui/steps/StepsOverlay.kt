package com.np.process.ui.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.np.process.R
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionsParentLoadState
import com.np.process.domain.nextactions.NextActionsPolicies
import com.np.process.domain.steps.ItemStep
import com.np.process.domain.steps.ItemStepMode
import com.np.process.domain.steps.StepTarget
import com.np.process.domain.steps.StepsLoadState
import com.np.process.domain.steps.StepsPolicies
import com.np.process.ui.common.FocusTabStrip
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessClearDeleteDialog
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.ProcessErrorState
import com.np.process.ui.common.ProcessFormDialog
import com.np.process.ui.common.ProcessInlineErrorBanner
import com.np.process.ui.common.ProcessLoadingState
import com.np.process.ui.common.ProcessPaperInputBar
import com.np.process.ui.common.ProcessPaperTopBar
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatShortDate
import com.np.process.ui.responsibilities.TaskPromotionDialogHost
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

// State: state/steps.md#4-overlay-states
@Composable
fun StepsOverlay(
    state: StepsOverlayUiState.Open,
    onEvent: (StepsOverlayEvent) -> Unit,
    modifier: Modifier = Modifier,
    onSliceAction: (String, NextActionParentRef, String) -> Unit = { _, _, _ -> },
    onEditParent: (StepTarget) -> Unit = {},
    onOpenPipeline: () -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
        ) {
            StepsOverlayHeader(
                title = state.title,
                subtitle = state.subtitle,
                canEditParent = state.canEditParent,
                onEditParent = { onEditParent(state.target) },
                onSlice = { onSliceAction("", state.target.toNextActionParentRef(), state.title) },
                onClose = { onEvent(StepsOverlayEvent.Close) },
            )
            InspectorTabBar(
                activeTab = state.activeTab,
                stepsCount = state.steps.size,
                nextActionsCount = state.nextActions.queued.size + state.nextActions.completed.size,
                onSelectTab = { tab -> onEvent(StepsOverlayEvent.SelectTab(tab)) },
            )

            when (state.activeTab) {
                ItemInspectorTab.STEPS -> {
                    when (val loadState = state.loadState) {
                        StepsLoadState.Loading -> ProcessLoadingState(modifier = Modifier.weight(1f))
                        is StepsLoadState.Error ->
                            ProcessErrorState(
                                message = loadState.message,
                                onRetry = { onEvent(StepsOverlayEvent.RetryLoad) },
                                modifier = Modifier.weight(1f),
                            )
                        is StepsLoadState.Loaded -> {
                            StepsOverlayLoadedBody(
                                state = state,
                                steps = loadState.steps,
                                onEvent = onEvent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                ItemInspectorTab.NEXT_ACTIONS -> {
                    InspectorNextActionsTabBody(
                        state = state,
                        onSlice = { onSliceAction("", state.target.toNextActionParentRef(), state.title) },
                        onOpenPipeline = onOpenPipeline,
                        onRetry = { onEvent(StepsOverlayEvent.RetryNextActionsLoad) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    state.editingStep?.let { editor ->
        StepEditDialog(
            editor = editor,
            onSliceStep = { stepText ->
                onEvent(StepsOverlayEvent.CloseEditStep)
                onSliceAction(stepText, state.target.toNextActionParentRef(), state.title)
            },
            onEvent = onEvent,
        )
    }

    state.promotionDialog?.let { promotion ->
        TaskPromotionDialogHost(
            state = promotion,
            onSelectDestination = { dest -> onEvent(StepsOverlayEvent.SelectLogDestination(dest)) },
            onUpdateTaskForm = { transform -> onEvent(StepsOverlayEvent.UpdatePromotionTaskForm(transform)) },
            onUpdateRoutineForm = { transform -> onEvent(StepsOverlayEvent.UpdatePromotionRoutineForm(transform)) },
            onSavePromotion = { onEvent(StepsOverlayEvent.SavePromotion) },
            onDismiss = { onEvent(StepsOverlayEvent.ClosePromotionDialog) },
        )
    }

    state.clearDialog?.let { clearState ->
        val count = state.steps.size
        ProcessClearDeleteDialog(
            title = "Clear Steps?",
            message =
                "This will remove all $count ${if (count == 1) "step" else "steps"} for this item. " +
                    "Earned XP is kept. Type \"delete\" below to confirm.",
            input = clearState.input,
            isConfirmed = clearState.isConfirmed,
            isClearing = clearState.isClearing,
            errorMessage = clearState.errorMessage,
            onInputChange = { onEvent(StepsOverlayEvent.UpdateClearInput(it)) },
            onConfirm = { onEvent(StepsOverlayEvent.ConfirmClearAll) },
            onDismiss = { onEvent(StepsOverlayEvent.DismissClearDialog) },
        )
    }
}

@Composable
private fun StepsOverlayHeader(
    title: String,
    subtitle: String?,
    canEditParent: Boolean,
    onEditParent: () -> Unit,
    onSlice: () -> Unit,
    onClose: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = ProcessSpacing.screenHorizontal, end = ProcessSpacing.xs, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (canEditParent) {
                TextButton(
                    onClick = onEditParent,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Edit")
                }
            }
            ProcessChip(
                label = "+ Slice",
                selected = true,
                onClick = onSlice,
            )
            TextButton(
                onClick = onClose,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text("Close")
            }
        }
        HorizontalDivider(
            thickness = ProcessSpacing.hairline,
            color = ProcessTokens.colors.hairlineDivider,
        )
    }
}

@Composable
private fun InspectorTabBar(
    activeTab: ItemInspectorTab,
    stepsCount: Int,
    nextActionsCount: Int,
    onSelectTab: (ItemInspectorTab) -> Unit,
) {
    FocusTabStrip(
        focuses = listOf(ItemInspectorTab.STEPS, ItemInspectorTab.NEXT_ACTIONS),
        activeFocusId = activeTab.ordinal.toLong(),
        focusIdOf = { it.ordinal.toLong() },
        focusNameOf = { tab ->
            when (tab) {
                ItemInspectorTab.STEPS -> if (stepsCount > 0) "Steps ($stepsCount)" else "Steps"
                ItemInspectorTab.NEXT_ACTIONS -> if (nextActionsCount > 0) "Next Actions ($nextActionsCount)" else "Next Actions"
            }
        },
        onSelectFocus = onSelectTab,
        modifier = Modifier.background(MaterialTheme.colorScheme.surface),
    )
}

@Composable
private fun InspectorNextActionsTabBody(
    state: StepsOverlayUiState.Open,
    onSlice: () -> Unit,
    onOpenPipeline: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val actionsState = state.nextActionsLoadState) {
        NextActionsParentLoadState.Loading -> ProcessLoadingState(modifier = modifier)
        is NextActionsParentLoadState.Error ->
            ProcessErrorState(
                message = actionsState.message,
                onRetry = onRetry,
                modifier = modifier,
            )
        is NextActionsParentLoadState.Loaded -> {
            val items = actionsState.items
            if (items.queued.isEmpty() && items.completed.isEmpty()) {
                Box(
                    modifier = modifier.fillMaxWidth().padding(ProcessSpacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    ProcessEmptyState(
                        title = "No Next-Actions yet",
                        description = "Slice a 15–60m action from this item to queue it in your Next-Actions Pipeline.",
                        actionLabel = "+ Slice Next-Action",
                        onAction = onSlice,
                        insideCard = true,
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxWidth(),
                    contentPadding =
                        PaddingValues(
                            horizontal = ProcessSpacing.screenHorizontal,
                            vertical = ProcessSpacing.screenVertical,
                        ),
                    verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                ) {
                    item(key = "inspector_actions_summary") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val totalMinText = NextActionsPolicies.formatMinutesCompact(items.totalLoggedMinutes)
                            Text(
                                text = "${items.completed.size} done · $totalMinText invested",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ProcessChip(label = "+ Slice", selected = true, onClick = onSlice)
                        }
                    }

                    if (items.queued.isNotEmpty()) {
                        item(key = "inspector_queued_header") {
                            Text(
                                text = "QUEUED IN PIPELINE (${items.queued.size})",
                                style = ProcessTokens.textStyles.sectionHeader,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        itemsIndexed(
                            items = items.queued,
                            key = { _, item -> "parent_queued_${item.id.value}" },
                        ) { index, item ->
                            InspectorNextActionRow(
                                item = item,
                                isCompleted = false,
                                onClick = onOpenPipeline,
                            )
                            if (index < items.queued.lastIndex) {
                                HorizontalDivider(
                                    thickness = ProcessSpacing.hairline,
                                    color = ProcessTokens.colors.hairlineDivider,
                                )
                            }
                        }
                    }

                    if (items.completed.isNotEmpty()) {
                        item(key = "inspector_completed_header") {
                            Text(
                                text = "COMPLETED HISTORY (${items.completed.size})",
                                style = ProcessTokens.textStyles.sectionHeader,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        itemsIndexed(
                            items = items.completed,
                            key = { _, item -> "parent_done_${item.id.value}" },
                        ) { index, item ->
                            InspectorNextActionRow(
                                item = item,
                                isCompleted = true,
                                onClick = null,
                            )
                            if (index < items.completed.lastIndex) {
                                HorizontalDivider(
                                    thickness = ProcessSpacing.hairline,
                                    color = ProcessTokens.colors.hairlineDivider,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectorNextActionRow(
    item: NextActionItem,
    isCompleted: Boolean,
    onClick: (() -> Unit)?,
) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    val rowModifier =
        if (onClick != null) {
            Modifier.fillMaxWidth().clickable(onClick = onClick)
        } else {
            Modifier.fillMaxWidth().clickable { expanded = !expanded }
        }
    Column(
        modifier = rowModifier.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (isCompleted) "✓ ${item.action}" else item.action,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!isCompleted) {
                ProcessStatusPill(
                    text = "#${item.queuePosition ?: "-"} in Pipeline ›",
                    tone = ProcessTone.Accent,
                )
            }
            val actualText =
                if (item.timeLogs.isNotEmpty()) {
                    "${NextActionsPolicies.formatMinutesCompact(item.totalLoggedMinutes)} (${NextActionsPolicies.formatTimeLogsBreakdown(item.timeLogs)})"
                } else {
                    "0m"
                }
            ProcessStatusPill(
                text = "$actualText · Est ${item.estimate.label}",
                tone = if (isCompleted) ProcessTone.Success else ProcessTone.Neutral,
            )
            if (isCompleted) {
                item.completedDate?.let { date ->
                    ProcessStatusPill(text = formatShortDate(date), tone = ProcessTone.Neutral)
                }
            }
        }
        if (expanded || !isCompleted) {
            Text(
                text = "Criteria: ${item.successCriteria}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) 10 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StepsOverlayLoadedBody(
    state: StepsOverlayUiState.Open,
    steps: List<ItemStep>,
    onEvent: (StepsOverlayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var previousCount by remember(state.target) { mutableIntStateOf(steps.size) }

    LaunchedEffect(state.target, steps.size) {
        if (steps.size > previousCount && steps.isNotEmpty()) {
            listState.animateScrollToItem(steps.lastIndex)
        }
        previousCount = steps.size
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ProcessPaperTopBar(
            countLabel = if (steps.isEmpty()) "Steps" else StepsPolicies.formatStepCountLabel(steps.size),
            canClear = state.canClear,
            onClearClick = { onEvent(StepsOverlayEvent.OpenClearDialog) },
        )

        if (state.inlineErrorMessage != null) {
            ProcessInlineErrorBanner(
                message = state.inlineErrorMessage,
                onDismiss = { onEvent(StepsOverlayEvent.DismissInlineError) },
                modifier =
                    Modifier.padding(
                        horizontal = ProcessSpacing.screenHorizontal,
                        vertical = ProcessSpacing.xs,
                    ),
            )
        }

        if (steps.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = ProcessSpacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No steps yet — break it down below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = ProcessSpacing.xs),
            ) {
                itemsIndexed(
                    items = steps,
                    key = { _, step -> step.id.value },
                    contentType = { _, _ -> "item_step" },
                ) { index, step ->
                    ItemStepRow(
                        indexZeroBased = index,
                        step = step,
                        canMoveUp = index > 0,
                        canMoveDown = index < steps.lastIndex,
                        onToggleMode = { onEvent(StepsOverlayEvent.ToggleMode(step.id)) },
                        onToggleChecked = { onEvent(StepsOverlayEvent.ToggleChecked(step.id)) },
                        onEdit = { onEvent(StepsOverlayEvent.OpenEditStep(step)) },
                        onMoveUp = { onEvent(StepsOverlayEvent.MoveStepUp(step.id)) },
                        onMoveDown = { onEvent(StepsOverlayEvent.MoveStepDown(step.id)) },
                    )
                    if (index < steps.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = ProcessSpacing.screenHorizontal),
                            thickness = ProcessSpacing.hairline,
                            color = ProcessTokens.colors.hairlineDivider,
                        )
                    }
                }
            }
        }

        ProcessPaperInputBar(
            text = state.inputText,
            placeholder = "Add a step...",
            canInsert = state.canInsert,
            isInserting = state.isInserting,
            onTextChange = { onEvent(StepsOverlayEvent.UpdateInput(it)) },
            onInsert = { onEvent(StepsOverlayEvent.InsertStep) },
        )
    }
}

@Composable
private fun ItemStepRow(
    indexZeroBased: Int,
    step: ItemStep,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleMode: () -> Unit,
    onToggleChecked: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(
                    start = ProcessSpacing.sm,
                    top = 8.dp,
                    end = ProcessSpacing.xs,
                    bottom = 8.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
    ) {
        when (step.mode) {
            ItemStepMode.NUMBER -> {
                Box(
                    modifier =
                        Modifier
                            .width(ProcessSpacing.minTouchTarget)
                            .clip(MaterialTheme.shapes.small)
                            .semantics { contentDescription = "Switch step ${indexZeroBased + 1} to checkbox" }
                            .clickable(role = Role.Button, onClick = onToggleMode)
                            .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = StepsPolicies.formatStepNumberLabel(indexZeroBased),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            ItemStepMode.CHECKBOX -> {
                ProcessCheckbox(
                    checked = step.isChecked,
                    onCheckedChange = { onToggleChecked() },
                    isCircular = false,
                    contentDescription = if (step.isChecked) "Uncheck step" else "Check step",
                    onLongClick = onToggleMode,
                )
            }
        }

        Text(
            text = step.text,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up),
                    contentDescription = "Move step up",
                    tint =
                        if (canMoveUp) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = "Move step down",
                    tint =
                        if (canMoveDown) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun StepEditDialog(
    editor: StepEditorState,
    onSliceStep: (String) -> Unit,
    onEvent: (StepsOverlayEvent) -> Unit,
) {
    ProcessFormDialog(
        title = "Edit step",
        isSaving = editor.isSaving,
        errorMessage = editor.saveError,
        onDismiss = { onEvent(StepsOverlayEvent.CloseEditStep) },
        onConfirm = { onEvent(StepsOverlayEvent.SaveEditStep) },
        onDelete = { onEvent(StepsOverlayEvent.DeleteStep(editor.stepId)) },
        secondaryActionLabel = "Move",
        secondaryActionEnabled = editor.textInput.isNotBlank(),
        onSecondaryAction = { onEvent(StepsOverlayEvent.OpenLogDestinationPicker) },
    ) {
        OutlinedTextField(
            value = editor.textInput,
            onValueChange = { onEvent(StepsOverlayEvent.UpdateEditText(it)) },
            label = { Text("Step") },
            isError = editor.textError != null,
            supportingText = editor.textError?.let { msg -> { Text(msg) } },
            minLines = 2,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        ProcessChip(
            label = "Slice into Next-Action",
            selected = false,
            enabled = editor.textInput.isNotBlank() && !editor.isSaving,
            onClick = { onSliceStep(editor.textInput.trim()) },
        )
    }
}
