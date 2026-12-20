package com.example.digitaldiary.customview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class PhotoEditorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var photo: Bitmap? = null
    private var overlayText: String = ""

    private var textX = 0f
    private var textY = 0f
    private var textSize = 48f

    private var dragging = false

    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = this@PhotoEditorView.textSize
        textAlign = Paint.Align.CENTER
        setShadowLayer(5f, 2f, 2f, Color.BLACK)
    }

    fun setPhoto(bitmap: Bitmap) {
        photo = bitmap
        invalidate()
    }

    fun setOverlayText(text: String) {
        overlayText = text

        if (width > 0 && height > 0) {
            textX = width / 2f
            textY = height / 2f
        }

        invalidate()
    }

    fun setOverlayTextSize(size: Float) {
        textSize = size
        textPaint.textSize = size
        invalidate()
    }

    override fun onSizeChanged(
        w: Int,
        h: Int,
        oldw: Int,
        oldh: Int
    ) {
        super.onSizeChanged(w, h, oldw, oldh)

        if (w > 0 && h > 0 && textX == 0f && textY == 0f) {
            textX = w / 2f
            textY = h / 2f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val bitmap = photo ?: return

        val scale = minOf(
            width.toFloat() / bitmap.width,
            height.toFloat() / bitmap.height
        )

        val displayedWidth = bitmap.width * scale
        val displayedHeight = bitmap.height * scale

        val left = (width - displayedWidth) / 2f
        val top = (height - displayedHeight) / 2f

        val destination = RectF(
            left,
            top,
            left + displayedWidth,
            top + displayedHeight
        )

        canvas.drawBitmap(bitmap, null, destination, imagePaint)

        if (overlayText.isNotBlank()) {
            canvas.drawText(
                overlayText,
                textX,
                textY,
                textPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (overlayText.isBlank()) {
            return false
        }

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                dragging = true
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    textX = event.x
                    textY = event.y
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                dragging = false
                performClick()
                return true
            }
        }

        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun createEditedBitmap(): Bitmap? {
        val original = photo ?: return null

        val result = original.copy(
            Bitmap.Config.ARGB_8888,
            true
        ) ?: return null

        val canvas = Canvas(result)

        if (overlayText.isNotBlank()) {

            val scale = minOf(
                width.toFloat() / original.width,
                height.toFloat() / original.height
            )

            val displayedWidth = original.width * scale
            val displayedHeight = original.height * scale

            val left = (width - displayedWidth) / 2f
            val top = (height - displayedHeight) / 2f

            val originalX = (textX - left) / scale
            val originalY = (textY - top) / scale

            val imageTextPaint = Paint(textPaint).apply {
                textSize = this@PhotoEditorView.textSize / scale
            }

            canvas.drawText(
                overlayText,
                originalX,
                originalY,
                imageTextPaint
            )
        }

        return result
    }
}