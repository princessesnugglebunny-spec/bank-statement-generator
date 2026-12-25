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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun GenerationControls(viewModel: StatementViewModel) {
    val opt = viewModel.options
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(Color(0xFFF2EEE6), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Generation controls", style = MaterialTheme.typography.titleMedium, color = Color(0xFF141311))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Deterministic (same inputs = same output)", style = MaterialTheme.typography.bodyMedium)
                Text("Uses a stable seed derived from your inputs.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B6470))
            }
            Switch(checked = opt.deterministic, onCheckedChange = { v -> viewModel.updateOptions { it.copy(deterministic = v) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Weekend spend bias", style = MaterialTheme.typography.bodyMedium)
                Text("More discretionary activity on Sat/Sun.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B6470))
            }
            Switch(checked = opt.weekendBias, onCheckedChange = { v -> viewModel.updateOptions { it.copy(weekendBias = v) } })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Round to whole dollars", style = MaterialTheme.typography.bodyMedium)
                Text("Cleaner amounts for presentation.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B6470))
            }
            Switch(checked = opt.roundCents, onCheckedChange = { v -> viewModel.updateOptions { it.copy(roundCents = v) } })
        }
        Text("Transaction density: ${"%.2f".format(java.util.Locale.US, opt.density)}x", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = opt.density.toFloat(),
            onValueChange = { v -> viewModel.updateOptions { it.copy(density = v.toDouble().coerceIn(0.6, 1.6)) } },
            valueRange = 0.6f..1.6f,
        )
        Text("Pay cadence: every ${opt.payCadenceDays} days", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = opt.payCadenceDays.toFloat(),
            onValueChange = { v -> viewModel.updateOptions { it.copy(payCadenceDays = v.roundToInt().coerceIn(7, 30)) } },
            valueRange = 7f..30f,
            steps = 22,
        )
    }
}

@Composable
internal fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No statement yet", style = MaterialTheme.typography.titleLarge, color = Color(0xFF141311))
        Spacer(Modifier.height(TightSpacing))
        Text(
            "Fill in details or use Magic income generator. Preview updates in real time when deterministic mode is on.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF5B6470),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Color(0xFFC7380F), strokeWidth = 4.dp)
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = "Generating statement…", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF5B6470))
    }
}

@Composable
internal fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = Color(0xFFB3261E),
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = "Could not generate statement", style = MaterialTheme.typography.titleLarge, color = Color(0xFF141311))
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(text = message, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF5B6470), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(BlockSpacing))
        OutlinedButton(onClick = onRetry) { Text(text = "Try again", color = Color(0xFFB3261E)) }
    }
}
