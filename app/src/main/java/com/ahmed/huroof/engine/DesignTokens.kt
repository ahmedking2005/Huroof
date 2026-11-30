package com.ahmed.huroof.engine

/**
 * Structural design tokens per theme — geometry, NOT colours (colours live in
 * the view layer's Palette). Separating style from colour follows HeliBoard's
 * architecture lesson; making the tokens a pure data class keeps them unit
 * testable. See DESIGN-RESEARCH.md for the research behind every value.
 *
 * GLASS (DEFAULT — Ahmed's standing order for all his apps, 2026-11-30:
 * iPhone-style glass like Shaghal as the main look): v1.1.0 ELEVATES the
 * v1.0.0 glass with the researched geometry — a floating glass sheet (8dp
 * side margins, 24dp panel radius), glass capsule keys (12dp radius — modern
 * but NOT pill-shaped; Gboard's 2025 pill experiment was reverted by users),
 * real gaps (3/4dp instead of 2/3), a 2dp bottom shadow edge for layered
 * depth, a hairline glass edge (1dp translucent border) and a 16dp popup.
 *
 * TONAL (optional alternative): the same researched geometry in opaque
 * Material tonal surfaces. The flat themes keep their original geometry.
 */
data class DesignTokens(
    val keyRadiusDp: Int,
    val borderWidthDp: Int,
    val gapHDp: Int,
    val gapVDp: Int,
    val shadowDepthDp: Int,
    val panelRadiusDp: Int,
    val panelMarginHDp: Int,
    val panelMarginBottomDp: Int,
    val panelMarginTopDp: Int,
    val popupRadiusDp: Int
) {
    companion object {
        fun of(theme: KeyboardThemeId): DesignTokens = when (theme) {
            KeyboardThemeId.TONAL -> DesignTokens(
                keyRadiusDp = 12, borderWidthDp = 0,
                gapHDp = 3, gapVDp = 4, shadowDepthDp = 2,
                panelRadiusDp = 24, panelMarginHDp = 8,
                panelMarginBottomDp = 8, panelMarginTopDp = 6,
                popupRadiusDp = 16
            )
            KeyboardThemeId.GLASS -> DesignTokens(
                keyRadiusDp = 12, borderWidthDp = 1,
                gapHDp = 3, gapVDp = 4, shadowDepthDp = 2,
                panelRadiusDp = 24, panelMarginHDp = 8,
                panelMarginBottomDp = 8, panelMarginTopDp = 6,
                popupRadiusDp = 16
            )
            KeyboardThemeId.LIGHT, KeyboardThemeId.DARK, KeyboardThemeId.BLACK -> DesignTokens(
                keyRadiusDp = 10, borderWidthDp = 1,
                gapHDp = 2, gapVDp = 3, shadowDepthDp = 0,
                panelRadiusDp = 0, panelMarginHDp = 0,
                panelMarginBottomDp = 0, panelMarginTopDp = 0,
                popupRadiusDp = 8
            )
        }
    }
}
