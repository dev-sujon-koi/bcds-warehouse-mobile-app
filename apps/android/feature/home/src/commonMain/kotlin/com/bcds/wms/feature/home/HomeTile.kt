package com.bcds.wms.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bcds.wms.core.designsystem.component.BcdsCard
import com.bcds.wms.core.designsystem.component.IconBadge
import com.bcds.wms.core.designsystem.component.PillTone
import com.bcds.wms.core.designsystem.component.StatusPill

/**
 * A large, glove-friendly navigation tile on the Home screen.
 *
 * @param description one short line under the label.
 * @param onClick `null` shows the tile disabled with [disabledLabel].
 */
@Composable
fun HomeTile(
    icon: ImageVector,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    description: String? = null,
    disabledLabel: String = "Coming soon",
) {
    val enabled = onClick != null
    val colors = MaterialTheme.colorScheme
    BcdsCard(
        modifier = modifier
            .heightIn(min = 120.dp)
            .then(if (enabled) Modifier else Modifier.semantics(mergeDescendants = true) { disabled() }),
        onClick = onClick,
        containerColor = if (enabled) colors.surface else colors.surfaceContainerLow,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            IconBadge(icon, Modifier.alpha(if (enabled) 1f else 0.55f))
            Spacer(Modifier.weight(1f))
            if (enabled) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            )
            if (description != null && enabled) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2)
            }
            if (!enabled) {
                StatusPill(disabledLabel, PillTone.Neutral)
            }
        }
    }
}
