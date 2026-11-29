package com.ahmed.huroof.engine

enum class Lang { AR, EN }

/**
 * Offline, dictionary-based completion + conservative autocorrect.
 * Pure Kotlin (no Android imports) so it is fully unit-testable.
 * Word lists are frequency-ranked: earlier = more frequent.
 */
class SuggestionEngine(
    private val arWords: List<String> = DictionaryData.ARABIC_WORDS,
    private val enWords: List<String> = DictionaryData.ENGLISH_WORDS
) {
    private fun words(lang: Lang) = if (lang == Lang.AR) arWords else enWords
    private fun wordSet(lang: Lang) = words(lang).toSet()

    fun isKnown(word: String, lang: Lang): Boolean =
        wordSet(lang).contains(normalize(word, lang))

    /** Completions for the word currently being typed, most frequent first. */
    fun completions(prefix: String, lang: Lang, limit: Int = 3): List<String> {
        val p = normalize(prefix, lang)
        if (p.isEmpty()) return emptyList()
        val exact = if (isKnown(p, lang)) listOf(prefix) else emptyList()
        val rest = words(lang).filter { normalize(it, lang).startsWith(p) && normalize(it, lang) != p }
        return (exact + rest).take(limit)
    }

    /**
     * Conservative autocorrect: returns a correction only when the typed word is
     * unknown AND a very close known word exists (typo table, transposition, or
     * edit distance 1). Otherwise returns null — never guesses wildly.
     */
    fun autocorrect(word: String, lang: Lang): String? {
        val w = normalize(word, lang)
        if (w.length < 3 || isKnown(w, lang)) return null
        TYPO_FIXES[lang]?.get(w)?.let { return it }
        // Adjacent transposition (e.g. "teh" -> "the")
        for (i in 0 until w.length - 1) {
            val swapped = w.substring(0, i) + w[i + 1] + w[i] + w.substring(i + 2)
            if (isKnown(swapped, lang)) return swapped
        }
        // Edit distance 1, best frequency wins (list is frequency-ordered)
        return words(lang).firstOrNull { editDistance(w, normalize(it, lang), max = 1) == 1 }
    }

    companion object {
        fun normalize(word: String, lang: Lang): String {
            var w = word.trim()
            if (lang == Lang.EN) w = w.lowercase()
            if (lang == Lang.AR) {
                // Unify alef forms & strip tatweel for matching; keep ة/ه and ي/ى distinct.
                w = w.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                    .replace("ـ", "")
            }
            return w
        }

        /** Levenshtein distance with early exit above [max]; returns max+1 when exceeded. */
        fun editDistance(a: String, b: String, max: Int = 2): Int {
            if (kotlin.math.abs(a.length - b.length) > max) return max + 1
            var prev = IntArray(b.length + 1) { it }
            var curr = IntArray(b.length + 1)
            for (i in 1..a.length) {
                curr[0] = i
                var rowMin = curr[0]
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
                    rowMin = minOf(rowMin, curr[j])
                }
                if (rowMin > max) return max + 1
                val t = prev; prev = curr; curr = t
            }
            return prev[b.length]
        }

        private val TYPO_FIXES: Map<Lang, Map<String, String>> = mapOf(
            Lang.EN to mapOf(
                "teh" to "the", "adress" to "address", "recieve" to "receive",
                "seperate" to "separate", "occured" to "occurred", "definately" to "definitely",
                "goverment" to "government", "untill" to "until", "wich" to "which",
                "thier" to "their", "freind" to "friend", "beleive" to "believe"
            ),
            Lang.AR to mapOf(
                "لاكن" to "لكن", "هاذا" to "هذا", "هاذه" to "هذه",
                "انشاء" to "إنشاء", "الى" to "إلى", "اولا" to "أولاً",
                "مساءا" to "مساءً", "جزاك" to "جزاك"
            )
        )
    }
}
