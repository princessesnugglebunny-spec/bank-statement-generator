package com.desiigna.statement.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.findTemplate
import com.desiigna.statement.data.formatMoney
import java.io.File
import java.io.FileOutputStream

private const val PAGE_MARGIN = 40f
private const val PAGE_WIDTH = 595f   // A4 width in points (1pt = 1/72 inch)
private const val PAGE_HEIGHT = 842f  // A4 height in points

private val Ink = Color.parseColor("#141311")
private val Slate600 = Color.parseColor("#5B6470")
private val Slate300 = Color.parseColor("#C9D1DE")
private val Ember = Color.parseColor("#FF4D1C")
private val White = Color.parseColor("#FFFFFF")

object StatementPdfRenderer {

    /**
     * Renders the statement to a PDF file and returns a content URI for sharing.
     * Caller must hold storage permission (SDK <= 32) or target scoped storage.
     *
     * @param logoBitmap optional user-uploaded logo to draw in the header band.
     *                   When null, a stylized text wordmark is drawn instead.
     */
    fun renderToFile(
        context: Context,
        statement: Statement,
        file: File,
        logoBitmap: Bitmap? = null,
    ): Uri {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(
                PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), 1
            ).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            drawStatement(canvas, statement, logoBitmap)

            document.finishPage(page)

