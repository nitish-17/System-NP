package com.np.process.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.ui.theme.ProcessTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// State: state/_app.md#4-design--interaction-system
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProcessDatePickerDialog(
    initialDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedMillis = pickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val picked =
                            Instant
                                .ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        onSelectDate(picked)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
fun ProcessDateFieldRow(
    label: String,
    date: LocalDate?,
    today: LocalDate,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
    emptyLabel: String = "Not set",
    onQuickToday: (() -> Unit)? = null,
    onQuickYesterday: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
) {
    val valueText =
        if (date != null) {
            val relative = formatRelativeDateLabel(date, today)
            val full = formatDisplayDate(date)
            if (relative == full) full else "$relative · $full"
        } else {
            emptyLabel
        }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = ProcessTokens.textStyles.labelTabular,
                color = if (date != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProcessChip(
                label = "Pick date",
                selected = false,
                onClick = onPickDate,
            )
            if (onQuickToday != null) {
                ProcessChip(
                    label = "Today",
                    selected = date == today,
                    onClick = onQuickToday,
                )
            }
            if (onQuickYesterday != null) {
                ProcessChip(
                    label = "Yesterday",
                    selected = date == today.minusDays(1),
                    onClick = onQuickYesterday,
                )
            }
            if (onClear != null && date != null) {
                ProcessChip(
                    label = "Clear",
                    selected = false,
                    onClick = onClear,
                )
            }
        }
    }
}
