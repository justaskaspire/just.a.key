package com.justaskaspire.justakey.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class KeyboardView(context: Context) : View(context) {

    interface KeyboardActionListener {
        fun onText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onShiftChanged(shifted: Boolean)
        fun onSwitchLanguage()
    }

    var actionListener: KeyboardActionListener? = null
    private var shifted = false
    private var pressedKey: Key? = null

    private val rows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
        listOf("?123", "🌐", ",", "space", ".", "↵")
    )

    private val density = resources.displayMetrics.density
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD8E1EF.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202633.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 18f * resources.displayMetrics.scaledDensity
    }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8ECF2.toInt() }

    private data class Key(val label: String, val bounds: RectF, val output: String)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (248 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(backgroundPaint.color)
        val keys = buildKeys()
        keys.forEach { key ->
            canvas.drawRoundRect(
                key.bounds,
                7f * density,
                7f * density,
                if (key == pressedKey) pressedPaint else keyPaint
            )
            val label = if (key.label == "space") "English" else key.label
            val baseline = key.bounds.centerY() - (textPaint.ascent() + textPaint.descent()) / 2
            canvas.drawText(label, key.bounds.centerX(), baseline, textPaint)
        }
    }

    private fun buildKeys(): List<Key> {
        val result = mutableListOf<Key>()
        val gap = 4f * density
        val rowHeight = height / rows.size.toFloat()

        rows.forEachIndexed { rowIndex, row ->
            val sideInset = if (rowIndex == 1) width * 0.045f else 0f
            val availableWidth = width - sideInset * 2
            val unitCount = when (rowIndex) {
                0 -> 10f
                1 -> 9f
                2 -> 10f
                else -> 10f
            }
            val unitWidth = availableWidth / unitCount
            val units = row.map { label ->
                when (label) {
                    "⇧", "⌫", "?123", "↵" -> 1.35f
                    "🌐", ",", "." -> 0.8f
                    "space" -> 4.9f
                    else -> 1f
                }
            }
            val totalUnits = units.sum()
            val scale = availableWidth / totalUnits
            var x = sideInset
            row.forEachIndexed { index, label ->
                val keyWidth = units[index] * scale
                val rect = RectF(
                    x + gap / 2,
                    rowIndex * rowHeight + gap / 2,
                    x + keyWidth - gap / 2,
                    (rowIndex + 1) * rowHeight - gap / 2
                )
                val output = when (label) {
                    "space" -> " "
                    else -> label
                }
                result += Key(label, rect, output)
                x += keyWidth
            }
        }
        return result
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                pressedKey = buildKeys().firstOrNull { it.bounds.contains(event.x, event.y) }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val key = buildKeys().firstOrNull { it.bounds.contains(event.x, event.y) }
                pressedKey = null
                invalidate()
                key?.let(::handleKey)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedKey = null
                invalidate()
                return true
            }
        }
        return true
    }

    private fun handleKey(key: Key) {
        when (key.label) {
            "⇧" -> {
                shifted = !shifted
                actionListener?.onShiftChanged(shifted)
                invalidate()
            }
            "⌫" -> actionListener?.onBackspace()
            "↵" -> actionListener?.onEnter()
            "🌐" -> actionListener?.onSwitchLanguage()
            "?123" -> actionListener?.onText("?123")
            else -> {
                val value = if (shifted) key.output.uppercase() else key.output
                actionListener?.onText(value)
                if (shifted && key.label.length == 1) {
                    shifted = false
                    actionListener?.onShiftChanged(false)
                    invalidate()
                }
            }
        }
    }
}
