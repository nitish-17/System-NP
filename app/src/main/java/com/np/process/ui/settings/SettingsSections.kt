package com.np.process.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.np.process.domain.settings.ProfileBaseline
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.domain.settings.ThemeMode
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
internal fun AppearanceSection(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProcessSpacing.itemGap)) {
        ProcessSectionHeader(title = "Appearance")
        ProcessGroupedCard {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = ProcessSpacing.rowHorizontal,
                            vertical = ProcessSpacing.rowVertical,
                        ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ProcessSpacing.md),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (themeMode == ThemeMode.DARK) "Dark" else "Light",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ThemeOptionButton(
                            label = "Light",
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                        )
                        ThemeOptionButton(
                            label = "Dark",
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { onSelectThemeMode(ThemeMode.DARK) },
                        )
                    }
                }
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
            Text(
                text = "Save a full JSON backup to Downloads, share via apps, or import an existing backup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = ProcessSpacing.rowHorizontal,
                            vertical = ProcessSpacing.rowVertical,
                        ),
            )
            ProcessInsetDivider()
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

@Composable
private fun ThemeOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.extraSmall
    Surface(
        modifier =
            Modifier
                .heightIn(min = ProcessSpacing.minTouchTarget)
                .clip(shape)
                .clickable(role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        border =
            if (selected) {
                BorderStroke(ProcessSpacing.hairline, ProcessTokens.colors.cardBorder)
            } else {
                null
            },
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}
