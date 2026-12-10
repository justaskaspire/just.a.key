package com.justaskaspire.justakey.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

class JustAKeyImeService : InputMethodService(), KeyboardView.KeyboardActionListener {

    override fun onCreateInputView(): View {
        return KeyboardView(this).apply {
            actionListener = this@JustAKeyImeService
        }
    }

    override fun onText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    override fun onBackspace() {
        val connection: InputConnection = currentInputConnection ?: return
        val selected = connection.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            connection.commitText("", 1)
        } else {
            connection.deleteSurroundingText(1, 0)
        }
    }

    override fun onEnter() {
        currentInputConnection?.let { connection ->
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                ?: EditorInfo.IME_ACTION_NONE

            if (action != EditorInfo.IME_ACTION_NONE &&
                action != EditorInfo.IME_ACTION_UNSPECIFIED
            ) {
                connection.performEditorAction(action)
            } else {
                connection.commitText("\n", 1)
            }
        }
    }

    override fun onShiftChanged(shifted: Boolean) = Unit

    override fun onSwitchLanguage() {
        switchToNextInputMethod(false)
    }
}
