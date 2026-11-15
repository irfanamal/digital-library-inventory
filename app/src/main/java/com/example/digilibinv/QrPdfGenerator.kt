package com.example.digilibinv

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

object QrPdfGenerator {

    // ISO A4 page dimensions in points (1/72 inch)
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842

    const val MARGIN_LEFT = 20f
    const val MARGIN_TOP = 25f
    const val SPACING_X = 8f
    const val SPACING_Y = 6f

    fun printOrSavePdf(
        context: Context,
        uuids: List<String>,
        cols: Int = 6,
        rows: Int = 8
    ) {
        if (uuids.isEmpty()) return

        val validCols = maxOf(1, cols)
        val validRows = maxOf(1, rows)
        val itemsPerPage = validCols * validRows

        val printableWidth = PAGE_WIDTH - (2 * MARGIN_LEFT) - ((validCols - 1) * SPACING_X)
        val printableHeight = PAGE_HEIGHT - (2 * MARGIN_TOP) - ((validRows - 1) * SPACING_Y)

        val cellWidth = printableWidth / validCols
        val cellHeight = printableHeight / validRows

        val qrSize = minOf(cellWidth * 0.82f, cellHeight * 0.72f)
        val fontSize = minOf(cellWidth * 0.12f, cellHeight * 0.18f, 14f)

        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Book_QR_Labels_${System.currentTimeMillis()}"

        printManager.print(jobName, object : PrintDocumentAdapter() {
            private var pdfFileDescriptor: ParcelFileDescriptor? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }

                val totalPages = (uuids.size + itemsPerPage - 1) / itemsPerPage
                val info = PrintDocumentInfo.Builder("Book_QR_Labels.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(totalPages)
                    .build()

                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) return
                pdfFileDescriptor = destination

                val document = PdfDocument()

                val borderPaint = Paint().apply {
                    color = Color.LTGRAY
                    style = Paint.Style.STROKE
                    strokeWidth = 0.5f
                }

                val textPaint = Paint().apply {
                    color = Color.BLACK
                    textSize = fontSize
                    typeface = Typeface.MONOSPACE
                    isFakeBoldText = true
                    textAlign = Paint.Align.CENTER
                }

                val totalPages = (uuids.size + itemsPerPage - 1) / itemsPerPage

                for (pageIndex in 0 until totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                    val page = document.startPage(pageInfo)
                    val canvas = page.canvas

                    val startIndex = pageIndex * itemsPerPage
                    val endIndex = minOf(startIndex + itemsPerPage, uuids.size)

                    for (i in startIndex until endIndex) {
                        val itemIndexOnPage = i - startIndex
                        val col = itemIndexOnPage % validCols
                        val row = itemIndexOnPage / validCols

                        val x = MARGIN_LEFT + col * (cellWidth + SPACING_X)
                        val y = MARGIN_TOP + row * (cellHeight + SPACING_Y)

                        val cellRect = RectF(x, y, x + cellWidth, y + cellHeight)
                        canvas.drawRoundRect(cellRect, 4f, 4f, borderPaint)

                        val uuid = uuids[i]
                        val qrBitmap = QrGenerator.generateQrBitmap(uuid, sizePx = 200)

                        if (qrBitmap != null) {
                            val qrLeft = x + (cellWidth - qrSize) / 2f
                            val qrTop = y + (cellHeight - qrSize - fontSize) / 2.5f
                            val qrRect = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
                            canvas.drawBitmap(qrBitmap, null, qrRect, null)
                        }

                        // Draw raw UUID text centered beneath the QR code
                        val textY = y + cellHeight - (cellHeight - qrSize) / 3f
                        canvas.drawText(uuid, x + cellWidth / 2f, textY, textPaint)
                    }

                    document.finishPage(page)
                }

                try {
                    FileOutputStream(destination.fileDescriptor).use { outputStream ->
                        document.writeTo(outputStream)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    e.printStackTrace()
                    callback?.onWriteFailed(e.localizedMessage)
                } finally {
                    document.close()
                }
            }
        }, PrintAttributes.Builder().build())
    }
}
