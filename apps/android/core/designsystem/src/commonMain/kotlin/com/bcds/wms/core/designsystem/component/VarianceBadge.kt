package com.bcds.wms.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bcds.wms.core.designsystem.theme.BcdsTheme
import com.bcds.wms.core.designsystem.theme.icon
import com.bcds.wms.core.model.VarianceStatus

/**
 * Shows a variance status with colour, icon and text together, so it is
 * readable without relying on colour. Screen readers hear "Status: Over".
 *
 * @param compact shows only the icon; the spoken label is unchanged.
 */
@Composable
fun VarianceBadge(
    status: VarianceStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val color = BcdsTheme.statusColors.forStatus(status)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = "Status: ${status.label}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = status.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        if (!compact) {
            Spacer(Modifier.width(4.dp))
            Text(text = status.label, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VarianceBadgePreview() {
    BcdsTheme {
        Row {
            VarianceStatus.entries.forEach { VarianceBadge(it, Modifier.width(96.dp)) }
        }
    }
}
