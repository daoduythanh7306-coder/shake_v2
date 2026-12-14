package com.shakelab.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/**
 * Biểu đồ sóng lực G theo thời gian thực dùng Ring Buffer để tránh cấp phát bộ nhớ liên tục.
 */
class WaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val capacity = 120
    private val buffer = FloatArray(capacity) { 1.0f }
    private var writeIndex = 0

    private var thresholdG: Float = 2.5f
    private val maxScaleG: Float = 5.5f

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A2F3A")
        strokeWidth = 2f
    }

    private val thresholdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF5252")
        strokeWidth = 3f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5FF")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9AA4B2")
        textSize = 26f
    }

    private val wavePath = Path()

    fun pushGForce(gForce: Float) {
        buffer[writeIndex] = gForce.coerceIn(0f, maxScaleG)
        writeIndex = (writeIndex + 1) % capacity
        postInvalidateOnAnimation()
    }

    fun setThresholdG(threshold: Float) {
        thresholdG = threshold
        invalidate()
    }

    fun clear() {
        buffer.fill(1.0f)
        writeIndex = 0
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val padTop = 16f
        val padBottom = 16f
        val usableH = h - padTop - padBottom

        fun gToY(g: Float): Float {
            val ratio = (g / maxScaleG).coerceIn(0f, 1f)
            return padTop + usableH * (1f - ratio)
        }

        // Đường lưới ngang 1G, 2G, 3G, 4G, 5G
        for (g in 1..5) {
            val y = gToY(g.toFloat())
            canvas.drawLine(0f, y, w, y, gridPaint)
            canvas.drawText("${g}G", 10f, y - 6f, textPaint)
        }

        // Đường ngưỡng phát hiện (Threshold)
        val thY = gToY(thresholdG)
        canvas.drawLine(0f, thY, w, thY, thresholdPaint)

        // Vẽ sóng lực G
        wavePath.reset()
        val stepX = w / (capacity - 1).toFloat()
        for (i in 0 until capacity) {
            val idx = (writeIndex + i) % capacity
            val x = i * stepX
            val y = gToY(buffer[idx])
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        canvas.drawPath(wavePath, wavePaint)
    }
}
