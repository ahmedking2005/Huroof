package com.ahmed.huroof.engine

/** Key kinds used by the IME view. Pure Kotlin so layouts are unit-testable. */
enum class KeyType { TEXT, SHIFT, DELETE, SPACE, ENTER, SYMBOLS, MORE_SYMBOLS, LETTERS, LANGUAGE, EMOJI_COMMA, PERIOD }

data class KeyDef(
    val label: String,
    val output: String = label,
    val type: KeyType = KeyType.TEXT,
    /** Small superscript hint shown in the key corner (a digit), committed on long-press. */
    val hint: String? = null,
    /** Extra characters offered in the long-press popup. */
    val longPress: List<String> = emptyList(),
    val weight: Float = 1f,
    /** Special keys (shift/delete/enter/symbols…) get the tinted-glass accent. */
    val special: Boolean = false
)

/**
 * LOCKED LAYOUT SPEC (Ahmed, 2026-11-29, from screenshots of his current Gboard).
 * Rows are defined in VISUAL left-to-right order exactly as seen on screen.
 * Do not reorder, do not drop ؤ/ء/ى/ة/ذ/ظ. Guarded by LayoutTest.
 */
object KeyLayouts {

    // ---- Arabic ----
    val ARABIC_ROW_1: List<KeyDef> = listOf(
        KeyDef("ض", hint = "١"), KeyDef("ص", hint = "٢"), KeyDef("ث", hint = "٣"),
        KeyDef("ق", hint = "٤"), KeyDef("ف", hint = "٥"), KeyDef("غ", hint = "٦"),
        KeyDef("ع", hint = "٧", longPress = listOf("ء")),
        KeyDef("ه", hint = "٨", longPress = listOf("ة")),
        KeyDef("خ", hint = "٩"), KeyDef("ح"), KeyDef("ج")
    )

    val ARABIC_ROW_2: List<KeyDef> = listOf(
        KeyDef("ش"), KeyDef("س"), KeyDef("ي", longPress = listOf("ى", "ئ")),
        KeyDef("ب"), KeyDef("ل"),
        KeyDef("ا", longPress = listOf("أ", "إ", "آ")),
        KeyDef("ت", longPress = listOf("ة")), KeyDef("ن"), KeyDef("م"),
        KeyDef("ك"), KeyDef("ط")
    )

    /** 10 letters; the delete key is appended at the trailing (right) edge by [arabicRows]. */
    val ARABIC_ROW_3_LETTERS: List<KeyDef> = listOf(
        KeyDef("ذ"), KeyDef("ء"), KeyDef("ؤ"), KeyDef("ر"), KeyDef("ى"),
        KeyDef("ة"), KeyDef("و", longPress = listOf("ؤ")), KeyDef("ز"),
        KeyDef("ظ"), KeyDef("د")
    )

    val ARABIC_DIACRITICS: List<String> =
        listOf("ً", "ٌ", "ٍ", "َ", "ُ", "ِ", "ّ", "ْ", "ٰ", "ٱ")

    fun arabicRows(): List<List<KeyDef>> = listOf(
        ARABIC_ROW_1,
        ARABIC_ROW_2,
        ARABIC_ROW_3_LETTERS + KeyDef("⌫", type = KeyType.DELETE, special = true, weight = 1.2f),
        listOf(
            KeyDef("؟٣٢١", type = KeyType.SYMBOLS, special = true, weight = 1.5f),
            KeyDef("😊", output = "،", type = KeyType.EMOJI_COMMA, special = true,
                longPress = listOf("،")),
            KeyDef("🌐", type = KeyType.LANGUAGE, weight = 1f),
            KeyDef("العربية", type = KeyType.SPACE, weight = 4.2f),
            KeyDef(".", output = ".", type = KeyType.PERIOD, hint = "ً", special = true,
                longPress = ARABIC_DIACRITICS),
            KeyDef("⏎", type = KeyType.ENTER, special = true, weight = 1.5f)
        )
    )

