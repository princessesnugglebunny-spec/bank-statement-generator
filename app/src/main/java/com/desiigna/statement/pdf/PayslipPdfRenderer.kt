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
import com.desiigna.statement.core.au.AuMoney
import com.desiigna.statement.data.Payslip
import com.desiigna.statement.data.PayslipTemplate
import java.io.File
import java.io.FileOutputStream

object PayslipPdfRenderer {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val M = 40f

    fun renderToFile(context: Context, slip: Payslip, logo: Bitmap?, file: File): Uri {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        draw(page.canvas, slip, logo)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun renderPreviewBitmap(slip: Payslip, logo: Bitmap?): Bitmap {
        val bmp = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        draw(canvas, slip, logo)
        return bmp
    }

    private fun draw(canvas: Canvas, slip: Payslip, logo: Bitmap?) {
        val accent = runCatching { Color.parseColor(slip.accentHex) }.getOrDefault(Color.parseColor("#2F6F6A"))
        val ink = Color.parseColor("#141311")
        val muted = Color.parseColor("#5B6470")
        val line = Color.parseColor("#D7D2C8")
        val paper = Color.parseColor("#F6F2E9")

        val headerH = if (slip.template == PayslipTemplate.PROFESSIONAL) 96f else 78f
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerH, fill(accent))
        var nameX = M
        if (logo != null) {
            val h = 42f
            val w = h * (logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat())
            canvas.drawBitmap(logo, null, RectF(M, 18f, M + w, 18f + h), null)
            nameX = M + w + 12f
        }
        val title = if (slip.employerTradingName.isNotBlank()) slip.employerTradingName else slip.employerName.ifBlank { "Payslip" }
        canvas.drawText(title, nameX, 38f, text(20f, Color.WHITE, bold = true))
        canvas.drawText("Payslip", nameX, 58f, text(10f, Color.WHITE))
        canvas.drawText("Pay date ${slip.payDate}", PAGE_WIDTH - M, 38f, text(10f, Color.WHITE, align = Paint.Align.RIGHT))
        canvas.drawText("Period ${slip.periodStart} – ${slip.periodEnd}", PAGE_WIDTH - M, 56f, text(10f, Color.WHITE, align = Paint.Align.RIGHT))

        var y = headerH + 24f
        y = section(canvas, "Employer", y, muted, line)
        y = kv(canvas, "Name", slip.employerName, y, ink, muted)
        if (slip.template == PayslipTemplate.PROFESSIONAL || slip.employerAbn.isNotBlank()) {
            if (slip.employerTradingName.isNotBlank()) y = kv(canvas, "Trading as", slip.employerTradingName, y, ink, muted)
            if (slip.employerAbn.isNotBlank()) y = kv(canvas, "ABN", slip.employerAbn, y, ink, muted)
            if (slip.employerAddress.isNotBlank()) y = kv(canvas, "Address", slip.employerAddress, y, ink, muted)
            if (slip.employerPhone.isNotBlank()) y = kv(canvas, "Phone", slip.employerPhone, y, ink, muted)
            if (slip.employerEmail.isNotBlank()) y = kv(canvas, "Email", slip.employerEmail, y, ink, muted)
        }

        y += 6f
        y = section(canvas, "Employee", y, muted, line)
        y = kv(canvas, "Name", slip.employeeName, y, ink, muted)
        y = kv(canvas, "Employment", slip.employmentType, y, ink, muted)
        y = kv(canvas, "Pay frequency", slip.payFrequency, y, ink, muted)
        if (slip.employeeAddress.isNotBlank()) y = kv(canvas, "Address", slip.employeeAddress, y, ink, muted)

        y += 6f
        y = section(canvas, "Earnings", y, muted, line)
        y = tableHeader(canvas, y, accent)
        y = row(canvas, "Ordinary hours (${trimHours(slip.hours)} @ ${AuMoney.formatCents(slip.hourlyRateCents)}/hr)", AuMoney.formatCents(slip.ordinaryCents), y, ink, line)
        if (slip.overtimeHours > 0 || slip.overtimeCents > 0) y = row(canvas, "Overtime (${trimHours(slip.overtimeHours)} @ ${AuMoney.formatCents(slip.overtimeRateCents)}/hr)", AuMoney.formatCents(slip.overtimeCents), y, ink, line)
        if (slip.allowancesCents > 0) y = row(canvas, "Allowances", AuMoney.formatCents(slip.allowancesCents), y, ink, line)
        y = totalRow(canvas, "Gross pay", AuMoney.formatCents(slip.grossCents), y, ink, paper)

        y += 8f
        y = section(canvas, "Deductions", y, muted, line)
        if (slip.otherDeductionsCents > 0) y = row(canvas, "Other deductions", "-${AuMoney.formatCents(slip.otherDeductionsCents)}", y, ink, line)
        y = row(canvas, "PAYG withholding", "-${AuMoney.formatCents(slip.taxWithheldCents)}", y, ink, line)
        y = totalRow(canvas, "Net pay", AuMoney.formatCents(slip.netCents), y, ink, Color.parseColor("#EEF6F4"))

        y += 8f
        y = section(canvas, "Superannuation & YTD", y, muted, line)
        y = kv(canvas, "Superannuation", AuMoney.formatCents(slip.superCents), y, ink, muted)
        if (slip.superFund.isNotBlank()) y = kv(canvas, "Super fund", slip.superFund, y, ink, muted)
        y = kv(canvas, "YTD gross", AuMoney.formatCents(slip.ytdGrossCents), y, ink, muted)
        y = kv(canvas, "YTD tax withheld", AuMoney.formatCents(slip.ytdTaxCents), y, ink, muted)
        y = kv(canvas, "YTD super", AuMoney.formatCents(slip.ytdSuperCents), y, ink, muted)

        if (slip.paymentMethod.isNotBlank() || slip.bsb.isNotBlank() || slip.accountNumber.isNotBlank()) {
            y += 8f
            y = section(canvas, "Payment", y, muted, line)
            y = kv(canvas, "Method", slip.paymentMethod, y, ink, muted)
            if (slip.bsb.isNotBlank()) y = kv(canvas, "BSB", slip.bsb, y, ink, muted)
            if (slip.accountNumber.isNotBlank()) y = kv(canvas, "Account", slip.accountNumber, y, ink, muted)
            if (slip.paymentReference.isNotBlank()) y = kv(canvas, "Reference", slip.paymentReference, y, ink, muted)
        }
        if (slip.notes.isNotBlank()) {
            y += 8f
            canvas.drawText("Notes: ${slip.notes}", M, y, text(9f, muted))
        }
    }

