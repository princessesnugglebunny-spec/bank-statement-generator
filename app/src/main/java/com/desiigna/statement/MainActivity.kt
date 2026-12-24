package com.desiigna.statement

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.StatementGenerator
import com.desiigna.statement.ui.MainScreen
import com.desiigna.statement.ui.SectionSpacing
import com.desiigna.statement.ui.StatementPreview
import com.desiigna.statement.ui.StatementTheme
import com.desiigna.statement.ui.StatementUiState
import com.desiigna.statement.ui.TightSpacing
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

class MainActivity : ComponentActivity() {

    private val detailsState by remember { mutableStateOf(AccountDetails.initial()) }
    private val statementState by remember { mutableStateOf<StatementUiState?>(null) }
    private var lastPdfUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestStoragePermissions()
        setContent {
            StatementTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF6F2E9),
                ) {
                    MainScreen(
                        onGenerate = { details ->
                            detailsState.value = details
                            generateStatement(details)
                        },
                        onSavePdf = { savePdf() },
                        onShare = { sharePdf() },
                        statement = statementState.value,
                    )
                }
            }
        }
    }

    private fun requestStoragePermissions() {
        val perms = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE)
        } else emptyArray()
        if (perms.isNotEmpty() && perms.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
            ActivityCompat.requestPermissions(this, perms, 1001)
        }
    }

    private fun generateStatement(details: AccountDetails) {
        statementState.value = StatementUiState.Loading
        val randomized = StatementGenerator.randomize(details)
        val statement = StatementGenerator.generate(randomized)
        statementState.value = StatementUiState.Success(statement)
    }

    private fun savePdf() {
        val statement = (statementState.value as? StatementUiState.Success)?.statement ?: return
        try {
            val file = File(
                externalCacheDir ?: cacheDir,
                "statement_${statement.details.accountNumber}_${System.currentTimeMillis()}.pdf",
            )
            val uri = com.desiigna.statement.pdf.StatementPdfRenderer.renderToFile(this, statement, file)
            lastPdfUri = uri
            // Notify user via a lightweight in-app toast is omitted for brevity;
            // the save button action triggers render and stores the URI for sharing.
        } catch (e: Exception) {
            statementState.value = StatementUiState.Error(e.message ?: "Save failed")
        }
    }

    private fun sharePdf() {
        val uri = lastPdfUri ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share statement"))
    }
}

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "No statement yet",
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFF141311),
        )
        Spacer(modifier = Modifier.height(TightSpacing))
        Text(
            text = "Fill in the account details and tap Generate Statement to create " +
                "a bank statement with realistic transaction data.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF5B6470),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
