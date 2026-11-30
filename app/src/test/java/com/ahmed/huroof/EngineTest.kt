package com.ahmed.huroof

import com.ahmed.huroof.engine.BigramModel
import com.ahmed.huroof.engine.DesignTokens
import com.ahmed.huroof.engine.KeyboardSettings
import com.ahmed.huroof.engine.KeyboardThemeId
import com.ahmed.huroof.engine.Lang
import com.ahmed.huroof.engine.ShortcutExpander
import com.ahmed.huroof.engine.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {
    private val engine = SuggestionEngine()

    @Test fun englishCompletion() {
        val out = engine.completions("th", Lang.EN)
        assertTrue(out.isNotEmpty())
        assertTrue(out.any { it.startsWith("th") })
    }

    @Test fun arabicCompletion() {
        val out = engine.completions("الخ", Lang.AR)
        assertTrue(out.contains("الخير"))
    }

    @Test fun emptyPrefixGivesNothing() {
        assertTrue(engine.completions("", Lang.EN).isEmpty())
        assertTrue(engine.completions("", Lang.AR).isEmpty())
    }

    @Test fun autocorrectTypoTable() {
        assertEquals("the", engine.autocorrect("teh", Lang.EN))
        assertEquals("لكن", engine.autocorrect("لاكن", Lang.AR))
    }

    @Test fun autocorrectTransposition() {
        assertEquals("the", engine.autocorrect("hte", Lang.EN))
    }

    @Test fun autocorrectEditDistanceOne() {
        assertEquals("hello", engine.autocorrect("helo", Lang.EN))
    }

    @Test fun autocorrectNeverTouchesKnownWords() {
        assertNull(engine.autocorrect("the", Lang.EN))
        assertNull(engine.autocorrect("الخير", Lang.AR))
    }

    @Test fun autocorrectRejectsShortAndWildWords() {
        assertNull(engine.autocorrect("ab", Lang.EN))
        assertNull(engine.autocorrect("zzzzqq", Lang.EN))
    }

    @Test fun editDistanceBasics() {
        assertEquals(0, SuggestionEngine.editDistance("abc", "abc"))
        assertEquals(1, SuggestionEngine.editDistance("abc", "abd"))
        assertEquals(3, SuggestionEngine.editDistance("abc", "xyz", max = 3))
    }
}

class BigramModelTest {
    @Test fun learnsAndPredictsByFrequency() {
        val m = BigramModel()
        m.learn("صباح", "الخير"); m.learn("صباح", "الخير"); m.learn("صباح", "النور")
        assertEquals(listOf("الخير", "النور"), m.predict("صباح"))
    }

    @Test fun unknownPreviousPredictsNothing() {
        assertTrue(BigramModel().predict("nothing").isEmpty())
    }

    @Test fun blankPairsIgnored() {
        val m = BigramModel(); m.learn("", "x"); m.learn("x", "")
        assertTrue(m.predict("x").isEmpty())
    }

    @Test fun serializeRoundTrip() {
        val m = BigramModel()
        m.learn("good", "morning"); m.learn("good", "morning"); m.learn("good", "night")
        val restored = BigramModel.deserialize(m.serialize())
        assertEquals(listOf("morning", "night"), restored.predict("good"))
    }
}

class ShortcutExpanderTest {
    @Test fun expandsKnownTrigger() {
        val e = ShortcutExpander(mapOf("سلام" to "السلام عليكم"))
        assertEquals("السلام عليكم", e.expand("سلام"))
    }

    @Test fun unknownTriggerIsNull() {
        assertNull(ShortcutExpander(mapOf("a" to "b")).expand("zzz"))
    }

    @Test fun emptyExpansionNeverFires() {
        // The "@@" email preset ships empty on purpose.
        assertNull(ShortcutExpander(ShortcutExpander.presets()).expand("@@"))
    }

    @Test fun presetsContainGreetings() {
        val p = ShortcutExpander.presets()
        assertEquals("السلام عليكم ورحمة الله وبركاته", p["سلام"])
        assertTrue(p.containsKey("صباح"))
    }

