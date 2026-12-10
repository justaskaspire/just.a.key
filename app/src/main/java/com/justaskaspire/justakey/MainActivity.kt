package com.justaskaspire.justakey

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val padding = (24 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(padding, padding, padding, padding)
        }

        val title = TextView(this).apply {
            text = "just.a.key"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Your keyboard. Your habits. Your intelligence.\n\nV0.1 — early development"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, padding / 2, 0, padding)
        }
        val enableButton = Button(this).apply {
            text = "Enable just.a.key"
            setOnClickListener {
                startActivity(Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        val chooseButton = Button(this).apply {
            text = "Choose keyboard"
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }

        layout.addView(title, matchWidth())
        layout.addView(subtitle, matchWidth())
        layout.addView(enableButton, matchWidth())
        layout.addView(chooseButton, matchWidth())
        setContentView(layout)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )
}
