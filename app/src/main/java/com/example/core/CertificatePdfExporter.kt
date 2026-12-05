package com.example.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.model.Certificate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CertificatePdfExporter {
    suspend fun writeCertificatePdf(
        context: Context,
        outputUri: Uri,
        certificate: Certificate
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // A4 Landscape
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Warm cream backdrop
            canvas.drawColor(Color.rgb(253, 248, 240))

            // Outer royal purple border
            val outerBorder = Paint().apply {
                color = Color.rgb(75, 34, 143)
                style = Paint.Style.STROKE
                strokeWidth = 10f
            }
            canvas.drawRect(24f, 24f, 818f, 571f, outerBorder)

            // Inner tangerine accent border
            val innerBorder = Paint().apply {
                color = Color.rgb(232, 99, 32)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRect(38f, 38f, 804f, 557f, innerBorder)

            // Header badge
            val badgePaint = Paint().apply {
                color = Color.rgb(75, 34, 143)
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(291f, 68f, 551f, 102f), 17f, 17f, badgePaint)

            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(certificate.platformName.uppercase(), 421f, 90f, badgeTextPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 24, 43)
                textSize = 34f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Certificate of Artistic Achievement", 421f, 165f, titlePaint)

            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(99, 87, 116)
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("This certifies that", 421f, 215f, subtitlePaint)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(75, 34, 143)
                textSize = 32f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(certificate.studentName, 421f, 268f, namePaint)

            // Underline
            val linePaint = Paint().apply {
                color = Color.rgb(232, 99, 32)
                strokeWidth = 2f
            }
            canvas.drawLine(220f, 282f, 622f, 282f, linePaint)

            canvas.drawText("has successfully completed the art mastery course", 421f, 322f, subtitlePaint)

            val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 24, 43)
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(certificate.courseTitle, 421f, 368f, coursePaint)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(70, 60, 85)
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("Instructor: ${certificate.instructorName}", 80f, 465f, footerPaint)
            canvas.drawText("Completed: ${certificate.completionDateLabel}", 80f, 490f, footerPaint)

            val rightFooterPaint = Paint(footerPaint).apply {
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Certificate ID: ${certificate.id.ifBlank { certificate.verificationCode }}", 762f, 465f, rightFooterPaint)
            canvas.drawText("Verification Code: ${certificate.verificationCode}", 762f, 490f, rightFooterPaint)

            pdfDocument.finishPage(page)

            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                pdfDocument.writeTo(out)
            } ?: error("Unable to open output stream for certificate PDF.")
            pdfDocument.close()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
