package com.justaskaspire.justakey.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.text.InputType
import kotlin.math.max
import kotlin.math.min

class KeyboardView(context: Context) : View(context) {

    interface KeyboardActionListener {
        fun onText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onShiftChanged(shifted: Boolean)
        fun onLanguageChanged(language: KeyboardLanguage)
        fun onMoveCursor(direction: Int, steps: Int)
    }

    private data class PositionedKey(val key: KeyboardKey, val bounds: RectF)

    var actionListener: KeyboardActionListener? = null
    var language: KeyboardLanguage = KeyboardLanguage.ENGLISH
        private set

    private var shifted = false
    private var capsLock = false
    private var symbolPage = 0
    private var editorMode = EditorKeyboardMode.TEXT
    private var multiline = true
    private var activeKey: PositionedKey? = null
    private var popupValues: List<String> = emptyList()
    private var popupRects: List<RectF> = emptyList()
    private var popupSelection = -1
    private var popupVisible = false
    private var longPressTriggered = false
    private var cursorSwipe = false
    private var downX = 0f
    private var lastCursorX = 0f
    private var repeatBackspace = false
    private var navigationInsetBottom = 0

    private val handler = Handler(Looper.getMainLooper())
    private val density = resources.displayMetrics.density
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD8E2F0.toInt() }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE9EDF3.toInt() }
    private val toolbarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4F6F9.toInt() }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF303846.toInt() }
    private val popupSelectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF56647A.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF202633.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 18f * resources.displayMetrics.scaledDensity
    }
    private val toolbarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4C5667.toInt()
        textSize = 12f * resources.displayMetrics.scaledDensity
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF687384.toInt()
        textAlign = Paint.Align.RIGHT
        textSize = 9f * resources.displayMetrics.scaledDensity
    }
    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 18f * resources.displayMetrics.scaledDensity
    }

    private val longPressRunnable = Runnable {
        val positioned = activeKey ?: return@Runnable
        val key = positioned.key
        when {
            key.action == KeyAction.BACKSPACE -> {
                longPressTriggered = true
                repeatBackspace = true
                actionListener?.onBackspace()
                handler.postDelayed(backspaceRepeatRunnable, 65L)
            }
            key.alternatives.isNotEmpty() -> {
                longPressTriggered = true
                showPopup(positioned)
            }
        }
    }

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (repeatBackspace) {
                actionListener?.onBackspace()
                handler.postDelayed(this, 65L)
            }
        }
    }

    init {
        // Keep the gesture/navigation area clear instead of drawing keycaps beneath it.
        setOnApplyWindowInsetsListener { view, insets ->
            val bottom = if (android.os.Build.VERSION.SDK_INT >= 30) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetBottom
            }
            if (navigationInsetBottom != bottom) {
                navigationInsetBottom = bottom
                view.requestLayout()
                view.invalidate()
            }
            insets
        }
        isFocusable = false
        isClickable = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (306 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    private fun keyboardBottom(): Float =
        (height - navigationInsetBottom).coerceAtLeast(0).toFloat()

    fun setEditorInfo(info: EditorInfo?) {
        if (info == null) {
            editorMode = EditorKeyboardMode.TEXT
            multiline = true
            invalidate()
            return
        }
        val inputType = info.inputType
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        editorMode = when {
            inputClass == InputType.TYPE_CLASS_PHONE -> EditorKeyboardMode.PHONE
            inputClass == InputType.TYPE_CLASS_NUMBER &&
                (inputType and InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 -> EditorKeyboardMode.DECIMAL
            inputClass == InputType.TYPE_CLASS_NUMBER -> EditorKeyboardMode.NUMBER
            inputClass == InputType.TYPE_CLASS_TEXT &&
                (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) -> EditorKeyboardMode.EMAIL
            inputClass == InputType.TYPE_CLASS_TEXT &&
                variation == InputType.TYPE_TEXT_VARIATION_URI -> EditorKeyboardMode.URL
            else -> EditorKeyboardMode.TEXT
        }
        multiline = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (isPasswordField(inputClass, variation)) {
            symbolPage = 0
            shifted = false
            capsLock = false
        }
        invalidate()
    }

    private fun isPasswordField(inputClass: Int, variation: Int): Boolean {
        return (inputClass == InputType.TYPE_CLASS_TEXT &&
            (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (inputClass == InputType.TYPE_CLASS_NUMBER &&
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    }

    fun cycleLanguage() {
        language = language.next()
        shifted = false
        capsLock = false
        symbolPage = 0
        actionListener?.onLanguageChanged(language)
        invalidate()
    }

    fun setLanguageFromLocale(locale: String?) {
        KeyboardLanguage.fromLocale(locale)?.let {
            language = it
            invalidate()
        }
    }

    private fun currentRows(): List<List<KeyboardKey>> =
        KeyboardLayouts.rows(language, shifted || capsLock, symbolPage, editorMode, multiline)

    private fun toolbarHeight() = 40f * density

    private fun buildKeys(): List<PositionedKey> {
        val result = mutableListOf<PositionedKey>()
        val rows = currentRows()
        if (rows.isEmpty()) return result
        val top = toolbarHeight()
        val rowHeight = (keyboardBottom() - top) / rows.size.toFloat()
        val gap = 3f * density

        rows.forEachIndexed { rowIndex, row ->
            val sideInset = when (rowIndex) {
                2 -> width * 0.035f
                3 -> width * 0.005f
                else -> 0f
            }
            val available = width - sideInset * 2
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val unit = available / totalWeight
            var x = sideInset
            row.forEach { key ->
                val keyWidth = key.weight * unit
                val bounds = RectF(
                    x + gap / 2,
                    top + rowIndex * rowHeight + gap / 2,
                    x + keyWidth - gap / 2,
                    top + (rowIndex + 1) * rowHeight - gap / 2
                )
                result += PositionedKey(key, bounds)
                x += keyWidth
            }
        }
        return result
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val contentBottom = keyboardBottom()
        canvas.drawRect(0f, 0f, width.toFloat(), contentBottom, backgroundPaint)
        canvas.drawRect(0f, 0f, width.toFloat(), toolbarHeight(), toolbarPaint)
        val toolbarY = toolbarHeight() / 2f - (toolbarTextPaint.ascent() + toolbarTextPaint.descent()) / 2f
        toolbarTextPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("▦", 14f * density, toolbarY, toolbarTextPaint)
        toolbarTextPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(language.label, width * 0.5f, toolbarY, toolbarTextPaint)
        toolbarTextPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("⋮", width - 14f * density, toolbarY, toolbarTextPaint)

        buildKeys().forEach { positioned ->
            val isPressed = activeKey?.key == positioned.key && !popupVisible
            canvas.drawRoundRect(
                positioned.bounds,
                7f * density,
                7f * density,
                if (isPressed) pressedPaint else keyPaint
            )
            val label = when (positioned.key.action) {
                KeyAction.SPACE -> language.label
                else -> positioned.key.label
            }
            textPaint.textSize = when (positioned.key.action) {
                KeyAction.MODE, KeyAction.LANGUAGE, KeyAction.ENTER, KeyAction.SHIFT,
                KeyAction.BACKSPACE, KeyAction.SYMBOLS -> 15f * resources.displayMetrics.scaledDensity
                KeyAction.SPACE -> 13f * resources.displayMetrics.scaledDensity
                else -> 18f * resources.displayMetrics.scaledDensity
            }
            val baseline = positioned.bounds.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
            canvas.drawText(label, positioned.bounds.centerX(), baseline, textPaint)
            positioned.key.hint?.let { hint ->
                hintPaint.textSize = 9f * resources.displayMetrics.scaledDensity
                canvas.drawText(
                    hint,
                    positioned.bounds.right - 4f * density,
                    positioned.bounds.top + 11f * density,
                    hintPaint
                )
            }
        }
        if (popupVisible) drawPopup(canvas)
    }

    private fun showPopup(positioned: PositionedKey) {
        val values = listOf(positioned.key.output) + positioned.key.alternatives
        if (values.size < 2) return
        popupValues = values
        val itemWidth = 40f * density
        val popupWidth = itemWidth * values.size
        val popupHeight = 46f * density
        val left = (positioned.bounds.centerX() - popupWidth / 2f)
            .coerceIn(2f * density, max(2f * density, width - popupWidth - 2f * density))
        val top = max(toolbarHeight(), positioned.bounds.top - popupHeight - 5f * density)
        popupRects = values.indices.map { index ->
            RectF(
                left + index * itemWidth,
                top,
                left + (index + 1) * itemWidth,
                top + popupHeight
            )
        }
        popupSelection = 0
        popupVisible = true
        invalidate()
    }

    private fun drawPopup(canvas: Canvas) {
        if (popupRects.isEmpty()) return
        val outer = RectF(popupRects.first().left, popupRects.first().top,
            popupRects.last().right, popupRects.last().bottom)
        canvas.drawRoundRect(outer, 9f * density, 9f * density, popupPaint)
        popupRects.forEachIndexed { index, rect ->
            if (index == popupSelection) {
                canvas.drawRoundRect(rect, 7f * density, 7f * density, popupSelectedPaint)
            }
            val baseline = rect.centerY() - (popupTextPaint.ascent() + popupTextPaint.descent()) / 2f
            canvas.drawText(popupValues[index], rect.centerX(), baseline, popupTextPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                lastCursorX = event.x
                activeKey = buildKeys().firstOrNull { it.bounds.contains(event.x, event.y) }
                longPressTriggered = false
                cursorSwipe = false
                popupVisible = false
                popupRects = emptyList()
                repeatBackspace = false
                if (activeKey != null) {
                    handler.postDelayed(longPressRunnable, 430L)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (popupVisible) {
                    popupSelection = popupRects.indexOfFirst { it.contains(event.x, event.y) }
                    invalidate()
                    return true
                }
                val key = activeKey?.key
                if (key?.action == KeyAction.SPACE && kotlin.math.abs(event.x - downX) > 12f * density) {
                    cursorSwipe = true
                    handler.removeCallbacks(longPressRunnable)
                    val delta = event.x - lastCursorX
                    val threshold = 12f * density
                    val steps = (kotlin.math.abs(delta) / threshold).toInt()
                    if (steps > 0) {
                        actionListener?.onMoveCursor(if (delta > 0) 1 else -1, steps)
                        lastCursorX += (if (delta > 0) 1 else -1) * steps * threshold
                    }
                    return true
                }
                if (activeKey != null && !popupVisible && !longPressTriggered) {
                    // Keep the original key until release; this avoids accidental adjacent-key insertion.
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                repeatBackspace = false
                handler.removeCallbacks(backspaceRepeatRunnable)
                val key = activeKey?.key
                if (popupVisible) {
                    if (popupSelection in popupValues.indices) {
                        actionListener?.onText(popupValues[popupSelection])
                    }
                } else if (!longPressTriggered && !cursorSwipe && key != null) {
                    handleKey(key)
                }
                activeKey = null
                popupVisible = false
                popupRects = emptyList()
                invalidate()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                repeatBackspace = false
                handler.removeCallbacks(backspaceRepeatRunnable)
                activeKey = null
                popupVisible = false
                popupRects = emptyList()
                invalidate()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun handleKey(key: KeyboardKey) {
        when (key.action) {
            KeyAction.CHARACTER -> {
                actionListener?.onText(key.output)
                if (shifted && !capsLock) {
                    shifted = false
                    actionListener?.onShiftChanged(false)
                }
            }
            KeyAction.SHIFT -> {
                when {
                    capsLock -> {
                        capsLock = false
                        shifted = false
                    }
                    shifted -> capsLock = true
                    else -> shifted = true
                }
                actionListener?.onShiftChanged(shifted || capsLock)
            }
            KeyAction.BACKSPACE -> actionListener?.onBackspace()
            KeyAction.ENTER -> actionListener?.onEnter()
            KeyAction.LANGUAGE -> cycleLanguage()
            KeyAction.MODE -> {
                symbolPage = 1
                shifted = false
                invalidate()
            }
            KeyAction.SYMBOLS -> {
                symbolPage = if (symbolPage == 1) 2 else 0
                invalidate()
            }
            KeyAction.SPACE -> actionListener?.onText(" ")
        }
        invalidate()
    }
}