    // ---- English ----
    val ENGLISH_ROW_1: List<KeyDef> = "QWERTYUIOP".mapIndexed { i, c ->
        KeyDef(c.toString(), hint = ((i + 1) % 10).toString())
    }
    val ENGLISH_ROW_2: List<KeyDef> = "ASDFGHJKL".map { KeyDef(it.toString()) }

    val ENGLISH_ROW_3_LETTERS: List<KeyDef> = "ZXCVBNM".map {
        KeyDef(it.toString(), longPress = when (it) {
            'C' -> listOf("Ç"); 'N' -> listOf("Ñ"); else -> emptyList()
        })
    }

    fun englishRows(shiftLabel: String = "⇧"): List<List<KeyDef>> = listOf(
        ENGLISH_ROW_1,
        ENGLISH_ROW_2,
        listOf(KeyDef(shiftLabel, type = KeyType.SHIFT, special = true, weight = 1.4f)) +
            ENGLISH_ROW_3_LETTERS +
            KeyDef("⌫", type = KeyType.DELETE, special = true, weight = 1.4f),
        listOf(
            KeyDef("?123", type = KeyType.SYMBOLS, special = true, weight = 1.5f),
            KeyDef("😊", output = ",", type = KeyType.EMOJI_COMMA, special = true,
                longPress = listOf(",")),
            KeyDef("🌐", type = KeyType.LANGUAGE, weight = 1f),
            KeyDef("English", type = KeyType.SPACE, weight = 4.2f),
            KeyDef(".", output = ".", type = KeyType.PERIOD, special = true),
            KeyDef("⏎", type = KeyType.ENTER, special = true, weight = 1.5f)
        )
    )

    // ---- Numbers & symbols (shared), two pages like his Gboard ----
    fun symbolRows(lettersLabel: String, page: Int = 1): List<List<KeyDef>> = if (page == 1) listOf(
        "1234567890".map { KeyDef(it.toString()) },
        listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/").map { KeyDef(it) },
        listOf(KeyDef("=\\<", type = KeyType.MORE_SYMBOLS, special = true, weight = 1.4f)) +
            listOf("*", "\"", "'", ":", ";", "!", "؟", "?", ",").map { KeyDef(it) } +
            KeyDef("⌫", type = KeyType.DELETE, special = true, weight = 1.4f),
        listOf(
            KeyDef(lettersLabel, type = KeyType.LETTERS, special = true, weight = 1.6f),
            KeyDef("،", output = "،"),
            KeyDef("🌐", type = KeyType.LANGUAGE, weight = 1f),
            KeyDef(" ", type = KeyType.SPACE, weight = 4.2f),
            KeyDef(".", output = ".", type = KeyType.PERIOD, special = true),
            KeyDef("⏎", type = KeyType.ENTER, special = true, weight = 1.5f)
        )
    ) else listOf(
        "1234567890".map { KeyDef(it.toString()) },
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeyDef(it) },
        listOf(KeyDef("123", type = KeyType.SYMBOLS, special = true, weight = 1.4f)) +
            listOf("£", "¢", "€", "¥", "°", "^", "_", "=", "{", "}").map { KeyDef(it) } +
            KeyDef("⌫", type = KeyType.DELETE, special = true, weight = 1.4f),
        listOf(
            KeyDef(lettersLabel, type = KeyType.LETTERS, special = true, weight = 1.6f),
            KeyDef("\\", output = "\\"),
            KeyDef("🌐", type = KeyType.LANGUAGE, weight = 1f),
            KeyDef(" ", type = KeyType.SPACE, weight = 4.2f),
            KeyDef(".", output = ".", type = KeyType.PERIOD, special = true),
            KeyDef("⏎", type = KeyType.ENTER, special = true, weight = 1.5f)
        )
    )

    val ARABIC_NUMBER_ROW: List<KeyDef> = "١٢٣٤٥٦٧٨٩٠".map { KeyDef(it.toString()) }
    val ENGLISH_NUMBER_ROW: List<KeyDef> = "1234567890".map { KeyDef(it.toString()) }
}
