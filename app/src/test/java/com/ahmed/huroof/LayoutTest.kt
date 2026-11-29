package com.ahmed.huroof

import com.ahmed.huroof.engine.KeyLayouts
import com.ahmed.huroof.engine.KeyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks Ahmed's exact letter arrangement (from his Gboard screenshots,
 * 2026-11-29). If anyone reorders a row, this test fails.
 * Sequences are VISUAL left-to-right as seen on screen.
 */
class LayoutTest {

    @Test
    fun arabicRow1Exact() {
        assertEquals(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
            KeyLayouts.ARABIC_ROW_1.map { it.label }
        )
    }

    @Test
    fun arabicRow1DigitHints() {
        assertEquals(
            listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩"),
            KeyLayouts.ARABIC_ROW_1.take(9).map { it.hint }
        )
    }

    @Test
    fun arabicRow2Exact() {
        assertEquals(
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
            KeyLayouts.ARABIC_ROW_2.map { it.label }
        )
    }

    @Test
    fun arabicRow3ExactWithDeleteAtTrailingEdge() {
        assertEquals(
            listOf("ذ", "ء", "ؤ", "ر", "ى", "ة", "و", "ز", "ظ", "د"),
            KeyLayouts.ARABIC_ROW_3_LETTERS.map { it.label }
        )
        val row3 = KeyLayouts.arabicRows()[2]
        assertEquals(KeyType.DELETE, row3.last().type)
        assertEquals(11, row3.size)
    }

    @Test
    fun arabicBottomRowShape() {
        val bottom = KeyLayouts.arabicRows()[3]
        assertEquals(KeyType.SYMBOLS, bottom[0].type)
        assertEquals("؟٣٢١", bottom[0].label)
        assertEquals(KeyType.EMOJI_COMMA, bottom[1].type)
        assertEquals("،", bottom[1].output)
        assertEquals(KeyType.LANGUAGE, bottom[2].type)
        assertEquals(KeyType.SPACE, bottom[3].type)
        assertEquals("العربية", bottom[3].label)
        assertEquals(KeyType.PERIOD, bottom[4].type)
        assertEquals("ً", bottom[4].hint)
        assertEquals(KeyType.ENTER, bottom[5].type)
    }

    @Test
    fun englishRowsExact() {
        assertEquals("QWERTYUIOP", KeyLayouts.ENGLISH_ROW_1.joinToString("") { it.label })
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            KeyLayouts.ENGLISH_ROW_1.map { it.hint }
        )
        assertEquals("ASDFGHJKL", KeyLayouts.ENGLISH_ROW_2.joinToString("") { it.label })
        assertEquals("ZXCVBNM", KeyLayouts.ENGLISH_ROW_3_LETTERS.joinToString("") { it.label })
        val rows = KeyLayouts.englishRows()
        assertEquals(KeyType.SHIFT, rows[2].first().type)
        assertEquals(KeyType.DELETE, rows[2].last().type)
        val bottom = rows[3]
        assertEquals("?123", bottom[0].label)
        assertEquals(KeyType.EMOJI_COMMA, bottom[1].type)
        assertEquals(",", bottom[1].output)
        assertEquals("English", bottom[3].label)
        assertEquals(KeyType.ENTER, bottom[5].type)
    }

    @Test
    fun arabicAlphabetComplete() {
        val all = (KeyLayouts.ARABIC_ROW_1 + KeyLayouts.ARABIC_ROW_2 +
            KeyLayouts.ARABIC_ROW_3_LETTERS).map { it.label }.toSet()
        // Every letter of his keyboard must be present, incl. ؤ ء ى ة ذ ظ
        for (ch in listOf("ؤ", "ء", "ى", "ة", "ذ", "ظ", "ض", "ط", "ج", "ح", "خ")) {
            assertTrue("missing $ch", ch in all)
        }
        assertEquals(32, all.size) // 11 + 11 + 10 distinct keys
    }
}
