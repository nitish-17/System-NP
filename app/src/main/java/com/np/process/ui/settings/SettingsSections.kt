package com.np.process.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.ui.common.ProcessChevron
import com.np.process.ui.common.ProcessGroupedCard
import com.np.process.ui.common.ProcessInsetDivider
import com.np.process.ui.common.ProcessListRow
import com.np.process.ui.common.ProcessMetricRow
import com.np.process.ui.common.ProcessSectionHeader
import com.np.process.ui.common.formatDisplayDate
import com.np.process.ui.common.formatWeightKg
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens
import java.time.LocalDate

// State: state/settings.md#2-capabilities
@Composable
internal fun ProfileSection(
    profileBaseline: ProfileBaseline,
    today: LocalDate,
    isBusy: Boolean,
    onEdit: () -> Unit,
) {
    val ageYears = ProfilePolicies.computeAgeYears(profileBaseline.dateOfBirth, today)
    val dobDisplay =
        when {
            profileBaseline.dateOfBirth == null -> "Not set"
            ageYears != null -> "${formatDisplayDate(profileBaseline.dateOfBirth)} (Age $ageYears)"
            else -> formatDisplayDate(profileBaseline.dateOfBirth)
        }
    val lifeExpectancyDisplay = profileBaseline.lifeExpectancyYears?.let { "${it.value} years" } ?: "Not set"
    val weightDisplay = profileBaseline.weightKg?.let(::formatWeightKg) ?: "Not set"

    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(
            title = "Profile",
            actionLabel = if (!isBusy) "Edit" else null,
            onAction = if (!isBusy) onEdit else null,
        )
        ProcessGroupedCard(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isBusy, role = Role.Button, onClick = onEdit),
            contentPadding =
                PaddingValues(
                    horizontal = ProcessSpacing.rowHorizontal,
                    vertical = ProcessSpacing.rowVertical,
                ),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.sm)) {
                ProcessMetricRow(label = "Date of Birth", value = dobDisplay)
                ProcessInsetDivider()
                ProcessMetricRow(label = "Life Expectancy", value = lifeExpectancyDisplay)
                ProcessInsetDivider()
                ProcessMetricRow(label = "Weight", value = weightDisplay)
            }
        }
    }
}

@Composable
internal fun BackupAndRestoreSection(
    isBusy: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onImport: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(title = "Backup & Restore")
        ProcessGroupedCard {
            ProcessListRow(
                title = "Save",
                subtitle = "Export JSON backup to Downloads",
                trailing = { ProcessChevron() },
                onClick = if (!isBusy) onSave else null,
                dimmed = isBusy,
            )
            ProcessInsetDivider()
            ProcessListRow(
                title = "Share",
                subtitle = "Send JSON backup via apps",
                trailing = { ProcessChevron() },
                onClick = if (!isBusy) onShare else null,
                dimmed = isBusy,
            )
            ProcessInsetDivider()
            ProcessListRow(
                title = "Import",
                subtitle = "Restore records and preferences from file",
                trailing = { ProcessChevron() },
                onClick = if (!isBusy) onImport else null,
                dimmed = isBusy,
            )
        }
    }
}

@Composable
internal fun ProgressionSection(
    currentLevel: Int,
    isBusy: Boolean,
    onSetLevel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(title = "Progression")
        ProcessGroupedCard {
            ProcessListRow(
                title = "Set Level",
                subtitle = "Current: Level $currentLevel · Change level without altering records",
                trailing = { ProcessChevron() },
                onClick = if (!isBusy) onSetLevel else null,
                dimmed = isBusy,
            )
        }
    }
}

@Composable
internal fun DataAndPrivacySection(
    isBusy: Boolean,
    onResetAllData: () -> Unit,
) {
    val dangerColor = ProcessTokens.colors.danger
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(title = "Data & Privacy")
        ProcessGroupedCard {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isBusy, onClick = onResetAllData)
                        .padding(
                            horizontal = ProcessSpacing.rowHorizontal,
                            vertical = ProcessSpacing.rowVertical,
                        ),
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Reset All Data",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isBusy) dangerColor.copy(alpha = 0.5f) else dangerColor,
                    )
                    Text(
                        text = "Permanently delete all local records and reset preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ProcessChevron(color = dangerColor.copy(alpha = if (isBusy) 0.35f else 0.75f))
            }
        }
    }
}

internal const val SYSTEM_NP_REPO_URL = "https://github.com/nitish-17/System-NP"

@Composable
internal fun AboutSection(
    onOpenRepo: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(title = "About")
        ProcessGroupedCard {
            ProcessListRow(
                title = "Open-source app",
                subtitle = SYSTEM_NP_REPO_URL,
                trailing = { ProcessChevron() },
                onClick = onOpenRepo,
            )
        }
    }
}
