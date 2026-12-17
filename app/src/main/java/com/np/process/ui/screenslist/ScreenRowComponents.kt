package com.np.process.ui.screenslist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.np.process.R
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.ui.common.ProcessStatusPill
import com.np.process.ui.common.ProcessTone
import com.np.process.ui.navigation.resolveTint
import com.np.process.ui.navigation.toDrawableRes
import com.np.process.ui.theme.ProcessSpacing
import com.np.process.ui.theme.ProcessTokens

// State: state/screens-list.md#3-user-actions
@Composable
fun RareScreenRow(
    screen: ScreenDescriptor,
    onOpen: () -> Unit,
    onPin: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpen)
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(screen.icon.toDrawableRes()),
            contentDescription = null,
            tint = screen.icon.resolveTint(MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = screen.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onPin,
            modifier = Modifier.size(ProcessSpacing.minTouchTarget),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_pin),
                contentDescription = "Pin ${screen.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun PinnedScreenRow(
    screen: ScreenDescriptor,
    position: Int,
    isScreenOne: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canUnpin: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUnpin: () -> Unit,
) {
    val disabledTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onOpen)
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(screen.icon.toDrawableRes()),
            contentDescription = null,
            tint = screen.icon.resolveTint(MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f).padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = screen.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isScreenOne) {
                ProcessStatusPill(
                    text = "Screen 1",
                    tone = ProcessTone.Accent,
                )
            } else {
                Text(
                    text = "#$position",
                    style = ProcessTokens.textStyles.labelTabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.size(ProcessSpacing.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up),
                    contentDescription = "Move ${screen.title} up",
                    tint = if (canMoveUp) MaterialTheme.colorScheme.onSurface else disabledTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.size(ProcessSpacing.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = "Move ${screen.title} down",
                    tint = if (canMoveDown) MaterialTheme.colorScheme.onSurface else disabledTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onUnpin,
                enabled = canUnpin,
                modifier = Modifier.size(ProcessSpacing.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin_filled),
                    contentDescription = "Unpin ${screen.title}",
                    tint = if (canUnpin) MaterialTheme.colorScheme.primary else disabledTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
