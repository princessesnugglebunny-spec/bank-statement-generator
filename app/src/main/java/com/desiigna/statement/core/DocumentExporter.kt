package com.desiigna.statement.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.desiigna.statement.core.csv.StatementCsvExporter
import com.desiigna.statement.core.csv.StatementExportFormat
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.Payslip
import com.desiigna.statement.data.Receipt
import com.desiigna.statement.pdf.IncomePdfRenderer
import com.desiigna.statement.pdf.PayslipPdfRenderer
import com.desiigna.statement.pdf.ReceiptPdfRenderer
import com.desiigna.statement.pdf.StatementPdfRenderer
import java.io.File
import java.io.FileOutputStream

/**
 * Single boundary for document export and sharing.
 *
 * Writes to app-owned cache with neutral filenames (no account/ID numbers in
 * the share sheet) and exposes files through FileProvider.
 */
class DocumentExporter(
    private val context: Context,
    private val imageStore: LocalImageStore,
) {
    fun loadImage(pathOrUri: String?): Bitmap? = imageStore.loadBitmap(context, pathOrUri)

    fun saveStatementPdf(statement: Statement, logoBitmap: Bitmap?): Uri {
        val file = outputFile("statement", "pdf")
        return StatementPdfRenderer.renderToFile(context, statement, file, logoBitmap)
    }

    fun saveStatementCsv(statement: Statement, format: StatementExportFormat): Uri {
        val file = outputFile("statement-${format.name.lowercase()}", format.extension)
        file.writeText(StatementCsvExporter.export(statement, format))
        return uriFor(file)
    }

    fun saveReceiptPdf(receipt: Receipt): Uri {
        val file = outputFile("receipt", "pdf")
        return ReceiptPdfRenderer.renderToFile(context, receipt, file)
    }

    fun saveIncomePdf(summary: IncomeSummary): Uri {
        val file = outputFile("income-summary", "pdf")
        return IncomePdfRenderer.renderToFile(context, summary, file)
    }

    fun savePayslipPdf(slip: Payslip): Uri {
        val file = outputFile("payslip", "pdf")
        val logo = loadImage(slip.logoUri)
        return PayslipPdfRenderer.renderToFile(context, slip, logo, file)
    }

    fun saveIdPng(record: IdCardRecord): Uri {
        val photo = loadImage(record.photoUri)
        val logo = loadImage(record.logoUri)
        val qr = if (record.details.showQr) QrCode.render(record.qrPayload) else null
        val bmp = IdCardPdfRenderer.renderBitmap(record, photo, logo, qr)
        val file = outputFile("id-card", "png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return uriFor(file)
    }

    fun saveIdPdf(record: IdCardRecord): Uri {
        val file = outputFile("id-card", "pdf")
        return IdCardPdfRenderer.renderToFile(context, record, loadImage(record.photoUri), loadImage(record.logoUri), file)
    }

    fun share(uri: Uri, mime: String, title: String): Boolean = try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
        true
    } catch (_: Exception) {
        false
    }

    fun pruneExports(keepNewest: Int = 10) {
        val dir = context.externalCacheDir ?: context.cacheDir
        val exports = dir.listFiles { f -> f.name.startsWith("pirax-") && (f.name.endsWith(".pdf") || f.name.endsWith(".png") || f.name.endsWith(".csv") || f.name.endsWith(".qif")) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        exports.drop(keepNewest).forEach { it.delete() }
    }

    private fun outputFile(prefix: String, extension: String): File =
        File(context.externalCacheDir ?: context.cacheDir, "pirax-$prefix-${System.currentTimeMillis()}.$extension")

    private fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
