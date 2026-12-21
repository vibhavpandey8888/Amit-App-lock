package com.applock.samsungstyle

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

class PatternLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onPatternComplete: ((String) -> Unit)? = null

    private val selectedDots = mutableListOf<Int>()
    private val dotCenters = Array(9) { Pair(0f, 0f) }
    private var currentX = 0f
    private var currentY = 0f
    private var isDrawing = false
    private var isError = false

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0B8C1")
        style = Paint.Style.FILL
    }

    private val activeDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0381FE")
        style = Paint.Style.FILL
    }

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#330381FE")
        style = Paint.Style.FILL
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0381FE")
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.STROKE
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        setMeasuredDimension(size, size)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cellW = w / 3f
        val cellH = h / 3f
        for (i in 0 until 9) {
            val row = i / 3
            val col = i % 3
            dotCenters[i] = Pair(col * cellW + cellW / 2f, row * cellH + cellH / 2f)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val activeColor = if (isError) Color.parseColor("#E53935") else Color.parseColor("#0381FE")
        val haloColor = if (isError) Color.parseColor("#33E53935") else Color.parseColor("#330381FE")
        activeDotPaint.color = activeColor
        linePaint.color = activeColor
        haloPaint.color = haloColor

        // Draw connecting lines
        for (i in 0 until selectedDots.size - 1) {
            val start = dotCenters[selectedDots[i]]
            val end = dotCenters[selectedDots[i + 1]]
            canvas.drawLine(start.first, start.second, end.first, end.second, linePaint)
        }

        if (isDrawing && selectedDots.isNotEmpty()) {
            val last = dotCenters[selectedDots.last()]
            canvas.drawLine(last.first, last.second, currentX, currentY, linePaint)
        }

        // Draw 9 dots
        for (i in 0 until 9) {
            val (cx, cy) = dotCenters[i]
            if (selectedDots.contains(i)) {
                canvas.drawCircle(cx, cy, 34f, haloPaint)
                canvas.drawCircle(cx, cy, 16f, activeDotPaint)
            } else {
                canvas.drawCircle(cx, cy, 12f, dotPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isError = false
                selectedDots.clear()
                isDrawing = true
                currentX = event.x
                currentY = event.y
                checkHit(event.x, event.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                currentX = event.x
                currentY = event.y
                checkHit(event.x, event.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDrawing = false
                if (selectedDots.isNotEmpty()) {
                    val result = selectedDots.joinToString("")
                    onPatternComplete?.invoke(result)
                }
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun checkHit(x: Float, y: Float) {
        val hitRadius = width / 8f
        for (i in 0 until 9) {
            if (!selectedDots.contains(i)) {
                val (cx, cy) = dotCenters[i]
                if (hypot((x - cx).toDouble(), (y - cy).toDouble()) <= hitRadius) {
                    selectedDots.add(i)
                }
            }
        }
    }

    fun showErrorAndClear() {
        isError = true
        invalidate()
        postDelayed({
            isError = false
            selectedDots.clear()
            invalidate()
        }, 650)
    }

    fun clearPattern() {
        isError = false
        selectedDots.clear()
        invalidate()
    }
}
