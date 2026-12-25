package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(
    currentVersion: String,
    updateStatus: String,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Pirax", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Australian synthetic document generator (bank statements + ID samples). Local-only.", color = Color(0xFF5B6470))
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Version", fontWeight = FontWeight.SemiBold)
                Text(currentVersion)
                Button(
                    onClick = onCheckUpdates,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC7380F)),
                ) { Text("Check for updates (GitHub)") }
                Text(updateStatus, style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B6470))
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8EE))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Safety / disclaimer", fontWeight = FontWeight.SemiBold)
                Text("Generated outputs are synthetic samples for design/testing. Bank statements are not official bank records. ID cards are not government IDs and are not valid for identification.")
                Text("No official government marks/logos are included. All data is fictional/AU-formatted.")
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
