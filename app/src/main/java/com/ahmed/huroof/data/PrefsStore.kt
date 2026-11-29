package com.ahmed.huroof.data

import android.content.Context
import android.content.SharedPreferences
import com.ahmed.huroof.engine.KeyboardSettings
import com.ahmed.huroof.engine.KeyboardThemeId
import com.ahmed.huroof.engine.ShortcutExpander

/**
 * All persistence is local SharedPreferences — nothing leaves the device.
 * Stores: settings, bigram model (serialized), shortcuts, clipboard clips,
 * pinned clips and recent emojis.
 */
class PrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("huroof_prefs", Context.MODE_PRIVATE)

    // ---- Settings ----
    fun loadSettings(): KeyboardSettings = KeyboardSettings(
        theme = runCatching {
            KeyboardThemeId.valueOf(prefs.getString("theme", KeyboardThemeId.GLASS.name)!!)
        }.getOrDefault(KeyboardThemeId.GLASS),
        keyHeightDp = prefs.getInt("key_height", KeyboardSettings.DEFAULT_KEY_HEIGHT_DP),
        vibration = prefs.getBoolean("vibration", true),
        sound = prefs.getBoolean("sound", false),
        numberRow = prefs.getBoolean("number_row", false),
        roundedKeys = prefs.getBoolean("rounded_keys", true),
        suggestionsEnabled = prefs.getBoolean("suggestions", true),
        autocorrectEnabled = prefs.getBoolean("autocorrect", true)
    ).sanitized()

    fun saveSettings(s: KeyboardSettings) {
        prefs.edit()
            .putString("theme", s.theme.name)
            .putInt("key_height", s.keyHeightDp)
            .putBoolean("vibration", s.vibration)
            .putBoolean("sound", s.sound)
            .putBoolean("number_row", s.numberRow)
            .putBoolean("rounded_keys", s.roundedKeys)
            .putBoolean("suggestions", s.suggestionsEnabled)
            .putBoolean("autocorrect", s.autocorrectEnabled)
            .apply()
    }

    // ---- Bigram learning (on-device only) ----
    fun loadBigrams(): String? = prefs.getString("bigrams", null)
    fun saveBigrams(data: String) = prefs.edit().putString("bigrams", data).apply()

    // ---- Shortcuts ----
    fun loadShortcuts(): LinkedHashMap<String, String> {
        if (!prefs.contains("shortcuts")) {
            val presets = ShortcutExpander.presets()
            saveShortcuts(presets)
            return presets
        }
        return ShortcutExpander.decode(prefs.getString("shortcuts", ""))
    }

    fun saveShortcuts(map: Map<String, String>) =
        prefs.edit().putString("shortcuts", ShortcutExpander.encode(map)).apply()

    // ---- Clipboard clips ----
    fun loadClips(): MutableList<String> {
        val raw = prefs.getString("clips", "") ?: ""
        return if (raw.isBlank()) mutableListOf()
        else raw.split("\u0002").filter { it.isNotBlank() }.toMutableList()
    }

    fun saveClips(clips: List<String>) =
        prefs.edit().putString("clips", clips.joinToString("\u0002")).apply()

    fun loadPinnedClips(): MutableSet<String> =
        (prefs.getStringSet("clips_pinned", emptySet()) ?: emptySet()).toMutableSet()

    fun savePinnedClips(pinned: Set<String>) =
        prefs.edit().putStringSet("clips_pinned", pinned).apply()

    // ---- Recent emojis ----
    fun loadRecentEmojis(): MutableList<String> {
        val raw = prefs.getString("recent_emojis", "") ?: ""
        return if (raw.isBlank()) mutableListOf() else raw.split(",").toMutableList()
    }

    fun saveRecentEmojis(list: List<String>) =
        prefs.edit().putString("recent_emojis", list.take(24).joinToString(",")).apply()
}
