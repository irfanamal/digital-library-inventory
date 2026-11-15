package com.example.digilibinv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class LabelSheetPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var cols: Int = 6
    private var rows: Int = 8
    private var uuids: List<String> = emptyList()

    private val bgPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val shadowPaint = Paint().apply {
        color = Color.parseColor("#CCCCCC")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val borderPaint = Paint().apply {
        color = Color.parseColor("#999999")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val qrPaint = Paint().apply {
        color = Color.DKGRAY
        style = Paint.Style.FILL
    }

    private val textPaint = Paint().apply {
        color = Color.BLACK
        typeface = Typeface.MONOSPACE
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    fun updatePreview(cols: Int, rows: Int, uuids: List<String>) {
        this.cols = maxOf(1, cols)
        this.rows = maxOf(1, rows)
        this.uuids = uuids
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        // Maintain A4 aspect ratio (595 : 842)
        val height = (width * (842f / 595f)).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()

        if (viewWidth <= 0 || viewHeight <= 0) return

        val scale = viewWidth / QrPdfGenerator.PAGE_WIDTH

        // Draw page background
        val pageRect = RectF(0f, 0f, viewWidth, viewHeight)
        canvas.drawRect(pageRect, bgPaint)
        canvas.drawRect(pageRect, shadowPaint)

        val marginLeft = QrPdfGenerator.MARGIN_LEFT * scale
        val marginTop = QrPdfGenerator.MARGIN_TOP * scale
        val spacingX = QrPdfGenerator.SPACING_X * scale
        val spacingY = QrPdfGenerator.SPACING_Y * scale

        val printableWidth = viewWidth - (2 * marginLeft) - ((cols - 1) * spacingX)
        val printableHeight = viewHeight - (2 * marginTop) - ((rows - 1) * spacingY)

        val cellWidth = printableWidth / cols
        val cellHeight = printableHeight / rows

        val itemsPerPage = cols * rows
        val itemsToDraw = minOf(itemsPerPage, maxOf(1, uuids.size))

        textPaint.textSize = minOf(cellWidth * 0.14f, cellHeight * 0.18f, 12f * scale)

        for (i in 0 until itemsPerPage) {
            val col = i % cols
            val row = i / cols

            val x = marginLeft + col * (cellWidth + spacingX)
            val y = marginTop + row * (cellHeight + spacingY)

            val cellRect = RectF(x, y, x + cellWidth, y + cellHeight)
            canvas.drawRoundRect(cellRect, 3f, 3f, borderPaint)

            if (i < uuids.size) {
                val uuid = uuids[i]

                // Draw QR Code Placeholder Square
                val qrSize = minOf(cellWidth * 0.82f, cellHeight * 0.72f)
                val qrLeft = x + (cellWidth - qrSize) / 2f
                val qrTop = y + (cellHeight - qrSize - textPaint.textSize) / 2.5f
                val qrRect = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
                canvas.drawRect(qrRect, qrPaint)

                // Draw UUID text
                val textY = y + cellHeight - (cellHeight - qrSize) / 4f
                canvas.drawText(uuid, x + cellWidth / 2f, textY, textPaint)
            }
        }
    }
}
