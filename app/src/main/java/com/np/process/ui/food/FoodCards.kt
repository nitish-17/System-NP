package com.np.process.ui.food

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.domain.me.WeightSnapshot
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessChip
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

@Composable
internal fun DateNavigationCard(
    selectedDate: LocalDate,
    today: LocalDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onJumpToToday: () -> Unit,
) {
    ProcessGroupedCard(
        contentPadding = PaddingValues(horizontal = ProcessSpacing.xs, vertical = ProcessSpacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.xs),
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.size(44.dp),
            ) {
                ProcessChevron(
                    modifier = Modifier.rotate(180f),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onPickDate)
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDisplayDate(selectedDate),
                    style = ProcessTokens.textStyles.cardMetric,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selectedDate == today) {
                    ProcessStatusPill(
                        text = "Today",
                        tone = ProcessTone.Accent,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier.size(44.dp),
            ) {
                ProcessChevron(color = MaterialTheme.colorScheme.onSurface)
            }
            if (selectedDate != today) {
                ProcessChip(
                    label = "Today",
                    selected = false,
                    onClick = onJumpToToday,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
internal fun WeightContextBanner(latestWeight: WeightSnapshot) {
    ProcessGroupedCard(
        contentPadding = PaddingValues(horizontal = ProcessSpacing.rowHorizontal, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Latest weight (Me)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProcessStatusPill(
                text = "${formatWeightKg(latestWeight.weightKg)} · ${formatDisplayDate(latestWeight.date)}",
                tone = ProcessTone.Accent,
            )
        }
    }
}
