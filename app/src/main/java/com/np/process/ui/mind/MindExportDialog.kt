package com.np.process.ui.mind

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.mind.ReflectionExportWindow
import com.np.process.ui.common.ProcessCheckbox
import com.np.process.ui.common.ProcessExportReportDialog
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.theme.ProcessSpacing

@Composable
internal fun ReflectionExportDialog(
    state: ReflectionExportDialogState,
    onEvent: (MindEvent) -> Unit,
) {
    ProcessExportReportDialog(
        title = "AI Reflection Export",
        windows = ReflectionExportWindow.entries,
        selectedWindow = state.options.window,
        windowLabel = { it.label },
        onSelectWindow = { window -> onEvent(MindEvent.SelectExportWindow(window)) },
        reportText = state.reportText,
        clipboardLabel = "AI Reflection Export",
        shareSubject = "AI Reflection Export",
        shareChooserTitle = "Share Reflection Export",
        statusMessage = state.statusMessage,
        onActionStatus = { message -> onEvent(MindEvent.ExportActionStatus(message)) },
        onDismiss = { onEvent(MindEvent.CloseExportDialog) },
        previewMinHeight = 100.dp,
        previewMaxHeight = 210.dp,
        controlsContent = {
            ProcessGroupedCard {
                ExportToggleRow(
                    label = "Journal entries",
                    checked = state.options.includeJournal,
                    onToggle = { onEvent(MindEvent.ToggleExportJournal) },
                )
                ProcessInsetDivider(startIndent = 48.dp)
                ExportToggleRow(
                    label = "Writing pieces",
                    checked = state.options.includeWriting,
                    onToggle = { onEvent(MindEvent.ToggleExportWriting) },
                )
                ProcessInsetDivider(startIndent = 48.dp)
                ExportToggleRow(
                    label = "Personal principles",
                    checked = state.options.includePersonalPrinciples,
                    onToggle = { onEvent(MindEvent.ToggleExportPrinciples) },
                )
                ProcessInsetDivider(startIndent = 48.dp)
                ExportToggleRow(
                    label = "Me Focus / Life Pillars note",
                    checked = state.options.includeMeFocus,
                    onToggle = { onEvent(MindEvent.ToggleExportMeFocus) },
                )
            }
        },
    )
}

@Composable
private fun ExportToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ProcessCheckbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            isCircular = false,
            contentDescription = label,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
