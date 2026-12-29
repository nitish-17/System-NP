package com.np.process.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <W> ProcessExportReportDialog(
    title: String,
    windows: List<W>,
    selectedWindow: W,
    windowLabel: (W) -> String,
    onSelectWindow: (W) -> Unit,
    reportText: String,
    clipboardLabel: String,
    shareSubject: String,
    shareChooserTitle: String,
    statusMessage: String?,
    onActionStatus: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    previewMinHeight: Dp = 120.dp,
    previewMaxHeight: Dp = 240.dp,
    controlsContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 480.dp)
                    .imePadding()
                    .padding(vertical = 12.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = ProcessSpacing.lg, vertical = 14.dp),
                )
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ProcessSpacing.lg, vertical = ProcessSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm),
                    ) {
                        windows.forEach { window ->
                            ProcessChip(
                                label = windowLabel(window),
                                selected = selectedWindow == window,
                                onClick = { onSelectWindow(window) },
                            )
                        }
                    }

                    controlsContent?.invoke(this)

                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(min = previewMinHeight, max = previewMaxHeight),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
                    ) {
                        Text(
                            text = reportText,
                            style = ProcessTokens.textStyles.bodyTabular,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier =
                                Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                        )
                    }

                    if (statusMessage != null) {
                        ProcessStatusBanner(
                            message = statusMessage,
                            tone = ProcessTone.Accent,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = ProcessSpacing.hairline,
                    color = ProcessTokens.colors.hairlineDivider,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ProcessSpacing.sm, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    TextButton(
                        onClick = {
                            val copied = copyPlainTextToClipboard(context, clipboardLabel, reportText)
                            onActionStatus(
                                if (copied) "Copied to clipboard." else "Unable to access clipboard.",
                            )
                        },
                    ) { Text("Copy") }
                    TextButton(
                        onClick = {
                            val shared =
                                sharePlainText(
                                    context = context,
                                    subject = shareSubject,
                                    chooserTitle = shareChooserTitle,
                                    text = reportText,
                                )
                            if (!shared) {
                                onActionStatus("No app available to share text.")
                            }
                        },
                    ) { Text("Share") }
                }
            }
        }
    }
}