    private fun section(canvas: Canvas, title: String, y: Float, muted: Int, line: Int): Float {
        canvas.drawText(title.uppercase(), M, y, text(9f, muted, bold = true))
        canvas.drawLine(M, y + 6f, PAGE_WIDTH - M, y + 6f, stroke(line))
        return y + 20f
    }

    private fun kv(canvas: Canvas, label: String, value: String, y: Float, ink: Int, muted: Int): Float {
        canvas.drawText(label, M, y, text(9.5f, muted))
        canvas.drawText(value, M + 150f, y, text(9.5f, ink))
        return y + 16f
    }

    private fun tableHeader(canvas: Canvas, y: Float, accent: Int): Float {
        canvas.drawRect(M, y - 12f, PAGE_WIDTH - M, y + 8f, fill(Color.parseColor("#F3F6F5")))
        canvas.drawText("Item", M + 6f, y, text(9f, accent, bold = true))
        canvas.drawText("Amount", PAGE_WIDTH - M - 6f, y, text(9f, accent, bold = true, align = Paint.Align.RIGHT))
        return y + 20f
    }

    private fun row(canvas: Canvas, label: String, value: String, y: Float, ink: Int, line: Int): Float {
        canvas.drawText(label, M + 6f, y, text(9.5f, ink))
        canvas.drawText(value, PAGE_WIDTH - M - 6f, y, text(9.5f, ink, align = Paint.Align.RIGHT))
        canvas.drawLine(M, y + 6f, PAGE_WIDTH - M, y + 6f, stroke(line))
        return y + 18f
    }

    private fun totalRow(canvas: Canvas, label: String, value: String, y: Float, ink: Int, bg: Int): Float {
        canvas.drawRect(M, y - 12f, PAGE_WIDTH - M, y + 10f, fill(bg))
        canvas.drawText(label, M + 6f, y, text(10f, ink, bold = true))
        canvas.drawText(value, PAGE_WIDTH - M - 6f, y, text(10f, ink, bold = true, align = Paint.Align.RIGHT))
        return y + 22f
    }

    private fun trimHours(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(java.util.Locale.US, "%.2f", v)

    private fun text(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private fun stroke(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = 1f }
}
