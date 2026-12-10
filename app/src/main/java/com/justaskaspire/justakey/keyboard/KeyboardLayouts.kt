package com.justaskaspire.justakey.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo

enum class KeyboardLanguage(val label: String, val locale: String) {
    ENGLISH("English", "en_US"),
    RUSSIAN("Русский", "ru_RU"),
    TAJIK("Тоҷикӣ", "tg_TJ"),
    UZBEK_LATIN("O‘zbek", "uz_Latn_UZ"),
    UZBEK_CYRILLIC("Ўзбек", "uz_Cyrl_UZ");

    fun next(): KeyboardLanguage = values()[(ordinal + 1) % values().size]

    companion object {
        fun fromLocale(locale: String?): KeyboardLanguage? {
            val value = locale.orEmpty().replace('-', '_').lowercase()
            return when {
                value.startsWith("ru") -> RUSSIAN
                value.startsWith("tg") -> TAJIK
                value.contains("cyrl") -> UZBEK_CYRILLIC
                value.startsWith("uz") -> UZBEK_LATIN
                value.startsWith("en") -> ENGLISH
                else -> null
            }
        }
    }
}

enum class KeyAction {
    CHARACTER, SHIFT, BACKSPACE, ENTER, LANGUAGE, MODE, SYMBOLS, SPACE
}

data class KeyboardKey(
    val label: String,
    val output: String = label,
    val action: KeyAction = KeyAction.CHARACTER,
    val weight: Float = 1f,
    val alternatives: List<String> = emptyList(),
    val hint: String? = null
)

enum class EditorKeyboardMode { TEXT, EMAIL, URL, NUMBER, PHONE, DECIMAL }

object KeyboardLayouts {
    fun rows(
        language: KeyboardLanguage,
        shifted: Boolean,
        symbolPage: Int,
        mode: EditorKeyboardMode,
        multiline: Boolean
    ): List<List<KeyboardKey>> {
        if (mode == EditorKeyboardMode.NUMBER || mode == EditorKeyboardMode.DECIMAL) {
            val decimal = mode == EditorKeyboardMode.DECIMAL
            val bottom = if (decimal) {
                listOf(
                    key("-", "-", weight = 1f),
                    key("0", "0", weight = 1f),
                    key(".", ".", weight = 1f),
                    special("⌫", KeyAction.BACKSPACE, 1f),
                    special("↵", KeyAction.ENTER, 1f)
                )
            } else {
                listOf(
                    key("−", "−", weight = 1.2f),
                    key("0", "0", weight = 1.2f),
                    special("⌫", KeyAction.BACKSPACE, 1.2f),
                    special("↵", KeyAction.ENTER, 1.2f)
                )
            }
            return listOf(row("1 2 3"), row("4 5 6"), row("7 8 9"), bottom)
        }
        if (mode == EditorKeyboardMode.PHONE) {
            return listOf(
                row("1 2 3"), row("4 5 6"), row("7 8 9"),
                listOf(key("*"), key("0"), key("#"), special("⌫", KeyAction.BACKSPACE))
            )
        }
        if (symbolPage > 0) return symbolRows(symbolPage, multiline)

        val letters = letterRows(language)
        val first = letters[0].map { characterKey(it, shifted, language) }
        val second = letters[1].map { characterKey(it, shifted, language) }
        val thirdLetters = letters[2].map { characterKey(it, shifted, language) }
        val third = listOf(special("⇧", KeyAction.SHIFT, 1.45f)) +
            thirdLetters + listOf(special("⌫", KeyAction.BACKSPACE, 1.45f))

        val bottom = when (mode) {
            EditorKeyboardMode.EMAIL -> listOf(
                special("?123", KeyAction.MODE, 1.45f),
                key("@", "@", weight = 1f),
                special("🌐", KeyAction.LANGUAGE, 1f),
                special("space", KeyAction.SPACE, 4.1f),
                key(".", ".", weight = 1f),
                special(if (multiline) "↵" else "✓", KeyAction.ENTER, 1.45f)
            )
            EditorKeyboardMode.URL -> listOf(
                special("?123", KeyAction.MODE, 1.35f),
                key("/", "/", weight = 0.9f),
                special("🌐", KeyAction.LANGUAGE, 0.9f),
                special("space", KeyAction.SPACE, 3.9f),
                key(".", ".", weight = 0.9f),
                special(if (multiline) "↵" else "Go", KeyAction.ENTER, 1.5f)
            )
            else -> listOf(
                special("?123", KeyAction.MODE, 1.45f),
                key(",", ",", weight = 0.85f),
                special("🌐", KeyAction.LANGUAGE, 0.85f),
                special("space", KeyAction.SPACE, 4.6f),
                key(".", ".", weight = 0.85f),
                special(if (multiline) "↵" else "↵", KeyAction.ENTER, 1.45f)
            )
        }
        val numberRow = row("1 2 3 4 5 6 7 8 9 0")
        return listOf(numberRow, first, second, third, bottom)
    }

