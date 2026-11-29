package com.ahmed.huroof.engine

enum class KeyboardThemeId { GLASS, LIGHT, DARK, BLACK }

/**
 * Keyboard preferences. GLASS (iPhone-style frosted glass) is the default/main
 * look on first run — per Ahmed's refinement (2026-11-29); the other themes
 * remain available in settings.
 */
data class KeyboardSettings(
    val theme: KeyboardThemeId = KeyboardThemeId.GLASS,
    val keyHeightDp: Int = DEFAULT_KEY_HEIGHT_DP,
    val vibration: Boolean = true,
    val sound: Boolean = false,
    val numberRow: Boolean = false,
    val roundedKeys: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true
) {
    /** Clamps values into safe ranges (used after loading persisted values). */
    fun sanitized(): KeyboardSettings =
        copy(keyHeightDp = keyHeightDp.coerceIn(MIN_KEY_HEIGHT_DP, MAX_KEY_HEIGHT_DP))

    companion object {
        const val DEFAULT_KEY_HEIGHT_DP = 56
        const val MIN_KEY_HEIGHT_DP = 44
        const val MAX_KEY_HEIGHT_DP = 74
        val DEFAULT = KeyboardSettings()
    }
}
