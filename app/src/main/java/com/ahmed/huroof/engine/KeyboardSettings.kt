package com.ahmed.huroof.engine

enum class KeyboardThemeId { GLASS, TONAL, LIGHT, DARK, BLACK }

/**
 * Keyboard preferences. GLASS — iPhone-style glass, elevated in v1.1.0 with
 * the geometry the design research proved out (floating glass sheet, capsule
 * keys, real gaps, layered depth; see DESIGN-RESEARCH.md) — is the
 * default/main look, per Ahmed's standing order for ALL his apps
 * (2026-11-30: every app iPhone-style glassy like Shaghal, structural glass
 * as the default, never a token-only restyle). TONAL (opaque Material
 * tonal-depth) ships as an optional alternative; LIGHT, DARK and BLACK
 * remain available too.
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
