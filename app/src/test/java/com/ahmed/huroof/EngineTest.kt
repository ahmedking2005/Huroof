package com.ahmed.huroof

import com.ahmed.huroof.engine.BigramModel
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
        assertEquals(KeyboardThemeId.GLASS, KeyboardSettings.DEFAULT.theme)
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
