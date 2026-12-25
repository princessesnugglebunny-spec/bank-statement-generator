package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A two-column action button grid used on Statements and ID Cards. */
internal data class GridAction(
    val label: String,
    val icon: ImageVector = Icons.Default.AutoAwesome,
    val onClick: () -> Unit,
    val accent: Boolean = false,
    val enabled: Boolean = true,
)

@Composable
internal fun ActionButtonGrid(
    actions: List<GridAction>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { action ->
                    val gridModifier = Modifier.weight(1f)
                    if (action.accent) {
                        Button(
                            modifier = gridModifier,
                            onClick = action.onClick,
                            enabled = action.enabled,
                            colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
                        ) {
                            GridActionContent(action)
                        }
                    } else {
                        OutlinedButton(modifier = gridModifier, onClick = action.onClick, enabled = action.enabled) {
                            GridActionContent(action)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GridActionContent(action: GridAction) {
    Icon(action.icon, contentDescription = null, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(6.dp))
    Text(action.label, maxLines = 2, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, lineHeight = 14.sp)
}
