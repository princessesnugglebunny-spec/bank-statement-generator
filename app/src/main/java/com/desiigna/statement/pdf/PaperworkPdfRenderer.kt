package com.desiigna.statement.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.IncomeSummary
import com.desiigna.statement.data.Receipt
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PW_MARGIN = 48f
private const val PW_WIDTH = 595f
private const val PW_HEIGHT = 842f
private val PW_INK = Color.parseColor("#141311")
private val PW_SLATE = Color.parseColor("#5B6470")
private val PW_LINE = Color.parseColor("#C9D1DE")
private val PW_PAPER = Color.parseColor("#F6F2E9")

object ReceiptPdfRenderer {
    fun renderToFile(context: Context, receipt: Receipt, file: File): Uri {
        val document = PdfDocument()
        return try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PW_WIDTH.toInt(), PW_HEIGHT.toInt(), 1).create())
            drawReceipt(page.canvas, receipt)
            document.finishPage(page)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { document.writeTo(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            document.close()
        }
    }

    private fun drawReceipt(canvas: Canvas, receipt: Receipt) {
        canvas.drawText("Receipt", PW_MARGIN, 96f, paint(24f, Typeface.BOLD, PW_INK))
        canvas.drawText(receipt.reference, PW_WIDTH - PW_MARGIN - 150f, 96f, paint(11f, Typeface.NORMAL, PW_SLATE))
        canvas.drawText(formatDateTime(receipt.createdAtMs), PW_MARGIN, 122f, paint(10f, Typeface.NORMAL, PW_SLATE))
        canvas.drawLine(PW_MARGIN, 140f, PW_WIDTH - PW_MARGIN, 140f, paint(1f, Typeface.NORMAL, PW_LINE).apply { strokeWidth = 1f })
        var y = 176f
        y = row(canvas, y, "Status", receipt.status.label)
        y = row(canvas, y, "Type", receipt.type)
        y = row(canvas, y, "From", receipt.senderName)
        if (receipt.senderAbn.isNotBlank()) y = row(canvas, y, "Sender ABN", receipt.senderAbn)
        y = row(canvas, y, "Received from", receipt.customerName)
        if (receipt.description.isNotBlank()) y = row(canvas, y, "Description", receipt.description)
        y += 12f
        totalBox(canvas, y, "Amount", AuMoney.formatCents(receipt.amountCents))
        totalBox(canvas, y + 44f, "GST included", AuMoney.formatCents(receipt.gstCents))
        totalBox(canvas, y + 88f, "Total", AuMoney.formatCents(receipt.totalCents))
    }
}

object IncomePdfRenderer {
    fun renderToFile(context: Context, summary: IncomeSummary, file: File): Uri {
        val document = PdfDocument()
        return try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(PW_WIDTH.toInt(), PW_HEIGHT.toInt(), 1).create())
            drawIncome(page.canvas, summary)
            document.finishPage(page)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { document.writeTo(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            document.close()
        }
    }

    private fun drawIncome(canvas: Canvas, summary: IncomeSummary) {
        canvas.drawText("Income summary", PW_MARGIN, 96f, paint(24f, Typeface.BOLD, PW_INK))
        val period = listOf(summary.periodFrom, summary.periodTo).filter { it.isNotBlank() }.joinToString(" – ")
        if (period.isNotBlank()) canvas.drawText(period, PW_MARGIN, 122f, paint(10f, Typeface.NORMAL, PW_SLATE))
        canvas.drawLine(PW_MARGIN, 140f, PW_WIDTH - PW_MARGIN, 140f, paint(1f, Typeface.NORMAL, PW_LINE).apply { strokeWidth = 1f })
        var y = 176f
        y = row(canvas, y, "Name", summary.personName)
        y = row(canvas, y, "Payer", summary.payerName)
        if (summary.payerAbn.isNotBlank()) y = row(canvas, y, "Payer ABN", summary.payerAbn)
        if (summary.paymentRef.isNotBlank()) y = row(canvas, y, "Payment reference", summary.paymentRef)
        y += 12f
        totalBox(canvas, y, "Gross pay", AuMoney.formatCents(summary.grossCents))
        totalBox(canvas, y + 44f, "Tax withheld", AuMoney.formatCents(summary.taxCents))
        totalBox(canvas, y + 88f, "Net pay", AuMoney.formatCents(summary.netCents))
        totalBox(canvas, y + 132f, "Super", AuMoney.formatCents(summary.superCents))
        if (summary.ytdGrossCents > 0) totalBox(canvas, y + 176f, "YTD gross", AuMoney.formatCents(summary.ytdGrossCents))
    }
}

private fun paint(size: Float, style: Int, color: Int): Paint = Paint().apply {
    textSize = size
    typeface = Typeface.create(Typeface.SANS_SERIF, style)
    this.color = color
}

private fun row(canvas: Canvas, y: Float, label: String, value: String): Float {
    canvas.drawText(label, PW_MARGIN, y, paint(10f, Typeface.BOLD, PW_SLATE))
    canvas.drawText(value.take(64), PW_MARGIN + 160f, y, paint(11f, Typeface.NORMAL, PW_INK))
    canvas.drawLine(PW_MARGIN, y + 8f, PW_WIDTH - PW_MARGIN, y + 8f, paint(1f, Typeface.NORMAL, PW_LINE).apply { strokeWidth = 0.7f })
    return y + 30f
}

private fun totalBox(canvas: Canvas, y: Float, label: String, value: String) {
    canvas.drawRoundRect(RectF(PW_MARGIN, y - 18f, PW_WIDTH - PW_MARGIN, y + 18f), 6f, 6f, paint(10f, Typeface.NORMAL, PW_PAPER).apply { style = Paint.Style.FILL })
    canvas.drawText(label, PW_MARGIN + 14f, y + 4f, paint(10f, Typeface.BOLD, PW_SLATE))
    canvas.drawText(value, PW_WIDTH - PW_MARGIN - 150f, y + 4f, paint(12f, Typeface.BOLD, PW_INK))
}

private fun formatDateTime(ms: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ENGLISH).format(Date(ms))
