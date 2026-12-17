package com.np.process.ui.movement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.movement.MovementFocus
import com.np.process.domain.movement.MovementPolicies
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.nextactions.NextActionParentItems
import com.np.process.ui.common.FocusNextActionsCard
import com.np.process.ui.common.FocusTabStrip
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessEmptyState
import com.np.process.ui.common.processSectionHeaderItem
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import com.np.process.ui.theme.tabular

internal fun LazyListScope.strengthSectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
    onSliceFocus: (MovementFocus) -> Unit,
    onOpenPipeline: () -> Unit,
) {
    weeklyRhythmCardItem(
        section = MovementSection.STRENGTH,
        eyebrow = "Weekly Strength Rhythm",
        progress = state.strengthProgress,
        today = state.today,
        onEvent = onEvent,
    )
    movementFocusSectionItems(
        section = MovementSection.STRENGTH,
        title = "Focus Sub-Tabs",
        state = state,
        onEvent = onEvent,
        onSliceFocus = onSliceFocus,
        onOpenPipeline = onOpenPipeline,
    )
}

internal fun LazyListScope.mobilitySectionItems(
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
    onSliceFocus: (MovementFocus) -> Unit,
    onOpenPipeline: () -> Unit,
) {
    weeklyRhythmCardItem(
        section = MovementSection.MOBILITY,
        eyebrow = "Weekly Mobility Rhythm",
        progress = state.mobilityProgress,
        today = state.today,
        onEvent = onEvent,
    )
    movementFocusSectionItems(
        section = MovementSection.MOBILITY,
        title = "Focus Sub-Tabs",
        state = state,
        onEvent = onEvent,
        onSliceFocus = onSliceFocus,
        onOpenPipeline = onOpenPipeline,
    )
}

private fun LazyListScope.weeklyRhythmCardItem(
    section: MovementSection,
    eyebrow: String,
    progress: WeeklyRhythmProgress,
    today: java.time.LocalDate,
    onEvent: (MovementEvent) -> Unit,
) {
    val prefix = section.name.lowercase()
    item(key = "${prefix}_weekly_rhythm", contentType = "weekly_rhythm") {
        MovementRhythmCard(
            eyebrow = eyebrow,
            completedThisWeek = progress.completedThisWeek,
            targetPerWeek = progress.targetPerWeek,
            weekStart = progress.weekStart,
            weekEnd = progress.weekEnd,
            unitSingular = "session",
            unitPlural = "sessions",
            nextOnDate = progress.nextOnDate,
            today = today,
            onToggleTomorrow = { onEvent(MovementEvent.SetNextOnTomorrow(section)) },
            onPickNextOnDate = { onEvent(MovementEvent.OpenNextOnDatePicker(section)) },
            onClearNextOnDate = { onEvent(MovementEvent.ClearNextOnDate(section)) },
            onEditTarget = { onEvent(MovementEvent.OpenWeeklyTargetEditor(section)) },
        )
    }
}

internal fun LazyListScope.movementFocusSectionItems(
    section: MovementSection,
    title: String,
    state: MovementUiState.Content,
    onEvent: (MovementEvent) -> Unit,
    onSliceFocus: (MovementFocus) -> Unit,
    onOpenPipeline: () -> Unit,
) {
    val focuses = MovementPolicies.focusesForSection(state.focuses, section)
    val prefix = section.name.lowercase()

    processSectionHeaderItem(
        key = "${prefix}_focus_header",
        title = title,
        count = focuses.size.takeIf { it > 0 },
        actionLabel = "+ Add",
        onAction = { onEvent(MovementEvent.OpenFocusEditor(section)) },
        topSpacing = ProcessSpacing.sectionGap,
    )

    if (focuses.isEmpty()) {
        val (emptyTitle, emptyDesc) =
            when (section) {
                MovementSection.RUNNING ->
                    "No drills or prep focuses yet" to
                        "Add a focus sub-tab like Drills or Strides to slice Next-Actions into the Pipeline."
                MovementSection.STRENGTH ->
                    "No strength focuses yet" to
                        "Add a focus sub-tab like Legs, Push, Pull, or Core to slice Next-Actions into the Pipeline."
                MovementSection.MOBILITY ->
                    "No mobility focuses yet" to
                        "Add a focus sub-tab like Hips, Spine, or Yoga to slice Next-Actions into the Pipeline."
            }
        item(key = "${prefix}_focus_empty", contentType = "empty_card") {
            ProcessEmptyState(
                title = emptyTitle,
                description = emptyDesc,
                actionLabel = "+ Add Focus",
                onAction = { onEvent(MovementEvent.OpenFocusEditor(section)) },
            )
        }
        return
    }

    val selectedId = state.selectedFocusIds[section]
    val activeFocus = focuses.firstOrNull { it.id == selectedId } ?: focuses.first()
    val focusItems = state.focusNextActionsByFocusId[activeFocus.id.value] ?: NextActionParentItems()

    item(key = "${prefix}_focus_tabs", contentType = "focus_tabs") {
        FocusTabStrip(
            focuses = focuses,
            activeFocusId = activeFocus.id.value,
            focusIdOf = { it.id.value },
            focusNameOf = { it.name },
            onSelectFocus = { focus -> onEvent(MovementEvent.SelectFocus(section, focus.id)) },
            modifier = Modifier.padding(bottom = ProcessSpacing.sm),
        )
    }

    item(key = "${prefix}_active_focus_card", contentType = "active_focus_card") {
        FocusNextActionsCard(
            focusName = activeFocus.name,
            items = focusItems,
            onSlice = { onSliceFocus(activeFocus) },
            onRename = { onEvent(MovementEvent.OpenFocusEditor(section, activeFocus)) },
            onDelete = { onEvent(MovementEvent.RequestDeleteFocus(activeFocus)) },
            onOpenPipeline = onOpenPipeline,
        )
    }
}

@Composable
internal fun SessionHistoryRow(
    primary: String,
    secondary: String?,
    onEdit: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = ProcessSpacing.rowHorizontal, vertical = ProcessSpacing.rowVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = primary,
                style = MaterialTheme.typography.bodyLarge.tabular().copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
                    style = ProcessTokens.textStyles.bodyTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ProcessChevron()
    }
}