            val pages = totalPages(statement)
            for (i in 2..pages) {
                val info = PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), i
                ).create()
                val p = document.startPage(info)
                drawOverflowPage(p.canvas, statement, i, pages)
                document.finishPage(p)
            }

            file.parentFile.mkdirs()
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }

        return FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file,
        )
    }

    /** Convenience: render to the app's external cache dir and return a URI. */
    fun render(context: Context, statement: Statement, logoBitmap: Bitmap? = null): Uri {
        val file = File(
            context.externalCacheDir ?: context.cacheDir,
            "statement_${statement.details.accountNumber}_${System.currentTimeMillis()}.pdf",
        )
        return renderToFile(context, statement, file, logoBitmap)
    }

    private fun totalPages(statement: Statement): Int {
        val perPage = 18
        return if (statement.transactions.isEmpty()) 1 else
            (statement.transactions.size + perPage - 1) / perPage
    }

    private fun drawStatement(canvas: Canvas, statement: Statement, logoBitmap: Bitmap? = null) {
        val d = statement.details

        val template = findTemplate(d.bankTemplateId)

        // Header band (dark) with the selected institution's colour accent
        val bandPaint = Paint().apply { color = Ink }
        canvas.drawRect(0f, 0f, PAGE_WIDTH, 96f, bandPaint)
        canvas.drawRect(0f, 92f, PAGE_WIDTH, 96f, Paint().apply {
            color = Color.parseColor(template.headerColor)
        })

        // Bank logo: user-uploaded bitmap takes priority, else stylized wordmark
        if (logoBitmap != null) {
            val logoWidth = 56f
            val scale = logoWidth / logoBitmap.width.toFloat()
            val logoHeight = logoBitmap.height * scale
            val dstRect = RectF(PAGE_MARGIN, 18f, PAGE_MARGIN + logoWidth, 18f + logoHeight)
            canvas.drawBitmap(logoBitmap, null, dstRect, Paint())
        } else {
            val bankPaint = Paint().apply {
                color = Color.parseColor(template.headerColor)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textSize = 18f
            }
            canvas.drawText(template.shortName, PAGE_MARGIN, 32f, bankPaint)
        }

        val labelPaint = Paint().apply {
            color = Slate300
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 10f
        }
        canvas.drawText(template.name, PAGE_MARGIN, 46f, labelPaint)

        // Title
        val titlePaint = Paint().apply {
            color = White
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 16f
        }
        canvas.drawText("Account Statement", PAGE_MARGIN, 68f, titlePaint)

        var y = 120f

        // Account details grid (two columns)
        y = drawDetailGrid(canvas, statement, y)

        y += 10f

        // Meta row (period + opening balance)
        val metaBg = Paint().apply { color = Color.parseColor("#EEF2F6") }
        canvas.drawRect(PAGE_MARGIN, y, PAGE_WIDTH - PAGE_MARGIN, y + 34f, metaBg)
        val metaLabel = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10f
        }
        val metaValue = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 14f
        }
        canvas.drawText("Period", PAGE_MARGIN, y + 14f, metaLabel)
        canvas.drawText(
            "${d.fromDate}  \u2013  ${d.toDate}",
            PAGE_MARGIN, y + 30f, metaValue,
        )
        canvas.drawText("Opening Balance", PAGE_WIDTH - PAGE_MARGIN - 140f, y + 14f, metaLabel)
        canvas.drawText(
            formatMoney(d.openingBalance),
            PAGE_WIDTH - PAGE_MARGIN - 140f, y + 30f, metaValue,
        )
        y += 54f

        // Table header
        y = drawTableHeader(canvas, y)

        // Transactions
        val perPage = 18
        val firstPageTxns = statement.transactions.take(perPage)
        y = drawTransactions(canvas, firstPageTxns, y)

        // Totals footer
        y += 10f
        drawTotals(canvas, statement, y)

        // Page footer with disclaimer
        drawPageFooter(canvas, 1, totalPages(statement))
    }

    private fun drawOverflowPage(canvas: Canvas, statement: Statement, pageIndex: Int, total: Int) {
        val d = statement.details
        val perPage = 18
        val start = (pageIndex - 1) * perPage
        val end = (start + perPage).coerceAtMost(statement.transactions.size)
        val pageTxns = statement.transactions.subList(start, end)

        var y = 40f
        y = drawTableHeader(canvas, y)
        y = drawTransactions(canvas, pageTxns, y)
        y += 10f
        drawTotals(canvas, statement, y)

        // Page footer with disclaimer
        drawPageFooter(canvas, pageIndex, total)
    }

    /** Draws page number + disclaimer footer on every page. */
    private fun drawPageFooter(canvas: Canvas, pageIndex: Int, totalPages: Int) {
        val footerPaint = Paint().apply {
            color = Slate600
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Page $pageIndex of $totalPages",
            PAGE_MARGIN,
            PAGE_HEIGHT - 30f,
            footerPaint,
        )
        canvas.drawText(
            "Generated statement — synthetic data, not an official bank record.",
            PAGE_WIDTH - PAGE_MARGIN - 220f,
            PAGE_HEIGHT - 30f,
            footerPaint,
        )
    }

    private fun drawDetailGrid(canvas: Canvas, statement: Statement, startY: Float): Float {
        val d = statement.details
        val labelPaint = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 11f
        }
        val valuePaint = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 13f
        }
        val divider = Paint().apply { color = Slate300; strokeWidth = 1f }

        var y = startY
        val col1X = PAGE_MARGIN
        val col2X = PAGE_MARGIN + 260f
        val rowH = 20f

        fun row(label: String, value: String, x1: Float, x2: Float) {
            canvas.drawText(label, x1, y + 14f, labelPaint)
            canvas.drawText(value, x2, y + 14f, valuePaint)
            canvas.drawLine(PAGE_MARGIN, y + 17f, PAGE_WIDTH - PAGE_MARGIN, y + 17f, divider)
            y += rowH
        }

        row("Account Holder", d.accountHolder, col1X, col2X)
        row("Account Number", d.accountNumber, col1X, col2X)
        row("BSB", d.bsb, col1X, col2X)
        row("Branch", d.branch, col1X, col2X)
        row("Customer ID", d.customerId, col1X, col2X)
        row("City", d.city, col1X, col2X)
        row("State", d.state, col1X, col2X)

        // Address block (wrapped)
        canvas.drawText("Address", col1X, y + 14f, labelPaint)
        canvas.drawText(d.addressLine1, col2X, y + 14f, valuePaint)
        y += rowH
        canvas.drawText("${d.addressLine2} - ${d.postcode}", col2X, y + 14f, valuePaint)
        canvas.drawLine(PAGE_MARGIN, y + 17f, PAGE_WIDTH - PAGE_MARGIN, y + 17f, divider)
        y += rowH + 6f

        return y
    }

    private fun drawTableHeader(canvas: Canvas, startY: Float): Float {
        val headerPaint = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10f
        }
        val y = startY
        canvas.drawText("Date", PAGE_MARGIN, y + 12f, headerPaint)
        canvas.drawText("Description", PAGE_MARGIN + 110f, y + 12f, headerPaint)
        canvas.drawText("Reference", PAGE_MARGIN + 320f, y + 12f, headerPaint)
        canvas.drawText("Debit", PAGE_WIDTH - PAGE_MARGIN - 150f, y + 12f, headerPaint)
        canvas.drawText("Credit", PAGE_WIDTH - PAGE_MARGIN - 100f, y + 12f, headerPaint)
        canvas.drawText("Balance", PAGE_WIDTH - PAGE_MARGIN - 50f, y + 12f, headerPaint)
        canvas.drawLine(PAGE_MARGIN, y + 16f, PAGE_WIDTH - PAGE_MARGIN, y + 16f, Paint().apply {
            color = Ink; strokeWidth = 1f
        })
        return y + 26f
    }

    private fun drawTransactions(canvas: Canvas, txns: List<com.desiigna.statement.data.Transaction>, startY: Float): Float {
        val datePaint = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 12f
        }
        val particularsPaint = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
        }
        val mutedPaint = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
        }
        val debitPaint = Paint().apply {
            color = Color.parseColor("#B3261E")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
        }
        val creditPaint = Paint().apply {
            color = Color.parseColor("#2E7D32")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
        }
        val balancePaint = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 12f
        }
        val divider = Paint().apply { color = Slate300; strokeWidth = 0.5f }

        var y = startY
        val rowH = 17f
        for ((i, txn) in txns.withIndex()) {
            val bg = if (i % 2 == 1) Color.parseColor("#EEF2F6") else White
            val bgPaint = Paint().apply { color = bg }
            canvas.drawRect(PAGE_MARGIN, y - 4f, PAGE_WIDTH - PAGE_MARGIN, y + rowH - 4f, bgPaint)

            canvas.drawText(txn.date, PAGE_MARGIN, y + 11f, datePaint)
            canvas.drawText(txn.particulars, PAGE_MARGIN + 110f, y + 11f, particularsPaint)
            canvas.drawText(txn.refNo, PAGE_MARGIN + 320f, y + 11f, mutedPaint)

            txn.debit?.let { d ->
                canvas.drawText("-${formatMoney(d)}", PAGE_WIDTH - PAGE_MARGIN - 150f, y + 11f, debitPaint)
            }
            txn.credit?.let { c ->
                canvas.drawText("+${formatMoney(c)}", PAGE_WIDTH - PAGE_MARGIN - 100f, y + 11f, creditPaint)
            }
            canvas.drawText(formatMoney(txn.balance), PAGE_WIDTH - PAGE_MARGIN - 50f, y + 11f, balancePaint)

            if (i < txns.size - 1) {
                canvas.drawLine(PAGE_MARGIN + 110f, y + rowH - 1f, PAGE_WIDTH - PAGE_MARGIN, y + rowH - 1f, divider)
            }
            y += rowH
        }
        return y + 6f
    }

    private fun drawTotals(canvas: Canvas, statement: Statement, startY: Float) {
        val labelPaint = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10f
        }
        val valuePaint = Paint().apply {
            color = Ink
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 14f
        }
        val y = startY
        val colW = (PAGE_WIDTH - 2 * PAGE_MARGIN) / 3f
        canvas.drawText("Total Debit", PAGE_MARGIN, y + 12f, labelPaint)
        canvas.drawText(formatMoney(statement.totalDebit), PAGE_MARGIN, y + 28f, valuePaint)
        canvas.drawText("Total Credit", PAGE_MARGIN + colW, y + 12f, labelPaint)
        canvas.drawText(formatMoney(statement.totalCredit), PAGE_MARGIN + colW, y + 28f, valuePaint)
        canvas.drawText("Closing Balance", PAGE_MARGIN + colW * 2, y + 12f, labelPaint)
        canvas.drawText(formatMoney(statement.closingBalance), PAGE_MARGIN + colW * 2, y + 28f, valuePaint)
    }
}
