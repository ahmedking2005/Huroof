package com.ahmed.huroof.engine

/**
 * User-defined text expansions: typing a trigger + space replaces it with the
 * expansion. Pure Kotlin; storage lives in the Android layer.
 */
class ShortcutExpander(shortcuts: Map<String, String>) {
    private val map = LinkedHashMap(shortcuts)

    /** Returns the expansion for [trigger], or null. Empty expansions never fire. */
    fun expand(trigger: String): String? {
        val v = map[trigger.trim()] ?: return null
        return v.ifBlank { null }
    }

    fun triggers(): Set<String> = map.keys

    companion object {
        /** Presets created on first run. "@@" is an intentionally empty email placeholder the user fills in. */
        fun presets(): LinkedHashMap<String, String> = linkedMapOf(
            "@@" to "",
            "سلام" to "السلام عليكم ورحمة الله وبركاته",
            "صباح" to "صباح الخير 🌸"
        )

        /** Encoding for SharedPreferences storage: trigger \u0001 expansion, entries joined by \u0002. */
        fun encode(map: Map<String, String>): String =
            map.entries.joinToString("\u0002") { "${it.key}\u0001${it.value}" }

        fun decode(data: String?): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            if (data.isNullOrBlank()) return out
            for (entry in data.split("\u0002")) {
                val parts = entry.split("\u0001", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) out[parts[0]] = parts[1]
            }
            return out
        }
    }
}
