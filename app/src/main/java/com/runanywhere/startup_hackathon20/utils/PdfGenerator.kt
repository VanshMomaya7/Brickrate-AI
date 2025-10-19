package com.runanywhere.startup_hackathon20.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import com.runanywhere.startup_hackathon20.model.Quote
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

object PdfGenerator {

    fun createPdfForQuote(context: Context, quote: Quote): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)

        val canvas = page.canvas
        val paint = Paint()
        val numberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())

        // Set up paint for different text styles
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }

        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }

        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.DEFAULT
        }

        val valuePaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }

        var yPosition = 80f
        val leftMargin = 50f
        val rightMargin = 545f

        // Title
        canvas.drawText("Brickrate AI - Construction Estimate", leftMargin, yPosition, titlePaint)
        yPosition += 40f

        // Generated date
        canvas.drawText("Generated: ${dateFormat.format(Date())}", leftMargin, yPosition, bodyPaint)
        yPosition += 30f

        // Separator line
        canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, bodyPaint)
        yPosition += 30f

        // Project Details
        canvas.drawText("Project Details", leftMargin, yPosition, headerPaint)
        yPosition += 25f

        canvas.drawText("Layout Type:", leftMargin, yPosition, bodyPaint)
        canvas.drawText(
            quote.layout.name.lowercase().replaceFirstChar { it.uppercase() },
            leftMargin + 150f, yPosition, valuePaint
        )
        yPosition += 20f

        canvas.drawText("Plot Area:", leftMargin, yPosition, bodyPaint)
        canvas.drawText("${quote.area.toInt()} sq m", leftMargin + 150f, yPosition, valuePaint)
        yPosition += 20f

        canvas.drawText("Location:", leftMargin, yPosition, bodyPaint)
        canvas.drawText(quote.city, leftMargin + 150f, yPosition, valuePaint)
        yPosition += 20f

        canvas.drawText("Quote ID:", leftMargin, yPosition, bodyPaint)
        canvas.drawText(quote.id, leftMargin + 150f, yPosition, valuePaint)
        yPosition += 40f

        // Cost Breakdown
        canvas.drawText("Cost Breakdown", leftMargin, yPosition, headerPaint)
        yPosition += 25f

        // Draw table header
        val tableStartY = yPosition
        canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, bodyPaint)
        yPosition += 20f

        canvas.drawText("Category", leftMargin + 10f, yPosition, valuePaint)
        canvas.drawText("Amount", rightMargin - 100f, yPosition, valuePaint)
        yPosition += 15f

        canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, bodyPaint)
        yPosition += 20f

        // Breakdown items
        quote.breakdown.forEach { (category, amount) ->
            canvas.drawText(category, leftMargin + 10f, yPosition, bodyPaint)
            canvas.drawText(numberFormat.format(amount), rightMargin - 100f, yPosition, bodyPaint)
            yPosition += 20f
        }

        // Total line
        canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, bodyPaint)
        yPosition += 20f

        canvas.drawText("TOTAL", leftMargin + 10f, yPosition, headerPaint)
        canvas.drawText(
            numberFormat.format(quote.total),
            rightMargin - 100f,
            yPosition,
            headerPaint
        )
        yPosition += 15f

        canvas.drawLine(leftMargin, yPosition, rightMargin, yPosition, headerPaint)
        yPosition += 40f

        // Layout description
        canvas.drawText("Layout Description", leftMargin, yPosition, headerPaint)
        yPosition += 25f

        val description = when (quote.layout) {
            com.runanywhere.startup_hackathon20.model.LayoutType.COMPACT ->
                "Basic construction with essential features. Includes standard materials\nand basic finishes suitable for budget-conscious projects."

            com.runanywhere.startup_hackathon20.model.LayoutType.STANDARD ->
                "Balanced approach with good quality materials and finishes.\nOffers a good compromise between cost and quality."

            com.runanywhere.startup_hackathon20.model.LayoutType.PREMIUM ->
                "High-end construction with premium materials and finishes.\nIncludes luxury features and top-quality components."
        }

        description.split("\n").forEach { line ->
            canvas.drawText(line, leftMargin, yPosition, bodyPaint)
            yPosition += 18f
        }

        yPosition += 30f

        // Footer
        canvas.drawText(
            "Note: This is an estimated quote based on standard rates.",
            leftMargin,
            yPosition,
            bodyPaint
        )
        yPosition += 18f
        canvas.drawText(
            "Final costs may vary based on site conditions and material prices.",
            leftMargin,
            yPosition,
            bodyPaint
        )

        // Draw border
        canvas.drawRect(30f, 30f, 565f, 812f, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })

        pdfDocument.finishPage(page)

        // Save the PDF
        val pdfDir = File(context.cacheDir, "pdfs")
        if (!pdfDir.exists()) {
            pdfDir.mkdirs()
        }

        val pdfFile = File(pdfDir, "quote_${quote.id}.pdf")

        try {
            val fos = FileOutputStream(pdfFile)
            pdfDocument.writeTo(fos)
            fos.close()
        } finally {
            pdfDocument.close()
        }

        return pdfFile
    }
}