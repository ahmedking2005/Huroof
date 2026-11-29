package com.ahmed.huroof.engine

/**
 * Simple on-device bigram model: learns which word follows which, purely locally.
 * Pure Kotlin; the Android layer serializes it into SharedPreferences.
 * Nothing here ever leaves the device (the app has no INTERNET permission).
 */
class BigramModel {
    private val counts = LinkedHashMap<String, LinkedHashMap<String, Int>>()

    fun learn(previous: String, next: String) {
        if (previous.isBlank() || next.isBlank()) return
        val inner = counts.getOrPut(previous) { LinkedHashMap() }
        inner[next] = (inner[next] ?: 0) + 1
    }

    /** Most likely next words after [previous], by learned frequency. */
    fun predict(previous: String, limit: Int = 3): List<String> {
        val inner = counts[previous] ?: return emptyList()
        return inner.entries.sortedByDescending { it.value }.take(limit).map { it.key }
    }

    fun serialize(): String {
        val sb = StringBuilder()
        for ((prev, inner) in counts) for ((next, c) in inner) {
            sb.append(prev).append('\t').append(next).append('\t').append(c).append('\n')
        }
        return sb.toString()
    }

    companion object {
        fun deserialize(data: String?): BigramModel {
            val model = BigramModel()
            if (data.isNullOrBlank()) return model
            for (line in data.split('\n')) {
                val parts = line.split('\t')
                if (parts.size != 3) continue
                val c = parts[2].toIntOrNull() ?: continue
                val inner = model.counts.getOrPut(parts[0]) { LinkedHashMap() }
                inner[parts[1]] = c
            }
            return model
        }
    }
}
