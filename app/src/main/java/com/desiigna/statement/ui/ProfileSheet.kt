package com.desiigna.statement.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ProfileSheet(viewModel: ProfileVaultViewModel, onDismiss: () -> Unit) {
    OzSheet("Profile vault", "Encrypted on this device. Never included in backups, never sent to Oz.", onDismiss) {
        VaultField("Full name", viewModel.personName) { viewModel.personName = it }
        VaultField("Date of birth (dd/MM/yyyy)", viewModel.dateOfBirth) { viewModel.dateOfBirth = it }
        TwoFields {
            VaultField("Email", viewModel.email, Modifier.weight(1f)) { viewModel.email = it  }
            VaultField("Phone", viewModel.phone, Modifier.weight(1f)) { viewModel.phone = it  }
        }
        VaultField("Address line 1", viewModel.addressLine1) { viewModel.addressLine1 = it }
        VaultField("Address line 2", viewModel.addressLine2) { viewModel.addressLine2 = it }
        TwoFields {
            VaultField("Suburb", viewModel.suburb, Modifier.weight(1f)) { viewModel.suburb = it  }
            VaultField("State", viewModel.state, Modifier.weight(0.6f)) { viewModel.state = it  }
            VaultField("Postcode", viewModel.postcode, Modifier.weight(0.6f)) { viewModel.postcode = it  }
        }
        TwoFields {
            VaultField("Employer", viewModel.employer, Modifier.weight(1f)) { viewModel.employer = it  }
            VaultField("Occupation", viewModel.occupation, Modifier.weight(1f)) { viewModel.occupation = it  }
        }
        TwoFields {
            VaultField("Annual income $", viewModel.annualIncomeText, Modifier.weight(1f)) { viewModel.annualIncomeText = it  }
            VaultField("ABN", viewModel.abn, Modifier.weight(1f)) { viewModel.abn = it  }
        }
        TwoFields {
            VaultField("Driver licence", viewModel.driverLicence, Modifier.weight(1f)) { viewModel.driverLicence = it  }
            VaultField("Medicare", viewModel.medicare, Modifier.weight(1f)) { viewModel.medicare = it  }
        }
        VaultField("Notes", viewModel.notes) { viewModel.notes = it }
        viewModel.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Danger) }
        viewModel.status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PiraxColors.Success) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.save() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PiraxColors.Accent),
            ) { Text("Save profile", color = PiraxColors.OnAccent) }
            OutlinedButton(onClick = { viewModel.clear() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear", color = PiraxColors.Danger)
            }
        }
        Text(
            "Use “Fill from profile” on Statements and Paperwork to copy fields in — each fill is yours to check before saving a document.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VaultField(label: String, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
    )
}