    @Test fun encodeDecodeRoundTrip() {
        val map = linkedMapOf("@@" to "a@b.com", "سلام" to "السلام عليكم")
        assertEquals(map, ShortcutExpander.decode(ShortcutExpander.encode(map)))
    }
}

class KeyboardSettingsTest {
    @Test fun glassIsTheDefaultTheme() {
        // Ahmed's standing order for ALL his apps (2026-11-30): iPhone-style
        // glass like Shaghal is the default/main look. v1.1.0 keeps GLASS as
        // the default and elevates it (see DESIGN-RESEARCH.md) — an interim
        // draft that made the opaque TONAL theme the default was corrected
        // by that order before release and never shipped.
        assertEquals(KeyboardThemeId.GLASS, KeyboardSettings.DEFAULT.theme)
    }

    @Test fun allThemesExistAndAreSelectable() {
        // PrefsStore persists the enum name; every shipped value must keep
        // resolving so stored choices never fall back unexpectedly.
        for (name in listOf("GLASS", "TONAL", "LIGHT", "DARK", "BLACK")) {
            assertEquals(name, KeyboardThemeId.valueOf(name).name)
        }
    }

    @Test fun defaultsAreSane() {
        val d = KeyboardSettings.DEFAULT
        assertTrue(d.vibration); assertTrue(d.roundedKeys)
        assertTrue(d.suggestionsEnabled); assertTrue(d.autocorrectEnabled)
    }

    @Test fun keyHeightIsClamped() {
        assertEquals(KeyboardSettings.MAX_KEY_HEIGHT_DP,
            KeyboardSettings(keyHeightDp = 500).sanitized().keyHeightDp)
        assertEquals(KeyboardSettings.MIN_KEY_HEIGHT_DP,
            KeyboardSettings(keyHeightDp = 1).sanitized().keyHeightDp)
    }
}

class DesignTokensTest {
    @Test fun tonalIsBorderlessWithRealGaps() {
        val t = DesignTokens.of(KeyboardThemeId.TONAL)
        assertEquals(0, t.borderWidthDp)
        assertEquals(3, t.gapHDp)
        assertEquals(4, t.gapVDp)
    }

    @Test fun tonalRadiusIsModernButNotPill() {
        // Gboard's 2025 pill experiment was reverted by users; 12dp is the
        // researched ceiling — well below half a key height (~28dp = pill).
        assertEquals(12, DesignTokens.of(KeyboardThemeId.TONAL).keyRadiusDp)
    }

    @Test fun tonalIsAFloatingSheetWithDepth() {
        val t = DesignTokens.of(KeyboardThemeId.TONAL)
        assertEquals(24, t.panelRadiusDp)
        assertTrue(t.panelMarginHDp > 0)
        assertTrue(t.panelMarginBottomDp > 0)
        assertEquals(2, t.shadowDepthDp)
        assertEquals(16, t.popupRadiusDp)
    }

    @Test fun glassHasTheElevatedV110Geometry() {
        // v1.1.0 elevates the DEFAULT glass with the researched geometry:
        // floating glass sheet, capsule keys, real gaps, layered depth —
        // while keeping its 1dp glass edge highlight (border).
        val g = DesignTokens.of(KeyboardThemeId.GLASS)
        assertEquals(12, g.keyRadiusDp)
        assertEquals(1, g.borderWidthDp)
        assertEquals(24, g.panelRadiusDp)
        assertEquals(3, g.gapHDp)
        assertEquals(4, g.gapVDp)
        assertEquals(2, g.shadowDepthDp)
        assertEquals(16, g.popupRadiusDp)
    }

    @Test fun everyThemeHasTokens() {
        for (id in KeyboardThemeId.values()) {
            val t = DesignTokens.of(id)
            assertTrue(t.keyRadiusDp > 0)
            assertTrue(t.gapHDp >= 0)
        }
    }
}
