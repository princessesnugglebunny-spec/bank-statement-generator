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

    private enum class LayoutStyle { CLASSIC, MODERN, COMPACT }
    private fun styleFor(id: String): LayoutStyle = when {
        id in setOf("cba","westpac","anz","nab","stgeorge","bankofmelbourne","banksa") -> LayoutStyle.CLASSIC
        id in setOf("ing","up","macquarie","ubank","revolut","judo","me","amp") -> LayoutStyle.MODERN
        id in setOf("bendigo","boq","suncorp","newcastle","heritage","peoples","greatsouthern","beyond","regionalaustralia","imb","policebank","bankfirst","auswide","mystate","bankwest") -> LayoutStyle.COMPACT
        else -> LayoutStyle.values()[kotlin.math.abs(id.hashCode()) % LayoutStyle.values().size]
    }

    private data class BankContact(val phone: String, val web: String)
    private fun contactFor(id: String): BankContact = when (id) {
        "cba" -> BankContact("13 2221", "commbank.com.au")
        "westpac" -> BankContact("132 032", "westpac.com.au")
        "anz" -> BankContact("13 13 14", "anz.com.au")
        "nab" -> BankContact("13 22 65", "nab.com.au")
        "ing" -> BankContact("133 464", "ing.com.au")
        "up" -> BankContact("In-app support", "up.com.au")
        "macquarie" -> BankContact("13 31 74", "macquarie.com.au")
        "bendigo" -> BankContact("1300 236 344", "bendigobank.com.au")
        "bankwest" -> BankContact("13 17 19", "bankwest.com.au")
        "suncorp" -> BankContact("13 11 75", "suncorpbank.com.au")
        "boq" -> BankContact("1300 55 72 72", "boq.com.au")
        "hsbc" -> BankContact("132 308", "hsbc.com.au")
        "rabo" -> BankContact("1800 025 484", "rabobank.com.au")
        "ubank" -> BankContact("13 30 80", "ubank.com.au")
        "newcastle" -> BankContact("13 19 87", "newcastlepermanent.com.au")
        "heritage" -> BankContact("13 14 22", "heritage.com.au")
        "peoples" -> BankContact("13 11 82", "peopleschoice.com.au")
        "greatsouthern" -> BankContact("133 282", "greatsouthernbank.com.au")
        "beyond" -> BankContact("13 25 85", "beyondbank.com.au")
        "amp" -> BankContact("13 30 30", "amp.com.au")
        "stgeorge" -> BankContact("13 33 30", "stgeorge.com.au")
        "bankofmelbourne" -> BankContact("13 22 66", "bankofmelbourne.com.au")
        "banksa" -> BankContact("13 13 76", "banksa.com.au")
        "me" -> BankContact("13 15 63", "mebank.com.au")
        "regionalaustralia" -> BankContact("132 067", "regionalaustraliabank.com.au")
        "imb" -> BankContact("133 462", "imb.com.au")
        "policebank" -> BankContact("131 728", "policebank.com.au")
        "bankfirst" -> BankContact("1300 654 822", "bankfirst.com.au")
        "auswide" -> BankContact("1300 138 831", "auswidebank.com.au")
        "myState" -> BankContact("138 001", "mystate.com.au")
        "judo" -> BankContact("13 58 36", "judo.bank")
        "revolut" -> BankContact("In-app support", "revolut.com/en-AU")
        "bankofqueensland" -> BankContact("1300 55 72 72", "boq.com.au")
        "teachersmutual" -> BankContact("13 12 21", "tmbank.com.au")
        "qbank" -> BankContact("13 77 28", "qbank.com.au")
        "australianmutual" -> BankContact("13 61 91", "australianmutual.bank")
        "hume" -> BankContact("1300 004 863", "humebank.com.au")
        "gateway" -> BankContact("1300 302 474", "gatewaybank.com.au")
        "summerland" -> BankContact("1300 802 222", "summerland.com.au")
        "unity" -> BankContact("1300 36 2000", "unitybank.com.au")
        "move" -> BankContact("1300 362 216", "movebank.com.au")
        "serviceone" -> BankContact("1300 361 761", "serviceone.com.au")
        "easy-street" -> BankContact("1300 131 987", "easystreet.com.au")
        "g-and-c" -> BankContact("1300 364 400", "gcmutual.bank")
        "horizon" -> BankContact("1300 366 565", "horizonbank.com.au")
        "southern-cross" -> BankContact("1300 360 744", "sccu.com.au")
        "p-and-n" -> BankContact("13 25 77", "pnbank.com.au")
        "defence" -> BankContact("1800 033 139", "defencebank.com.au")
        "awa-alliance" -> BankContact("1300 921 705", "awaalliancebank.com.au")
        "bank-australia" -> BankContact("132 888", "bankaust.com.au")
        "cu-australia" -> BankContact("1800 207 232", "cua.com.au")
        else -> BankContact("13 0000", "${id}.com.au")
    }

    private fun drawStatement(canvas: Canvas, statement: Statement, logoBitmap: Bitmap? = null) {
        val d = statement.details
        val template = findTemplate(d.bankTemplateId)
        val accent = Color.parseColor(template.headerColor)
        val layoutStyle = styleFor(template.id)
        val headerH = when (layoutStyle) { LayoutStyle.CLASSIC -> 92f; LayoutStyle.MODERN -> 84f; LayoutStyle.COMPACT -> 78f }

        // Header band
        canvas.drawRect(0f, 0f, PAGE_WIDTH, headerH, Paint().apply { color = accent })
        if (logoBitmap != null) {
            val logoWidth = 52f
            val scale = logoWidth / logoBitmap.width.toFloat()
            val logoHeight = logoBitmap.height * scale
            val dstRect = RectF(PAGE_MARGIN, 16f, PAGE_MARGIN + logoWidth, 16f + logoHeight)
            canvas.drawBitmap(logoBitmap, null, dstRect, Paint())
        }
        val nameX = if (logoBitmap != null) PAGE_MARGIN + 62f else PAGE_MARGIN
        val titleSize = when (layoutStyle) { LayoutStyle.CLASSIC -> 22f; LayoutStyle.MODERN -> 20f; LayoutStyle.COMPACT -> 18f }
        canvas.drawText(template.shortName, nameX, 34f, Paint().apply { color = White; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = titleSize })
        canvas.drawText(template.name, nameX, 50f, Paint().apply { color = Color.argb(210,255,255,255); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f })
        val contact = contactFor(template.id)
        canvas.drawText("${contact.phone}  |  ${contact.web}", nameX, 66f, Paint().apply { color = Color.argb(190,255,255,255); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 7.5f })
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
        meta("Enquiries", contact.phone)

        y = maxOf(y, ry) + 10f

        // Summary row
        val boxY = y
        val boxH = if (layoutStyle == LayoutStyle.COMPACT) 32f else 36f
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
        y = boxY + boxH + if (layoutStyle == LayoutStyle.MODERN) 14f else 18f
        val sectionTitle = when (layoutStyle) {
            LayoutStyle.CLASSIC -> "Your transactions"
            LayoutStyle.MODERN -> "Transactions"
            LayoutStyle.COMPACT -> "Transaction details"
        }
        canvas.drawText(sectionTitle, PAGE_MARGIN, y - 4f, Paint().apply { color = Ink; textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        y += 8f
        y = drawTableHeader(canvas, y, template.layoutFamily)
        // Opening balance row
        canvas.drawText(d.fromDate, PAGE_MARGIN + 4f, y + 11f, Paint().apply { color = Ink; textSize = 9f })
        canvas.drawText(template.layoutFamily.openingLabel, PAGE_MARGIN + 90f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        canvas.drawText(formatMoney(statement.details.openingBalance), PAGE_WIDTH - PAGE_MARGIN - 40f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        canvas.drawLine(PAGE_MARGIN, y + 16f, PAGE_WIDTH - PAGE_MARGIN, y + 16f, Paint().apply { color = Slate300; strokeWidth = 0.5f })
        y += 20f
        val firstPageTxns = statement.transactions.take(ROWS_PER_PAGE)
        y = drawTransactions(canvas, firstPageTxns, y, template.layoutFamily)
        if (statement.transactions.size <= ROWS_PER_PAGE) {
            canvas.drawText(d.toDate, PAGE_MARGIN + 4f, y + 11f, Paint().apply { color = Ink; textSize = 9f })
            canvas.drawText("Closing balance", PAGE_MARGIN + 90f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
            canvas.drawText(formatMoney(statement.closingBalance) + template.layoutFamily.balanceSuffix(statement.closingBalance), PAGE_WIDTH - PAGE_MARGIN - 40f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
            y += 22f
            canvas.drawText("End of statement", PAGE_MARGIN, y + 10f, Paint().apply { color = Slate600; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) })
            y += 18f
            drawTotals(canvas, statement, y)
        }
        drawPageFooter(canvas, 1, totalPages(statement), statement)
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
        y = drawTableHeader(canvas, y, template.layoutFamily)
        y = drawTransactions(canvas, pageTxns, y, template.layoutFamily)
        if (end >= statement.transactions.size) {
            val d2 = statement.details
            canvas.drawText(d2.toDate, PAGE_MARGIN + 4f, y + 11f, Paint().apply { color = Ink; textSize = 9f })
            canvas.drawText("Closing balance", PAGE_MARGIN + 90f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
            canvas.drawText(formatMoney(statement.closingBalance) + template.layoutFamily.balanceSuffix(statement.closingBalance), PAGE_WIDTH - PAGE_MARGIN - 40f, y + 11f, Paint().apply { color = Ink; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
            y += 22f
            canvas.drawText("End of statement", PAGE_MARGIN, y + 10f, Paint().apply { color = Slate600; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) })
            y += 18f
            drawTotals(canvas, statement, y)
        }
        drawPageFooter(canvas, pageIndex, total, statement)
    }

    /** Draws page number footer on every page. */
    private fun drawPageFooter(canvas: Canvas, pageIndex: Int, totalPages: Int, statement: Statement? = null) {
        val footerPaint = Paint().apply {
            color = Slate600
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Page $pageIndex of $totalPages", PAGE_MARGIN, PAGE_HEIGHT - 28f, footerPaint)
        val template = statement?.details?.let { findTemplate(it.bankTemplateId) }
        if (template != null) {
            val parts = buildList {
                add(template.name)
                if (template.abn.isNotBlank()) add("ABN ${template.abn}")
                if (template.afsl.isNotBlank()) add("AFSL ${template.afsl}")
                if (template.contactPhone.isNotBlank()) add(template.contactPhone)
                if (template.contactWeb.isNotBlank()) add(template.contactWeb)
            }
            canvas.drawText(parts.joinToString("  ·  "), PAGE_MARGIN + 80f, PAGE_HEIGHT - 28f, footerPaint)
        }
    }

    private fun drawTableHeader(canvas: Canvas, startY: Float, layout: com.desiigna.statement.data.AuStatementLayout): Float {
        val headerPaint = Paint().apply {
            color = Slate600
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 9f
        }
        val y = startY
        canvas.drawRect(PAGE_MARGIN, y - 2f, PAGE_WIDTH - PAGE_MARGIN, y + 18f, Paint().apply { color = Color.parseColor("#F1F5F9") })
        canvas.drawText("Date", PAGE_MARGIN + 4f, y + 12f, headerPaint)
        canvas.drawText(layout.descriptionLabel, PAGE_MARGIN + 90f, y + 12f, headerPaint)
        canvas.drawText(layout.debitLabel, PAGE_WIDTH - PAGE_MARGIN - 170f, y + 12f, headerPaint)
        canvas.drawText(layout.creditLabel, PAGE_WIDTH - PAGE_MARGIN - 100f, y + 12f, headerPaint)
        canvas.drawText("Balance", PAGE_WIDTH - PAGE_MARGIN - 40f, y + 12f, headerPaint)
        canvas.drawLine(PAGE_MARGIN, y + 18f, PAGE_WIDTH - PAGE_MARGIN, y + 18f, Paint().apply { color = Ink; strokeWidth = 1f })
        return y + 28f
    }

    private fun drawTransactions(canvas: Canvas, txns: List<com.desiigna.statement.data.Transaction>, startY: Float, layout: com.desiigna.statement.data.AuStatementLayout): Float {
        val datePaint = Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f }
        val particularsPaint = Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f }
        val debitPaint = Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f }
        val creditPaint = Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); textSize = 9f }
        val balancePaint = Paint().apply { color = Ink; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textSize = 9f }
        val divider = Paint().apply { color = Slate300; strokeWidth = 0.5f }

        var y = startY
        val rowH = 18f
        for ((i, txn) in txns.withIndex()) {
            val bg = if (i % 2 == 1) Color.parseColor("#FBFCFE") else White
            canvas.drawRect(PAGE_MARGIN, y - 2f, PAGE_WIDTH - PAGE_MARGIN, y + rowH - 2f, Paint().apply { color = bg })
            canvas.drawText(txn.date, PAGE_MARGIN + 4f, y + 11f, datePaint)
            val desc = if (txn.refNo.isNotBlank()) "${txn.particulars}  ${txn.refNo}" else txn.particulars
            canvas.drawText(desc.take(48), PAGE_MARGIN + 90f, y + 11f, particularsPaint)
            txn.debit?.let { canvas.drawText(formatMoney(it), PAGE_WIDTH - PAGE_MARGIN - 170f, y + 11f, debitPaint) }
            txn.credit?.let { canvas.drawText(formatMoney(it), PAGE_WIDTH - PAGE_MARGIN - 100f, y + 11f, creditPaint) }
            canvas.drawText(formatMoney(txn.balance) + layout.balanceSuffix(txn.balance), PAGE_WIDTH - PAGE_MARGIN - 40f, y + 11f, balancePaint)
            canvas.drawLine(PAGE_MARGIN, y + rowH - 2f, PAGE_WIDTH - PAGE_MARGIN, y + rowH - 2f, divider)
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
