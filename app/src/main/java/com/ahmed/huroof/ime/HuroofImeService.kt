package com.ahmed.huroof.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Bundle
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import com.ahmed.huroof.MainActivity
import com.ahmed.huroof.data.PrefsStore
import com.ahmed.huroof.engine.BigramModel
import com.ahmed.huroof.engine.Lang
import com.ahmed.huroof.engine.ShortcutExpander
import com.ahmed.huroof.engine.SuggestionEngine

/**
 * حُروف IME service.
 *
 * Privacy: this app declares NO INTERNET permission. Learning (bigrams),
 * clipboard history and shortcuts live only in SharedPreferences on-device.
 *
 * Clipboard honesty (Android 10+): the system only delivers clipboard-change
 * callbacks to the app that currently holds focus / the active IME while it is
 * in use, and background reads are blocked. We therefore (a) listen while the
 * keyboard is alive and (b) re-read the current clip every time the clipboard
 * panel opens. Clips copied while حُروف is neither focused nor selected may
 * not be captured — that is an Android platform limit, not a silent failure.
 */
class HuroofImeService : InputMethodService(), KeyboardView.Listener {

    private lateinit var store: PrefsStore
    private lateinit var keyboardView: KeyboardView
    private val engine = SuggestionEngine()
    private lateinit var bigrams: BigramModel
    private lateinit var expander: ShortcutExpander

    private var lang: Lang = Lang.AR
    private var incognito = false
    private var fieldIsPassword = false
    private var recognizer: SpeechRecognizer? = null

    private val clipboard by lazy { getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureCurrentClip() }

    override fun onCreate() {
        super.onCreate()
        store = PrefsStore(this)
        bigrams = BigramModel.deserialize(store.loadBigrams())
        expander = ShortcutExpander(store.loadShortcuts())
        runCatching { clipboard.addPrimaryClipChangedListener(clipListener) }
    }

    override fun onDestroy() {
        runCatching { clipboard.removePrimaryClipChangedListener(clipListener) }
        recognizer?.destroy()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        keyboardView = KeyboardView(this, this)
        keyboardView.lang = lang
        keyboardView.applySettings(store.loadSettings())
        refreshPanelData()
        return keyboardView
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!::keyboardView.isInitialized) return
        // Reload everything so settings changes apply live on next open.
        keyboardView.applySettings(store.loadSettings())
        bigrams = BigramModel.deserialize(store.loadBigrams())
        expander = ShortcutExpander(store.loadShortcuts())
        refreshPanelData()

        val variation = (attribute?.inputType ?: 0) and android.text.InputType.TYPE_MASK_VARIATION
        fieldIsPassword = variation == android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        keyboardView.incognito = incognito || fieldIsPassword