    private fun symbolRows(page: Int, multiline: Boolean): List<List<KeyboardKey>> {
        val rows = if (page == 1) {
            listOf("1 2 3 4 5 6 7 8 9 0", "@ # $ % & - + ( ) /", "* \" ' : ; ! ? ⌫")
        } else {
            listOf("~ ` | • √ π ÷ × ¶ ∆", "£ € ¥ ^ ° = { } \\", "< > [ ] _ © ® ™ ⌫")
        }
        val first = row(rows[0])
        val second = row(rows[1])
        val third = rows[2].split(" ").map {
            if (it == "⌫") special("⌫", KeyAction.BACKSPACE, 1.4f) else key(it)
        }
        val bottom = listOf(
            special(if (page == 1) "=\\" else "?123", KeyAction.SYMBOLS, 1.4f),
            key(",", ",", weight = 0.9f),
            special("🌐", KeyAction.LANGUAGE, 0.9f),
            special("space", KeyAction.SPACE, 4.6f),
            key(".", ".", weight = 0.9f),
            special(if (multiline) "↵" else "↵", KeyAction.ENTER, 1.4f)
        )
        return listOf(first, second, third, bottom)
    }

    private fun letterRows(language: KeyboardLanguage): List<List<String>> = when (language) {
        KeyboardLanguage.ENGLISH -> listOf(
            "q w e r t y u i o p".split(" "),
            "a s d f g h j k l".split(" "),
            "z x c v b n m".split(" ")
        )
        KeyboardLanguage.RUSSIAN -> listOf(
            "й ц у к е н г ш щ з х".split(" "),
            "ф ы в а п р о л д ж э".split(" "),
            "я ч с м и т ь б ю".split(" ")
        )
        KeyboardLanguage.TAJIK -> listOf(
            "й қ у к е н г ш ҳ з х".split(" "),
            "ф ӣ в а п р о л д ҷ э".split(" "),
            "я ч с м и т ь б ю ғ ӯ".split(" ")
        )
        KeyboardLanguage.UZBEK_LATIN -> listOf(
            "q w e r t y u i o p".split(" "),
            "a s d f g h j k l".split(" "),
            "z x c v b n m".split(" ")
        )
        KeyboardLanguage.UZBEK_CYRILLIC -> listOf(
            "й ц у к е н г ш ў з х".split(" "),
            "ф ы в а п р о л д ж э".split(" "),
            "я ч с м и т ь б ю қ ғ".split(" ")
        )
    }

    private fun characterKey(value: String, shifted: Boolean, language: KeyboardLanguage): KeyboardKey {
        val output = if (shifted) value.uppercase() else value
        val alternatives = when (value.lowercase()) {
            "a" -> listOf("á", "à", "â", "ä", "ã", "å")
            "e" -> listOf("é", "è", "ê", "ë")
            "i" -> listOf("í", "ì", "î", "ï")
            "o" -> listOf("oʻ", "ó", "ò", "ô", "ö", "õ")
            "u" -> listOf("ú", "ù", "û", "ü")
            "s" -> listOf("ß", "š")
            "c" -> listOf("ç", "č")
            "n" -> listOf("ñ", "ń")
            "g" -> listOf("gʻ", "ğ", "ġ")
            else -> emptyList()
        }.map { if (shifted) it.uppercase() else it }
        val hint = if (language == KeyboardLanguage.ENGLISH || language == KeyboardLanguage.UZBEK_LATIN) {
            mapOf(
                "q" to "%", "w" to "\\", "e" to "|", "r" to "=", "t" to "[",
                "y" to "]", "u" to "<", "i" to ">", "o" to "{", "p" to "}",
                "a" to "@", "s" to "#", "d" to "$", "f" to "-", "g" to "&",
                "h" to "_", "j" to "+", "k" to "(", "l" to ")",
                "z" to "*", "x" to "\"", "c" to "'", "v" to ":", "b" to ";",
                "n" to "!", "m" to "?"
            )[value.lowercase()]
        } else null
        return key(output, output, alternatives = alternatives, hint = hint)
    }

    private fun row(value: String): List<KeyboardKey> = value.split(" ").map { key(it) }
    private fun key(
        label: String,
        output: String = label,
        weight: Float = 1f,
        alternatives: List<String> = emptyList(),
        hint: String? = null
    ) = KeyboardKey(label, output, KeyAction.CHARACTER, weight, alternatives, hint)

    private fun special(label: String, action: KeyAction, weight: Float = 1f) =
        KeyboardKey(label, "", action, weight)
}
