package com.np.process.ui.food

import androidx.compose.runtime.Composable
import com.np.process.domain.food.ExportWindow
import com.np.process.ui.common.ProcessExportReportDialog

@Composable
internal fun ExportReportDialog(
    state: ExportReportState,
    onEvent: (FoodEvent) -> Unit,
) {
    ProcessExportReportDialog(
        title = "AI Report Export",
        windows = ExportWindow.entries,
        selectedWindow = state.window,
        windowLabel = { it.label },
        onSelectWindow = { window -> onEvent(FoodEvent.SelectExportWindow(window)) },
        reportText = state.reportText,
        clipboardLabel = "Food Report",
        shareSubject = "Food Log Report",
        shareChooserTitle = "Share Food Report",
        statusMessage = state.statusMessage,
        onActionStatus = { message -> onEvent(FoodEvent.ReportActionStatus(message)) },
        onDismiss = { onEvent(FoodEvent.CloseExportReport) },
    )
}