        keyboardView.enterLabel = when (attribute?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_SEARCH -> "🔍"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_GO -> "→"
            EditorInfo.IME_ACTION_DONE -> "✓"
            EditorInfo.IME_ACTION_NEXT -> "»"
            else -> "⏎"
        }
        keyboardView.setPanel(Panel.KEYS)
        keyboardView.setSymbolsMode(false)
        updateSuggestions()
    }

    // ---------- Text helpers ----------
    private fun textBeforeCursor(n: Int = 60): String =
        currentInputConnection?.getTextBeforeCursor(n, 0)?.toString() ?: ""

    /** Current (partial) word directly before the cursor. */
    private fun currentWord(): String {
        val before = textBeforeCursor()
        val sb = StringBuilder()
        for (c in before.reversed()) {
            if (c.isLetter()) sb.append(c) else break
        }
        return sb.reversed().toString()
    }

    /** The completed word before the current partial word (for bigrams). */
    private fun previousWord(): String {
        val before = textBeforeCursor().trimEnd()
        val cur = currentWord()
        val trimmed = if (cur.isNotEmpty() && before.endsWith(cur))
            before.dropLast(cur.length).trimEnd() else before
        val sb = StringBuilder()
        for (c in trimmed.reversed()) {
            if (c.isLetter()) sb.append(c) else break
        }
        return sb.reversed().toString()
    }

    private fun updateSuggestions() {
        if (!::keyboardView.isInitialized) return
        if (incognito || fieldIsPassword || !keyboardView.settings.suggestionsEnabled) {
            keyboardView.renderStrip(emptyList()); return
        }
        val cur = currentWord()
        val suggestions = if (cur.isNotEmpty()) {
            engine.completions(cur, lang, 3)
        } else {
            val prev = previousWord()
            if (prev.isNotEmpty()) bigrams.predict(prev, 3) else emptyList()
        }
        keyboardView.renderStrip(suggestions)
    }

    // ---------- KeyboardView.Listener ----------
    override fun onFeedback() {
        val s = keyboardView.settings
        if (s.vibration) {
            @Suppress("DEPRECATION")
            (getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.vibrate(12)
        }
        if (s.sound) {
            (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
                ?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
        }
    }

    override fun onKeyText(text: String) {
        val ic = currentInputConnection ?: return
        // Emoji recents
        if (text.length >= 2 && !text.all { it.isLetterOrDigit() }) {
            val recents = store.loadRecentEmojis()
            if (text in com.ahmed.huroof.engine.EmojiData.EMOJIS) {
                recents.remove(text); recents.add(0, text)
                store.saveRecentEmojis(recents)
                keyboardView.recentEmojis = recents
            }
        }
        if (text == " ") { handleSpaceOrPunctuation(" "); return }
        ic.commitText(text, 1)
        updateSuggestions()
    }

    /** On space: shortcut expansion first, then conservative autocorrect, then learning. */
    private fun handleSpaceOrPunctuation(sep: String) {
        val ic = currentInputConnection ?: return
        val word = currentWord()
        if (word.isNotEmpty() && sep == " ") {
            val expansion = if (!incognito && !fieldIsPassword) expander.expand(word) else null
            if (expansion != null) {
                ic.deleteSurroundingText(word.length, 0)
                ic.commitText(expansion + " ", 1)
                updateSuggestions()
                return
            }
            if (keyboardView.settings.autocorrectEnabled && !incognito && !fieldIsPassword) {
                val fix = engine.autocorrect(word, lang)
                if (fix != null && fix != word) {
                    ic.deleteSurroundingText(word.length, 0)
                    ic.commitText(fix, 1)
                }
            }
            if (!incognito && !fieldIsPassword) {
                val prev = previousWord()
                val committed = engine.autocorrect(word, lang) ?: word
                if (prev.isNotEmpty()) {
                    bigrams.learn(prev, committed)
                    store.saveBigrams(bigrams.serialize())
                }
            }
        }
        ic.commitText(sep, 1)
        updateSuggestions()
    }

    override fun onDelete() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (selected.isNullOrEmpty()) ic.deleteSurroundingText(1, 0)
        else ic.commitText("", 1)
        updateSuggestions()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
    }

    override fun onShiftToggle() {
        keyboardView.shiftMode = when (keyboardView.shiftMode) {
            0 -> 1; 1 -> 2; else -> 0
        }
        keyboardView.applySettings(keyboardView.settings) // re-render keys with new case
    }

    override fun onLanguageToggle() {
        lang = if (lang == Lang.AR) Lang.EN else Lang.AR
        keyboardView.lang = lang
        keyboardView.shiftMode = 0
        keyboardView.onLanguageChanged()
        updateSuggestions()
    }

    override fun onOpenSettings() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    override fun onSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        val cur = currentWord()
        if (cur.isNotEmpty()) ic.deleteSurroundingText(cur.length, 0)
        val prev = previousWord()
        ic.commitText("$word ", 1)
        if (!incognito && !fieldIsPassword && prev.isNotEmpty()) {
            bigrams.learn(prev, word)
            store.saveBigrams(bigrams.serialize())
        }
        updateSuggestions()
    }

    override fun onToolbar(action: ToolbarAction) {
        when (action) {
            ToolbarAction.GRID -> keyboardView.setPanel(Panel.TOOLS)
            ToolbarAction.CLIPBOARD -> { captureCurrentClip(); refreshPanelData(); keyboardView.setPanel(Panel.CLIPBOARD) }
            ToolbarAction.TOOLS -> keyboardView.setPanel(Panel.SHORTCUTS)
            else -> Unit
        }
    }

    override fun onToolsPanelAction(action: String) {
        when (action) {
            "إيموجي", "Emoji" -> keyboardView.setPanel(Panel.EMOJI)
            "اختصارات", "Shortcuts" -> { refreshPanelData(); keyboardView.setPanel(Panel.SHORTCUTS) }
            "الحافظة", "Clipboard" -> { captureCurrentClip(); refreshPanelData(); keyboardView.setPanel(Panel.CLIPBOARD) }
            "الثيم", "Theme" -> {
                val order = com.ahmed.huroof.engine.KeyboardThemeId.values()
                val next = order[(keyboardView.settings.theme.ordinal + 1) % order.size]
                val updated = keyboardView.settings.copy(theme = next)
                store.saveSettings(updated)
                keyboardView.applySettings(updated)
                toast(if (lang == Lang.AR) "الثيم: ${next.name}" else "Theme: ${next.name}")
            }
            "التخفي", "Incognito" -> {
                incognito = !incognito
                keyboardView.incognito = incognito || fieldIsPassword
                keyboardView.setPanel(Panel.KEYS)
                updateSuggestions()
                toast(if (incognito) "🕶 التخفي: يعمل" else "التخفي: متوقف")
            }
            "صف الأرقام", "Numbers" -> {
                val updated = keyboardView.settings.copy(numberRow = !keyboardView.settings.numberRow)
                store.saveSettings(updated)
                keyboardView.applySettings(updated)
                keyboardView.setPanel(Panel.KEYS)
            }
            "الصوت", "Voice" -> onVoice()
            "الإعدادات", "Settings" -> onOpenSettings()
        }
    }

    // ---------- Clipboard ----------
    private fun captureCurrentClip() {
        if (incognito || fieldIsPassword) return
        val text = runCatching {
            clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(this)?.toString()
        }.getOrNull()
        if (text.isNullOrBlank() || text.contains('\u0002')) return
        val clips = store.loadClips()
        val pinned = store.loadPinnedClips()
        clips.remove(text)
        val unpinned = clips.filter { it !in pinned }
        val merged = (listOf(text) + unpinned).take(30)
        val final = (pinned.filter { it in clips || it == text } + merged).distinct()
        store.saveClips(final)
        keyboardView.clips = final
        keyboardView.pinnedClips = pinned
    }

    override fun onClipPicked(text: String) {
        currentInputConnection?.commitText(text, 1)
        keyboardView.setPanel(Panel.KEYS)
    }

    override fun onClipPinToggle(text: String) {
        val pinned = store.loadPinnedClips()
        if (text in pinned) pinned.remove(text) else pinned.add(text)
        store.savePinnedClips(pinned)
        refreshPanelData()
        keyboardView.setPanel(Panel.CLIPBOARD)
    }

    override fun onClipDelete(text: String) {
        val clips = store.loadClips(); clips.remove(text); store.saveClips(clips)
        val pinned = store.loadPinnedClips(); pinned.remove(text); store.savePinnedClips(pinned)
        refreshPanelData()
        keyboardView.setPanel(Panel.CLIPBOARD)
    }

    override fun onShortcutPicked(expansion: String) {
        currentInputConnection?.commitText(expansion, 1)
        keyboardView.setPanel(Panel.KEYS)
    }

    private fun refreshPanelData() {
        keyboardView.clips = store.loadClips()
        keyboardView.pinnedClips = store.loadPinnedClips()
        keyboardView.shortcuts = store.loadShortcuts()
        keyboardView.recentEmojis = store.loadRecentEmojis()
    }

    // ---------- Voice: delegate to the system recognizer (RecognizerIntent backend) ----------
    override fun onVoice() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            // Graceful fallback: offer switching to another IME that provides voice.
            toast(if (lang == Lang.AR) "الإدخال الصوتي غير متاح على هذا الجهاز"
                  else "Voice input is not available on this device")
            return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            toast(if (lang == Lang.AR) "فعّل إذن الميكروفون من إعدادات حُروف أولًا"
                  else "Enable the microphone permission from Huroof settings first")
            onOpenSettings()
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        currentInputConnection?.commitText(text, 1)
                        updateSuggestions()
                    }
                }
                override fun onError(error: Int) {
                    toast(if (lang == Lang.AR) "تعذّر التعرف على الصوت"
                          else "Voice recognition failed")
                }
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(t: Int, p: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == Lang.AR) "ar-EG" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        runCatching { recognizer?.startListening(intent) }
            .onFailure { toast("Voice unavailable") }
        toast(if (lang == Lang.AR) "🎤 أتحدث الآن…" else "🎤 Listening…")
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
