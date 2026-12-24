package com.desiigna.statement

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.StatementRepository
import com.desiigna.statement.pdf.StatementPdfRenderer
import com.desiigna.statement.ui.MainScreen
import com.desiigna.statement.ui.StatementPreview
import com.desiigna.statement.ui.StatementTheme
import com.desiigna.statement.ui.StatementViewModel
import com.desiigna.statement.ui.SectionSpacing
import com.desiigna.statement.ui.TightSpacing

class MainActivity : ComponentActivity() {

    private val viewModel: StatementViewModel by viewModel {
        StatementViewModel(StatementRepository())
    }

    private var lastPdfUri: android.net.Uri? = null

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        requestStoragePermissions()
        setContent {
            StatementTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF6F2E9),
                ) {
                    MainScreen(
                        viewModel = viewModel,
                        onSavePdf = { logoBitmap ->
                            savePdf(logoBitmap)
                        },
                        onShare = { sharePdf() },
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

    private fun savePdf(logoBitmap: Bitmap?) {
        val statement = (viewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement ?: return
        try {
            val file = java.io.File(
                externalCacheDir ?: cacheDir,
                "statement_${statement.details.accountNumber}_${System.currentTimeMillis()}.pdf",
            )
            lastPdfUri = StatementPdfRenderer.renderToFile(this, statement, file, logoBitmap)
        } catch (e: Exception) {
            viewModel.uiState = StatementViewModel.StatementUiState.Error(e.message ?: "Save failed")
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
