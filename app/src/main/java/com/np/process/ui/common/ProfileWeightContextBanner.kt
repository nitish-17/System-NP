package com.np.process.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.np.process.domain.settings.WeightKg
import com.np.process.ui.theme.ProcessSpacing

@Composable
internal fun ProfileWeightContextBanner(
    weightKg: WeightKg,
    modifier: Modifier = Modifier,
) {
    ProcessGroupedCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ProcessSpacing.rowHorizontal, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Weight (Profile)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProcessStatusPill(
                text = formatWeightKg(weightKg),
                tone = ProcessTone.Accent,
            )
        }
    }
}
