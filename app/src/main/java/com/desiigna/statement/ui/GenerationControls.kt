package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desiigna.statement.R
import kotlin.math.roundToInt

@Composable
internal fun GenerationControls(viewModel: StatementViewModel) {
    val opt = viewModel.options
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.generation_controls), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            stringResource(R.string.generation_controls_detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(TightSpacing)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ToggleCell(
                    title = stringResource(R.string.control_deterministic),
                    detail = stringResource(R.string.control_deterministic_detail),
                    checked = opt.deterministic,
                    onCheckedChange = { v -> viewModel.updateOptions { it.copy(deterministic = v) } },
                    modifier = Modifier.weight(1f),
                )
                ToggleCell(
                    title = stringResource(R.string.control_weekend_bias),
                    detail = stringResource(R.string.control_weekend_bias_detail),
                    checked = opt.weekendBias,
                    onCheckedChange = { v -> viewModel.updateOptions { it.copy(weekendBias = v) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        ToggleCell(
            title = stringResource(R.string.control_round_cents),
            detail = stringResource(R.string.control_round_cents_detail),
            checked = opt.roundCents,
            onCheckedChange = { v -> viewModel.updateOptions { it.copy(roundCents = v) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.control_density, String.format(java.util.Locale.US, "%.2f", opt.density)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = opt.density.toFloat(),
            onValueChange = { v -> viewModel.updateOptions { it.copy(density = v.toDouble().coerceIn(0.6, 1.6)) } },
            valueRange = 0.6f..1.6f,
        )
        Text(
            stringResource(R.string.control_pay_cadence, opt.payCadenceDays),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = opt.payCadenceDays.toFloat(),
            onValueChange = { v -> viewModel.updateOptions { it.copy(payCadenceDays = v.roundToInt().coerceIn(7, 30)) } },
            valueRange = 7f..30f,
            steps = 22,
        )
    }
}

@Composable
private fun ToggleCell(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.empty_state_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(TightSpacing))
        Text(
            stringResource(R.string.empty_state_realtime),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp)
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = stringResource(R.string.generating_statement), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = PiraxColors.Danger,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = stringResource(R.string.error_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(BlockSpacing))
        OutlinedButton(onClick = onRetry) { Text(text = stringResource(R.string.error_retry), color = PiraxColors.Danger) }
    }
}
