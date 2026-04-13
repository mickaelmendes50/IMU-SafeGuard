package com.android.imu_donut

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class SimpleGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val pitchData = mutableListOf<Float>()
    private val rollData = mutableListOf<Float>()
    private val yawData = mutableListOf<Float>()
    private val maxDataPoints = 100

    private val gridPaint = Paint().apply {
        color = Color.parseColor("#CCCCCC")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val textPaint = Paint().apply {
        color = Color.BLACK
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }

    private val pitchPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
        color = Color.parseColor("#FF9800") // Orange
    }

    private val rollPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
        color = Color.parseColor("#4CAF50") // Green
    }

    private val yawPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
        color = Color.parseColor("#2196F3") // Blue
    }

    fun addDataPoint(pitch: Float, roll: Float, yaw: Float) {
        pitchData.add(pitch)
        rollData.add(roll)
        yawData.add(yaw)

        while (pitchData.size > maxDataPoints) pitchData.removeAt(0)
        while (rollData.size > maxDataPoints) rollData.removeAt(0)
        while (yawData.size > maxDataPoints) yawData.removeAt(0)

        invalidate()
    }

    fun clear() {
        pitchData.clear()
        rollData.clear()
        yawData.clear()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0) return

        val padding = 60f
        val graphWidth = width - padding * 2
        val graphHeight = height - padding * 2

        // Draw title
        textPaint.textSize = 28f
        textPaint.color = Color.BLACK
        canvas.drawText("PITCH / ROLL / YAW", width / 2f, padding / 2f, textPaint)

        // Draw border
        canvas.drawRect(padding, padding, width - padding, height - padding, gridPaint)

        // Draw horizontal grid lines (every 90 degrees)
        textPaint.textSize = 18f
        textPaint.color = Color.GRAY
        for (angle in -180..360 step 90) {
            val y = padding + graphHeight - ((angle + 180f) / 540f * graphHeight)
            if (y in padding..height - padding) {
                canvas.drawLine(padding, y, width - padding, y, gridPaint)
                canvas.drawText("$angle°", padding - 35f, y + 6f, textPaint)
            }
        }

        // Draw vertical grid lines
        for (i in 0..4) {
            val x = padding + (graphWidth / 4) * i
            canvas.drawLine(x, padding, x, height - padding, gridPaint)
        }

        // Draw legend
        textPaint.textSize = 14f
        textPaint.textAlign = Paint.Align.LEFT

        canvas.drawText("● Pitch", padding, height - 15f, pitchPaint)
        canvas.drawText("● Roll", padding + 100f, height - 15f, rollPaint)
        canvas.drawText("● Yaw", padding + 200f, height - 15f, yawPaint)

        // Draw Pitch data
        drawLine(canvas, pitchData, pitchPaint, padding, graphWidth, graphHeight)

        // Draw Roll data
        drawLine(canvas, rollData, rollPaint, padding, graphWidth, graphHeight)

        // Draw Yaw data
        drawLine(canvas, yawData, yawPaint, padding, graphWidth, graphHeight)
    }

    private fun drawLine(canvas: Canvas, data: List<Float>, paint: Paint,
                         padding: Float, graphWidth: Float, graphHeight: Float) {
        if (data.size < 2) return

        val xStep = graphWidth / maxDataPoints
        var lastX = padding + xStep * (data.size - 1)
        var lastY = padding + graphHeight - ((data.last() + 180f) / 540f * graphHeight)

        for (i in data.size - 2 downTo 0) {
            val x = padding + xStep * i
            val y = padding + graphHeight - ((data[i] + 180f) / 540f * graphHeight)

            canvas.drawLine(x, y, lastX, lastY, paint)
            lastX = x
            lastY = y
        }
    }
}