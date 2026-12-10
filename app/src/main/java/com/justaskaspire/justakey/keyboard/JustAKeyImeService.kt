package com.justaskaspire.justakey.keyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodSubtype
import android.text.InputType
import android.graphics.Color
import android.os.Build
import android.icu.text.BreakIterator

class JustAKeyImeService : InputMethodService(), KeyboardView.KeyboardActionListener {

    private var keyboardView: KeyboardView? = null

    override fun onCreate() {
        super.onCreate()
        // Match the keyboard surface while leaving the system-owned navigation bar visible.
        window?.window?.navigationBarColor = Color.rgb(233, 237, 243)
        if (Build.VERSION.SDK_INT >= 29) {
            window?.window?.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= 28) {
            window?.window?.navigationBarDividerColor = Color.rgb(233, 237, 243)
        }
    }

    override fun onCreateInputView(): View {
        return KeyboardView(this).also { view ->
            keyboardView = view
            view.actionListener = this
            view.setEditorInfo(currentInputEditorInfo)
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        keyboardView?.setEditorInfo(attribute)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboardView?.setEditorInfo(info)
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        keyboardView?.setLanguageFromLocale(newSubtype.locale)
    }

    override fun onFinishInput() {
        super.onFinishInput()
        keyboardView?.setEditorInfo(null)
    }

    override fun onText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    override fun onBackspace() {
        val connection: InputConnection = currentInputConnection ?: return
        val selected = connection.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            connection.commitText("", 1)
            return
        }

        val before = connection.getTextBeforeCursor(64, 0)?.toString()
        if (before.isNullOrEmpty()) {
            connection.deleteSurroundingTextInCodePoints(1, 0)
            return
        }

        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val boundary = iterator.preceding(before.length)
        if (boundary != BreakIterator.DONE && boundary < before.length) {
            connection.deleteSurroundingText(before.length - boundary, 0)
        } else {
            connection.deleteSurroundingTextInCodePoints(1, 0)
        }
    }

    override fun onEnter() {
        val connection = currentInputConnection ?: return
        val info = currentInputEditorInfo ?: return
        val inputType = info.inputType
        val isMultiline = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION

        if (action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            connection.performEditorAction(action)
        } else if (isMultiline) {
            connection.commitText("\n", 1)
        }
    }

    override fun onShiftChanged(shifted: Boolean) = Unit

    override fun onLanguageChanged(language: KeyboardLanguage) {
        // Language selection is kept inside the keyboard until the matching
        // Android subtype is explicitly selected by the user.
    }

    override fun onMoveCursor(direction: Int, steps: Int) {
        val connection = currentInputConnection ?: return
        repeat(steps.coerceIn(1, 20)) {
            val keyCode = if (direction > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }
}
