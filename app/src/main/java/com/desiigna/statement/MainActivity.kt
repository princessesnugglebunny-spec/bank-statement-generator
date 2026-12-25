package com.desiigna.statement

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.desiigna.statement.core.IdCardPdfRenderer
import com.desiigna.statement.core.IdCardRecord
import com.desiigna.statement.core.IdCardStore
import com.desiigna.statement.core.UpdateChecker
import com.desiigna.statement.data.StatementRepository
import com.desiigna.statement.pdf.StatementPdfRenderer
import com.desiigna.statement.ui.IdCardViewModel
import com.desiigna.statement.ui.PiraxApp
import com.desiigna.statement.ui.StatementTheme
import com.desiigna.statement.ui.StatementViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {

    private val statementViewModel: StatementViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StatementViewModel(StatementRepository()) as T
            }
        })[StatementViewModel::class.java]
    }
    private val idCardViewModel: IdCardViewModel by lazy {
        ViewModelProvider(this)[IdCardViewModel::class.java]
    }

    private var lastPdfUri: Uri? = null
    private var lastIdUri: Uri? = null
    private lateinit var idStore: IdCardStore
    private var updateStatus by mutableStateOf("Not checked yet.")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        idStore = IdCardStore(this)
        idCardViewModel.setSaved(idStore.load())
        requestStoragePermissions()
        setContent {
            StatementTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF6F2E9)) {
                    PiraxApp(
                        statementViewModel = statementViewModel,
                        idCardViewModel = idCardViewModel,
                        onSavePdf = { logoBitmap -> savePdf(logoBitmap) },
                        onShare = { sharePdf() },
                        onSaveIdPng = { rec -> saveIdPng(rec) },
                        onSaveIdPdf = { rec -> saveIdPdf(rec) },
                        onShareId = { shareLastId() },
                        onDeleteId = { rec -> idStore.delete(rec); idCardViewModel.setSaved(idStore.load()) },
                        onCheckUpdates = { checkForUpdates() },
                        updateStatus = updateStatus,
                        currentVersion = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    )
                }
            }
        }
    }

    private fun requestStoragePermissions() {
        val perms = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            )
        } else emptyArray()
        if (perms.isNotEmpty() &&
            perms.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        ) {
            ActivityCompat.requestPermissions(this, perms, 1001)
        }
    }

    private fun savePdf(logoBitmap: Bitmap?) {
        val statement = (statementViewModel.uiState as? StatementViewModel.StatementUiState.Success)?.statement ?: return
        try {
            val file = File(externalCacheDir ?: cacheDir, "statement_${statement.details.accountNumber}_${System.currentTimeMillis()}.pdf")
            lastPdfUri = StatementPdfRenderer.renderToFile(this, statement, file, logoBitmap)
            toast("Statement PDF saved")
        } catch (e: Exception) {
            statementViewModel.uiState = StatementViewModel.StatementUiState.Error(e.message ?: "Save failed")
        }
    }

    private fun sharePdf() {
        val uri = lastPdfUri ?: run { toast("Save a PDF first"); return }
        shareUri(uri, "application/pdf", "Share statement")
    }

    private fun saveIdPng(record: IdCardRecord) {
        try {
            val photo = loadBitmap(record.photoUri)
            val logo = loadBitmap(record.logoUri)
            val qr = if (record.details.showQr) com.desiigna.statement.core.QrCode.render(record.qrPayload) else null
            val bmp = IdCardPdfRenderer.renderBitmap(record, photo, logo, qr)
            val file = File(externalCacheDir ?: cacheDir, "id_${record.details.idNumber}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            lastIdUri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            idStore.save(record)
            idCardViewModel.setSaved(idStore.load())
            toast("ID PNG saved")
        } catch (e: Exception) {
            toast("Save failed: ${e.message}")
        }
    }

    private fun saveIdPdf(record: IdCardRecord) {
        try {
            val photo = loadBitmap(record.photoUri)
            val logo = loadBitmap(record.logoUri)
            val file = File(externalCacheDir ?: cacheDir, "id_${record.details.idNumber}_${System.currentTimeMillis()}.pdf")
            lastIdUri = IdCardPdfRenderer.renderToFile(this, record, photo, logo, file)
            idStore.save(record)
            idCardViewModel.setSaved(idStore.load())
            toast("ID PDF saved")
        } catch (e: Exception) {
            toast("Save failed: ${e.message}")
        }
    }

    private fun shareLastId() {
        val uri = lastIdUri ?: run { toast("Save an ID first"); return }
        val type = if (uri.toString().endsWith(".png")) "image/png" else "application/pdf"
        shareUri(uri, type, "Share ID")
    }

    private fun shareUri(uri: Uri, mime: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, title))
    }

    private fun checkForUpdates() {
        updateStatus = "Checking GitHub for updates…"
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                UpdateChecker.check(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
            }
            when (result) {
                is UpdateChecker.UpdateResult.UpToDate -> {
                    updateStatus = "You're up to date (${result.current})."
                }
                is UpdateChecker.UpdateResult.UpdateAvailable -> {
                    updateStatus = "Update available: ${result.latest.versionName} (current ${result.current})."
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.latest.downloadUrl))
                    startActivity(intent)
                }
                is UpdateChecker.UpdateResult.Error -> {
                    updateStatus = "Update check failed: ${result.message}. Releases: ${UpdateChecker.RELEASES_PAGE}"
                }
            }
        }
    }

    private fun loadBitmap(uriString: String?): Bitmap? {
        val uri = uriString?.let { Uri.parse(it) } ?: return null
        return try {
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
