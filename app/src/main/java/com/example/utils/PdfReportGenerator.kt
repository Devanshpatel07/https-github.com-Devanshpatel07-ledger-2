package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.Log
import androidx.core.content.FileProvider
import com.example.db.TransactionEntity
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {
    private const val TAG = "PdfReportGenerator"

    private fun drawMultiLineNotes(canvas: Canvas, text: String, x: Float, startY: Float, paint: Paint, maxWidth: Float, lineSpacing: Float): Float {
        var y = startY
        val sourceLines = text.split("\n")
        var renderedAny = false
        for (sourceLine in sourceLines) {
            val words = sourceLine.split(Regex("\\s+"))
            var currentLine = ""
            for (word in words) {
                if (word.isEmpty()) continue
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                val width = paint.measureText(testLine)
                if (width > maxWidth) {
                    canvas.drawText(currentLine, x, y, paint)
                    y += lineSpacing
                    currentLine = word
                    renderedAny = true
                } else {
                    currentLine = testLine
                }
            }
            if (currentLine.isNotEmpty()) {
                canvas.drawText(currentLine, x, y, paint)
                y += lineSpacing
                renderedAny = true
            }
        }
        if (!renderedAny) {
            y += lineSpacing
        }
        return y
    }

    fun generateAndSharePDF(context: Context, transactions: List<TransactionEntity>, reportTitle: String) {
        val pdfDocument = PdfDocument()
        
        // Standard A4 Paper size: 595 x 842 points
        val pageWidth = 595
        val pageHeight = 842
        
        // Setup paints
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }
        
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 14f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            isAntiAlias = true
        }

        val subHeaderTextPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isAntiAlias = true
        }

        val titlePaint = Paint().apply {
            color = Color.rgb(103, 80, 164) // Material 3 Primary Purple
            textSize = 20f
            isAntiAlias = true
        }

        val linePaint = Paint().apply {
            color = Color.rgb(204, 204, 204)
            strokeWidth = 1f
        }

        val dividerPaint = Paint().apply {
            color = Color.rgb(103, 80, 164)
            strokeWidth = 2f
        }

        val rectPaint = Paint().apply {
            color = Color.rgb(103, 80, 164)
            style = Paint.Style.FILL
        }

        val summaryBgPaint = Paint().apply {
            color = Color.rgb(243, 237, 247) // Material 3 Light Purple surface
            style = Paint.Style.FILL
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        // Header Section on first page
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, rectPaint)
        canvas.drawText("KHATA LEDGER STATEMENT", 30f, 45f, headerTextPaint.apply { textSize = 22f })
        canvas.drawText(reportTitle, 30f, 75f, headerTextPaint.apply { textSize = 12f })
        canvas.drawText("Generated: " + Formatters.formatDate(System.currentTimeMillis()), 30f, 95f, headerTextPaint.apply { textSize = 9f })

        // Metrics Summaries
        var totalIn = 0.0
        var totalOut = 0.0
        for (tx in transactions) {
            if (tx.type == "credit") totalIn += tx.amount else totalOut += tx.amount
        }
        val netPosition = totalIn - totalOut

        canvas.drawRect(30f, 130f, (pageWidth - 30).toFloat(), 185f, summaryBgPaint)
        
        // Draw Summaries
        canvas.drawText("Total Transactions: ${transactions.size}", 45f, 150f, subHeaderTextPaint.apply { textPaint.color = Color.BLACK; textSize = 11f })
        canvas.drawText("Total Inflow (+): " + Formatters.formatCurrency(totalIn), 45f, 172f, textPaint.apply { color = Color.rgb(46, 125, 50); textSize = 12f })
        canvas.drawText("Total Outflow (-): " + Formatters.formatCurrency(totalOut), 230f, 172f, textPaint.apply { color = Color.rgb(198, 40, 40); textSize = 12f })
        canvas.drawText("Net Balance: " + Formatters.formatCurrency(netPosition), 420f, 172f, textPaint.apply { color = Color.BLACK; textSize = 12f })

        // Drawing table headers
        var yPos = 215f
        canvas.drawLine(30f, yPos, (pageWidth - 30).toFloat(), yPos, dividerPaint)
        yPos += 18f
        
        canvas.drawText("DATE", 35f, yPos, textPaint.apply { color = Color.rgb(103, 80, 164); textSize = 10f })
        canvas.drawText("CONTACT / PARTY", 115f, yPos, textPaint)
        canvas.drawText("NOTES & CATEGORY", 240f, yPos, textPaint)
        canvas.drawText("TYPE", 435f, yPos, textPaint)
        canvas.drawText("AMOUNT", 505f, yPos, textPaint)
        
        yPos += 10f
        canvas.drawLine(30f, yPos, (pageWidth - 30).toFloat(), yPos, linePaint)
        yPos += 18f

        val itemTextPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            isAntiAlias = true
        }

        for (tx in transactions) {
            // Check if we exceed page limits
            if (yPos > pageHeight - 50) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                
                // Draw normal page header
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 50f, rectPaint)
                canvas.drawText("KHATA LEDGER - PAGE $pageNum", 30f, 30f, headerTextPaint.apply { textSize = 14f })
                
                yPos = 80f
                canvas.drawLine(30f, yPos, (pageWidth - 30).toFloat(), yPos, dividerPaint)
                yPos += 18f
                canvas.drawText("DATE", 35f, yPos, textPaint.apply { color = Color.rgb(103, 80, 164); textSize = 10f })
                canvas.drawText("CONTACT / PARTY", 115f, yPos, textPaint)
                canvas.drawText("NOTES / SUMMARY", 240f, yPos, textPaint)
                canvas.drawText("TYPE", 435f, yPos, textPaint)
                canvas.drawText("AMOUNT", 505f, yPos, textPaint)
                yPos += 10f
                canvas.drawLine(30f, yPos, (pageWidth - 30).toFloat(), yPos, linePaint)
                yPos += 18f
            }

            // Draw transaction record row
            val dateStr = Formatters.formatDate(tx.timestamp)
            val partyName = tx.party ?: "General Cash"
            val truncatedPartyName = if (partyName.length > 20) partyName.take(17) + "..." else partyName
            
            val notesAndCat = "${tx.notes} (${tx.category})"

            val typeStr = if (tx.type == "credit") "INCOME" else "EXPENSE"
            val amtStr = Formatters.formatCurrency(tx.amount)

            canvas.drawText(dateStr, 35f, yPos, itemTextPaint)
            canvas.drawText(truncatedPartyName, 115f, yPos, itemTextPaint)
            
            val notesEndY = drawMultiLineNotes(
                canvas = canvas,
                text = notesAndCat,
                x = 240f,
                startY = yPos,
                paint = itemTextPaint.apply { color = Color.BLACK },
                maxWidth = 180f,
                lineSpacing = 11f
            )
            
            val isCredit = tx.type == "credit"
            canvas.drawText(typeStr, 435f, yPos, itemTextPaint.apply { color = if (isCredit) Color.rgb(46, 125, 50) else Color.rgb(198, 40, 40) })
            canvas.drawText(amtStr, 505f, yPos, itemTextPaint.apply { color = Color.BLACK })

            yPos = Math.max(yPos + 12f, notesEndY)
            canvas.drawLine(35f, yPos, (pageWidth - 35).toFloat(), yPos, linePaint.apply { color = Color.rgb(240, 240, 240) })
            yPos += 15f
        }

        pdfDocument.finishPage(page)
        
        // Save the PDF file to cache and share
        val file = File(context.cacheDir, "ledger_full_statement.pdf")
        try {
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()
            Log.d(TAG, "PDF generated successfully at cache: ${file.absolutePath}")

            val uri = FileProvider.getUriForFile(context, "com.example.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Ledger Account Statement")
                putExtra(Intent.EXTRA_TEXT, "Shared from your Khata Ledger Management app. Language translation applied.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Statement Report"))
        } catch (e: Exception) {
            Log.e(TAG, "Error generating or sharing PDF report file", e)
            pdfDocument.close()
        }
    }
}
