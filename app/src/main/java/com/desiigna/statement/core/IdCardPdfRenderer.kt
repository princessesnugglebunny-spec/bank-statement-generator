package com.desiigna.statement.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

const val ID_DISCLAIMER = "SAMPLE • NOT A GOVERNMENT ID • NOT VALID FOR IDENTIFICATION"

/** Renders a synthetic AU ID card to a single-page PDF. */
object IdCardPdfRenderer {
    fun renderToFile(
        context: Context,
        record: IdCardRecord,
        photo: Bitmap?,
        logo: Bitmap?,
        outFile: File,
    ): android.net.Uri {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = doc.startPage(pageInfo)
        drawCard(page.canvas, record, photo, logo)
        doc.finishPage(page)
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )
    }

    fun renderBitmap(record: IdCardRecord, photo: Bitmap?, logo: Bitmap?, qr: Bitmap?): Bitmap {
        val w = 1012
        val h = 638
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardCanvas(canvas, RectF(0f, 0f, w.toFloat(), h.toFloat()), record, photo, logo, qr)
        return bmp
    }

    private fun drawCard(canvas: Canvas, record: IdCardRecord, photo: Bitmap?, logo: Bitmap?) {
        val qr = if (record.details.showQr) QrCode.render(record.qrPayload.ifBlank { qrPayload(record.details) }, 256) else null
        val cardRect = RectF(60f, 120f, 535f, 420f)
        drawCardCanvas(canvas, cardRect, record, photo, logo, qr)
        val note = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B6470")
            textSize = 10f
        }
        canvas.drawText("Pirax synthetic sample — not a government ID and not valid for identification.", 60f, 450f, note)
    }

    private fun drawCardCanvas(
        canvas: Canvas,
        rect: RectF,
        record: IdCardRecord,
        photo: Bitmap?,
        logo: Bitmap?,
        qr: Bitmap?,
    ) {
        val d = record.details
        val isTransparent = d.cardColourHex.equals(IdCardColours.TRANSPARENT, ignoreCase = true)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = parseColorSafe(d.cardColourHex, "#1F4F46") }
        canvas.drawRoundRect(rect, 24f, 24f, bg)
        if (isTransparent) {
            canvas.drawRoundRect(rect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C9D1DE"); style = Paint.Style.STROKE; strokeWidth = 2f
            })
        }

        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (isTransparent) Color.parseColor("#141311") else Color.parseColor("#F6F2E9"); alpha = if (isTransparent) 18 else 28 }
        canvas.drawRect(rect.left, rect.top + rect.height() * 0.28f, rect.right, rect.top + rect.height() * 0.42f, stripe)

        val primary = if (isTransparent) Color.parseColor("#141311") else Color.WHITE
        val secondary = if (isTransparent) Color.parseColor("#5B6470") else Color.parseColor("#E8EFEC")
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary; textSize = rect.height() * 0.075f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondary; textSize = rect.height() * 0.032f }
        val value = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary; textSize = rect.height() * 0.045f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = rect.height() * 0.034f }

        val pad = rect.width() * 0.05f
        var x = rect.left + pad
        var y = rect.top + pad + title.textSize

        if (logo != null) {
            val logoRect = RectF(rect.right - pad - rect.width() * 0.14f, rect.top + pad, rect.right - pad, rect.top + pad + rect.width() * 0.14f)
            canvas.drawBitmap(logo, null, logoRect, null)
        }

        canvas.drawText(d.templateType.label.uppercase(), x, y, title)
        y += rect.height() * 0.06f
        canvas.drawText(d.organisation.ifBlank { "PIRAX SAMPLE" }, x, y, small)

        val layout = d.layout ?: IdLayout()
        val photoRect = RectF(
            rect.left + rect.width() * layout.photo.x,
            rect.top + rect.height() * layout.photo.y,
            rect.left + rect.width() * (layout.photo.x + layout.photo.w),
            rect.top + rect.height() * (layout.photo.y + layout.photo.h),
        )
        val photoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DDE5E2") }
        canvas.drawRoundRect(photoRect, 12f, 12f, photoBg)
        if (photo != null) {
            canvas.drawBitmap(photo, null, photoRect, null)
        } else {
            val ph = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5B6470"); textSize = rect.height() * 0.04f; textAlign = Paint.Align.CENTER }
            canvas.drawText("PHOTO", photoRect.centerX(), photoRect.centerY(), ph)
        }

        val detailsX = rect.left + rect.width() * layout.details.x
        val detailsY = rect.top + rect.height() * layout.details.y
        val tx = detailsX
        fun row(lbl: String, v: String, yy: Float): Float {
            canvas.drawText(lbl, tx, yy, label)
            canvas.drawText(v.ifBlank { "-" }, tx, yy + value.textSize + 4f, value)
            return yy + value.textSize + label.textSize + rect.height() * 0.05f
        }
        var ty = detailsY
        ty = row("NAME", d.fullName, ty)
        ty = row("DOB", d.dateOfBirth, ty)
        ty = row("ID NUMBER", d.idNumber, ty)
        canvas.drawText("SUBURB / STATE", tx, ty, label)
        canvas.drawText("${d.suburb} ${d.state} ${d.postcode}".trim().ifBlank { "-" }, tx, ty + value.textSize + 4f, value)

        val rightX = detailsX + rect.width() * 0.35f
        var ry = detailsY
        canvas.drawText("ROLE / CLASS", rightX, ry, label)
        canvas.drawText(d.titleOrRole.ifBlank { "-" }, rightX, ry + value.textSize + 4f, small)
        ry += value.textSize + label.textSize + rect.height() * 0.05f
        canvas.drawText("ISSUE", rightX, ry, label)
        canvas.drawText(d.issueDate.ifBlank { "-" }, rightX, ry + value.textSize + 4f, small)
        ry += value.textSize + label.textSize + rect.height() * 0.05f
        canvas.drawText("EXPIRY", rightX, ry, label)
        canvas.drawText(d.expiryDate.ifBlank { "-" }, rightX, ry + value.textSize + 4f, small)

        if (qr != null) {
            val qrRect = RectF(
                rect.left + rect.width() * layout.qr.x,
                rect.top + rect.height() * layout.qr.y,
                rect.left + rect.width() * (layout.qr.x + layout.qr.w),
                rect.top + rect.height() * (layout.qr.y + layout.qr.h),
            )
            val qrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(qrRect, 6f, 6f, qrBg)
            canvas.drawBitmap(qr, null, RectF(qrRect.left + 4f, qrRect.top + 4f, qrRect.right - 4f, qrRect.bottom - 4f), null)
        }

        val extraLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E8EFEC"); textSize = rect.height() * 0.028f }
        val extraValue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = rect.height() * 0.036f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        if (d.emergencyContact.isNotBlank() || d.signature.isNotBlank()) {
            var ey = rect.bottom - pad - rect.height() * 0.15f
            if (d.emergencyContact.isNotBlank()) {
                canvas.drawText("EMERGENCY", x, ey, extraLabel)
                canvas.drawText(d.emergencyContact, x, ey + extraValue.textSize + 2f, extraValue)
                ey += extraValue.textSize + extraLabel.textSize + rect.height() * 0.02f
            }
            if (d.signature.isNotBlank()) {
                canvas.drawText("SIGNATURE", x, ey, extraLabel)
                canvas.drawText(d.signature, x, ey + extraValue.textSize + 2f, extraValue)
            }
        }

        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (d.cardColourHex.equals(IdCardColours.TRANSPARENT, ignoreCase = true)) Color.parseColor("#8A3A00") else Color.parseColor("#F7D9A8"); textSize = rect.height() * 0.034f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        canvas.drawText(ID_DISCLAIMER, rect.left + pad, rect.bottom - pad / 2, footer)
    }

    fun qrPayload(details: IdCardDetails): String =
        "PIRAX|${details.templateType.name}|${details.idNumber}|${details.fullName}|${details.dateOfBirth}|${details.state}|${details.expiryDate}"

    private fun parseColorSafe(hex: String, fallback: String): Int {
        if (hex.equals(IdCardColours.TRANSPARENT, ignoreCase = true)) return Color.TRANSPARENT
        return try { Color.parseColor(hex) } catch (_: Exception) { Color.parseColor(fallback) }
    }
}
