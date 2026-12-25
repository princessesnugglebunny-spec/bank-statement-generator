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
private const val ROWS_PER_PAGE = 15

private val Ink = Color.parseColor("#141311")
private val Slate600 = Color.parseColor("#5B6470")
private val Slate300 = Color.parseColor("#C9D1DE")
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

            file.parentFile?.mkdirs()
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }

        return FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file,
        )
    }

    private fun totalPages(statement: Statement): Int =
        if (statement.transactions.isEmpty()) 1 else
            (statement.transactions.size + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE

    private fun drawStatement(canvas: Canvas, statement: Statement, logoBitmap: Bitmap? = null) {
        val d = statement.details
        val template = findTemplate(d.bankTemplateId)
        val accent = Color.parseColor(template.headerColor)

        // Header band
        canvas.drawRect(0f, 0f, PAGE_WIDTH, 92f, Paint().apply { color = accent })
        if (logoBitmap != null) {
            val logoWidth = 52f
            val scale = logoWidth / logoBitmap.width.toFloat()
            val logoHeight = logoBitmap.height * scale
            val dstRect = RectF(PAGE_MARGIN, 16f, PAGE_MARGIN + logoWidth, 16f + logoHeight)
            canvas.drawBitmap(logoBitmap, null, dstRect, Paint())
        }
        val nameX = if (logoBitmap != null) PAGE_MARGIN + 62f else PAGE_MARGIN
        canvas.drawText(template.shortName, nameX, 34f, Paint().apply { color = White; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 22f })
        canvas.drawText(template.name, nameX, 50f, Paint().apply { color = Color.argb(210,255,255,255); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f })
        canvas.drawText("ACCOUNT STATEMENT", PAGE_WIDTH - PAGE_MARGIN, 30f, Paint().apply { color = Color.argb(230,255,255,255); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 10f; textAlign = Paint.Align.RIGHT })
        canvas.drawText("Statement ${d.statementNumber}", PAGE_WIDTH - PAGE_MARGIN, 46f, Paint().apply { color = White; textSize = 9f; textAlign = Paint.Align.RIGHT })
        canvas.drawText("Period ${d.fromDate} to ${d.toDate}", PAGE_WIDTH - PAGE_MARGIN, 60f, Paint().apply { color = White; textSize = 9f; textAlign = Paint.Align.RIGHT })

        var y = 120f
        // Recipient (mail window) block
        val leftX = PAGE_MARGIN
        val rightX = PAGE_WIDTH / 2f + 10f
        canvas.drawText(d.accountHolder.ifBlank { "Account holder" }, leftX, y, Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 12f })
        y += 16f
        val addrLines = listOf(d.addressLine1, d.addressLine2, listOf(d.city, d.state, d.postcode).filter { it.isNotBlank() }.joinToString(" ")).filter { it.isNotBlank() }
        addrLines.forEach { line ->
            canvas.drawText(line, leftX, y, Paint().apply { color = Ink; textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) })
            y += 14f
        }
        if (d.customerEmail.isNotBlank()) {
            canvas.drawText(d.customerEmail, leftX, y, Paint().apply { color = Slate600; textSize = 9f }); y += 14f
        }

        // Account meta (right side)
        var ry = 120f
        fun meta(label: String, value: String) {
            canvas.drawText(label, rightX, ry, Paint().apply { color = Slate600; textSize = 8f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
            canvas.drawText(value, rightX + 95f, ry, Paint().apply { color = Ink; textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) })
            ry += 16f
        }
        meta("Issue date", d.issueDate.ifBlank { d.toDate })
        meta("BSB", d.bsb)
        meta("Account number", d.accountNumber)
        meta("Account type", d.accountType.ifBlank { "Transaction" })
        meta("Branch", d.branch)
        meta("Statement no.", d.statementNumber)

        y = maxOf(y, ry) + 10f

        // Summary row
        val boxY = y
        val boxH = 36f
        val gap = 8f
        val boxW = (PAGE_WIDTH - 2 * PAGE_MARGIN - gap * 3) / 4f
        fun summaryBox(i: Int, label: String, value: String, valueColor: Int = Ink) {
            val x = PAGE_MARGIN + i * (boxW + gap)
            canvas.drawRoundRect(RectF(x, boxY, x + boxW, boxY + boxH), 4f, 4f, Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL })
            canvas.drawRoundRect(RectF(x, boxY, x + boxW, boxY + boxH), 4f, 4f, Paint().apply { color = Slate300; style = Paint.Style.STROKE; strokeWidth = 0.8f })
            canvas.drawText(label, x + 8f, boxY + 13f, Paint().apply { color = Slate600; textSize = 8f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) })
            canvas.drawText(value, x + 8f, boxY + 28f, Paint().apply { color = valueColor; textSize = 11f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        }
        summaryBox(0, "Opening balance", formatMoney(statement.details.openingBalance))
        summaryBox(1, "Total credits", formatMoney(statement.totalCredit), Color.parseColor("#2E7D32"))
        summaryBox(2, "Total debits", formatMoney(statement.totalDebit), Color.parseColor("#B3261E"))
        summaryBox(3, "Closing balance", formatMoney(statement.closingBalance))
        y = boxY + boxH + 18f

        y = drawTableHeader(canvas, y)
        val firstPageTxns = statement.transactions.take(ROWS_PER_PAGE)
        y = drawTransactions(canvas, firstPageTxns, y)
        if (statement.transactions.size <= ROWS_PER_PAGE) {
            y += 8f
            canvas.drawText("End of statement", PAGE_MARGIN, y + 10f, Paint().apply { color = Slate600; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) })
            y += 18f
            drawTotals(canvas, statement, y)
        }
        drawPageFooter(canvas, 1, totalPages(statement))
    }

    private fun drawOverflowPage(canvas: Canvas, statement: Statement, pageIndex: Int, total: Int) {
        val perPage = ROWS_PER_PAGE
        val start = (pageIndex - 1) * perPage
        val end = (start + perPage).coerceAtMost(statement.transactions.size)
        val pageTxns = statement.transactions.subList(start, end)
        val d = statement.details
        val template = findTemplate(d.bankTemplateId)
        val accent = Color.parseColor(template.headerColor)
        canvas.drawRect(0f, 0f, PAGE_WIDTH, 44f, Paint().apply { color = accent })
        canvas.drawText(template.shortName, PAGE_MARGIN, 20f, Paint().apply { color = White; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 12f })
        canvas.drawText("Account ${d.accountNumber}  •  Statement ${d.statementNumber}", PAGE_MARGIN, 34f, Paint().apply { color = Color.argb(220,255,255,255); textSize = 8f })
        canvas.drawText("Page $pageIndex of $total", PAGE_WIDTH - PAGE_MARGIN, 28f, Paint().apply { color = White; textSize = 9f; textAlign = Paint.Align.RIGHT })

        var y = 62f
        y = drawTableHeader(canvas, y)
        y = drawTransactions(canvas, pageTxns, y)
        if (end >= statement.transactions.size) {
            y += 8f
            canvas.drawText("End of statement", PAGE_MARGIN, y + 10f, Paint().apply { color = Slate600; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) })
            y += 18f
            drawTotals(canvas, statement, y)
        }
        drawPageFooter(canvas, pageIndex, total)
    }

    /** Draws page number footer on every page. */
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
