package com.ahmed.huroof.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import com.ahmed.huroof.engine.EmojiData
import com.ahmed.huroof.engine.KeyDef
import com.ahmed.huroof.engine.KeyLayouts
import com.ahmed.huroof.engine.KeyType
import com.ahmed.huroof.engine.KeyboardSettings
import com.ahmed.huroof.engine.KeyboardThemeId
import com.ahmed.huroof.engine.Lang

enum class ToolbarAction { GRID, CLIPBOARD, TOOLS, SETTINGS, MIC }
enum class Panel { KEYS, EMOJI, CLIPBOARD, TOOLS, SHORTCUTS }

/** Colour palette per theme. GLASS = iPhone-style frosted glass (the default look). */
data class Palette(
    val bg: Int, val keyBg: Int, val keyText: Int, val specialBg: Int,
    val specialText: Int, val border: Int, val stripText: Int
) {
    companion object {
        fun of(theme: KeyboardThemeId): Palette = when (theme) {
            // Frosted glass: translucent layered surfaces + light borders/highlights.
            // NOTE: a real backdrop blur is not reliably available to IME windows
            // (see BUILD-REPORT), so glass is simulated with translucency + borders.
            KeyboardThemeId.GLASS -> Palette(
                bg = Color.argb(225, 24, 26, 31),
                keyBg = Color.argb(64, 255, 255, 255),
                keyText = Color.WHITE,
                specialBg = Color.argb(170, 43, 84, 62),
                specialText = Color.rgb(216, 242, 226),
                border = Color.argb(90, 255, 255, 255),
                stripText = Color.WHITE
            )
            KeyboardThemeId.LIGHT -> Palette(
                bg = Color.rgb(214, 217, 224), keyBg = Color.WHITE, keyText = Color.rgb(20, 20, 20),
                specialBg = Color.rgb(196, 224, 205), specialText = Color.rgb(20, 60, 35),
                border = Color.rgb(180, 184, 192), stripText = Color.rgb(20, 20, 20)
            )
            KeyboardThemeId.DARK -> Palette(
                bg = Color.rgb(20, 22, 26), keyBg = Color.rgb(43, 47, 54),
                keyText = Color.WHITE, specialBg = Color.rgb(46, 75, 63),
                specialText = Color.rgb(216, 242, 226), border = Color.rgb(70, 76, 86),
                stripText = Color.WHITE
            )
            KeyboardThemeId.BLACK -> Palette(
                bg = Color.BLACK, keyBg = Color.rgb(22, 22, 22), keyText = Color.WHITE,
                specialBg = Color.rgb(30, 51, 41), specialText = Color.rgb(216, 242, 226),
                border = Color.rgb(45, 45, 45), stripText = Color.WHITE
            )
        }
    }
}

/** A key button that also draws its small superscript hint (digit) in the top corner. */
class KeyButton(ctx: Context) : Button(ctx) {
    var hintText: String? = null
    var subText: String? = null
    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val p = paint
        val oldSize = p.textSize
        val oldAlign = p.textAlign
        hintText?.let {
            p.textSize = oldSize * 0.42f; p.textAlign = android.graphics.Paint.Align.RIGHT
            canvas.drawText(it, width - paddingRight - 4f, p.textSize + 3f, p)
        }
        subText?.let {
            p.textSize = oldSize * 0.5f; p.textAlign = android.graphics.Paint.Align.CENTER
            canvas.drawText(it, width / 2f, height - 4f, p)
        }
        p.textSize = oldSize; p.textAlign = oldAlign
    }
}

class KeyboardView(ctx: Context, private val listener: Listener) : LinearLayout(ctx) {

    interface Listener {
        fun onKeyText(text: String)
        fun onDelete()
        fun onEnter()
        fun onShiftToggle()
        fun onLanguageToggle()
        fun onVoice()
        fun onOpenSettings()
        fun onSuggestionPicked(word: String)
        fun onToolbar(action: ToolbarAction)
        fun onToolsPanelAction(action: String)
        fun onClipPicked(text: String)
        fun onClipPinToggle(text: String)
        fun onClipDelete(text: String)
        fun onShortcutPicked(expansion: String)
        fun onFeedback()
    }

    var settings: KeyboardSettings = KeyboardSettings.DEFAULT
    var lang: Lang = Lang.AR
    var shiftMode: Int = 0 // 0 off, 1 once, 2 caps
    var enterLabel: String = "⏎"
    var incognito: Boolean = false

    private var symbolsMode = false
    private var symbolsPage = 1
    private var panel: Panel = Panel.KEYS
    private var palette = Palette.of(settings.theme)

    private val strip = LinearLayout(ctx)
    private val toolbar = LinearLayout(ctx)
    private val body = LinearLayout(ctx)
    private val handler = Handler(Looper.getMainLooper())

    // Data supplied by the service
    var clips: List<String> = emptyList()
    var pinnedClips: Set<String> = emptySet()
    var shortcuts: Map<String, String> = emptyMap()
    var recentEmojis: List<String> = emptyList()

    init {
        orientation = VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        strip.orientation = HORIZONTAL
        toolbar.orientation = HORIZONTAL
        body.orientation = VERTICAL
        addView(strip); addView(toolbar); addView(body)
        applySettings(settings)
    }

    fun applySettings(s: KeyboardSettings) {
        settings = s.sanitized()
        palette = Palette.of(settings.theme)
        setBackgroundColor(palette.bg)
        renderToolbar()
        renderStrip(emptyList())
        renderBody()
    }

    fun setPanel(p: Panel) { panel = p; renderBody() }
    fun currentPanel(): Panel = panel
    fun isSymbolsMode() = symbolsMode
    fun setSymbolsMode(v: Boolean) { symbolsMode = v; symbolsPage = 1; renderBody() }

    // ---------- Suggestion strip ----------
    fun renderStrip(suggestions: List<String>) {
        strip.removeAllViews()
        strip.setBackgroundColor(palette.bg)
        if (!settings.suggestionsEnabled) { strip.visibility = GONE; return }
        strip.visibility = VISIBLE
        if (incognito) {
            strip.addView(label("🕶 وضع التخفي — لا تعلّم ولا حفظ", weight = 1f))
            return
        }
        if (suggestions.isEmpty()) {
            strip.addView(label("", weight = 1f)); return
        }
        suggestions.take(3).forEachIndexed { i, word ->
            val tv = label(word, weight = 1f)
            tv.setTypeface(null, if (i == 0) Typeface.BOLD else Typeface.NORMAL)
            tv.setOnClickListener { listener.onSuggestionPicked(word) }
            strip.addView(tv)
            if (i < 2) strip.addView(divider())
        }
    }

    // ---------- Toolbar: exactly 5 slots, direction flips with language ----------
    private fun renderToolbar() {
        toolbar.removeAllViews()
        toolbar.layoutDirection =
            if (lang == Lang.AR) LAYOUT_DIRECTION_RTL else LAYOUT_DIRECTION_LTR
        toolbar.setBackgroundColor(palette.bg)
        val items = listOf(
            "⊞" to ToolbarAction.GRID,
            "📋" to ToolbarAction.CLIPBOARD,
            "文A" to ToolbarAction.TOOLS,
            "⚙" to ToolbarAction.SETTINGS,
            "🎤" to ToolbarAction.MIC
        )
        for ((glyph, action) in items) {
            val b = plainButton(glyph, 20f)
            b.setOnClickListener {
                listener.onFeedback()
                when (action) {
                    ToolbarAction.SETTINGS -> listener.onOpenSettings()
                    ToolbarAction.MIC -> listener.onVoice()
                    else -> listener.onToolbar(action)
                }
            }
            toolbar.addView(b, LinearLayout.LayoutParams(0, dp(40)).apply { weight = 1f })
        }
    }

    fun onLanguageChanged() { renderToolbar(); renderBody() }

    // ---------- Body / panels ----------
    private fun renderBody() {
        body.removeAllViews()
        when (panel) {
            Panel.KEYS -> renderKeys()
            Panel.EMOJI -> renderEmojiPanel()
            Panel.CLIPBOARD -> renderClipboardPanel()
            Panel.TOOLS -> renderToolsPanel()
            Panel.SHORTCUTS -> renderShortcutsPanel()
        }
    }

    private fun renderKeys() {
        val rows = when {
            symbolsMode -> KeyLayouts.symbolRows(if (lang == Lang.AR) "أبجد" else "ABC", symbolsPage)
            lang == Lang.AR -> KeyLayouts.arabicRows()
            else -> KeyLayouts.englishRows(
                when (shiftMode) { 2 -> "⇪"; 1 -> "⬆"; else -> "⇧" }
            )
        }
        val allRows = if (settings.numberRow && !symbolsMode) {
            listOf(if (lang == Lang.AR) KeyLayouts.ARABIC_NUMBER_ROW
                   else KeyLayouts.ENGLISH_NUMBER_ROW) + rows
        } else rows
        val container = LinearLayout(context).apply {
            orientation = VERTICAL
            layoutDirection = LAYOUT_DIRECTION_LTR // visual order is locked LTR in KeyLayouts
        }
        allRows.forEachIndexed { idx, row ->
            val rowLayout = LinearLayout(context).apply { orientation = HORIZONTAL }
            // English row 2 is indented like his Gboard (no extra keys).
            if (!symbolsMode && lang == Lang.EN && idx == (if (settings.numberRow) 2 else 1)) {
                rowLayout.addView(spacer(0.55f))
            }
            for (key in row) rowLayout.addView(makeKey(key))
            if (!symbolsMode && lang == Lang.EN && idx == (if (settings.numberRow) 2 else 1)) {
                rowLayout.addView(spacer(0.55f))
            }
            container.addView(rowLayout)
        }
        body.addView(container)
    }

    private fun makeKey(key: KeyDef): View {
        val b = KeyButton(context)
        val display = when {
            key.type == KeyType.ENTER -> enterLabel
            key.type == KeyType.SPACE && symbolsMode -> key.label
            lang == Lang.EN && key.type == KeyType.TEXT && key.label.length == 1 &&
                key.label[0].isLetter() ->
                if (shiftMode > 0) key.label.uppercase() else key.label.lowercase()
            else -> key.label
        }
        b.text = display
        b.hintText = key.hint
        if (key.type == KeyType.EMOJI_COMMA) b.subText = key.output
        b.setTextColor(if (key.special) palette.specialText else palette.keyText)
        b.textSize = if (key.type == KeyType.SPACE || key.label.length > 2) 15f else 19f
        b.setPadding(0, 0, 0, 0)
        b.background = keyBackground(key.special)
        val lp = LinearLayout.LayoutParams(0, dp(settings.keyHeightDp)).apply {
            weight = key.weight
            setMargins(dp(2), dp(3), dp(2), dp(3))
        }
        b.layoutParams = lp

        b.setOnClickListener {
            listener.onFeedback()
            handleKey(key)
        }
        if (key.type == KeyType.DELETE) attachDeleteRepeat(b)
        if (key.hint != null || key.longPress.isNotEmpty()) {
            b.setOnLongClickListener {
                listener.onFeedback()
                when {
                    // Superscript digit hints commit the digit on long-press (like his Gboard).
                    key.hint != null && key.longPress.isEmpty() -> listener.onKeyText(key.hint!!)
                    key.longPress.isNotEmpty() -> showAlternates(b, key)
                }
                true
            }
        }
        return b
    }

    private fun handleKey(key: KeyDef) {
        when (key.type) {
            KeyType.TEXT -> {
                var out = key.output
                if (lang == Lang.EN && out.length == 1 && out[0].isLetter()) {
                    out = if (shiftMode > 0) out.uppercase() else out.lowercase()
                    if (shiftMode == 1) { shiftMode = 0; renderBody() }
                }
                if (out.isNotEmpty()) listener.onKeyText(out)
            }
            KeyType.SHIFT -> listener.onShiftToggle()
            KeyType.DELETE -> listener.onDelete()
            KeyType.SPACE -> listener.onKeyText(" ")
            KeyType.ENTER -> listener.onEnter()
            KeyType.SYMBOLS -> setSymbolsMode(true)
            KeyType.MORE_SYMBOLS -> { symbolsPage = 2; renderBody() }
            KeyType.LETTERS -> setSymbolsMode(false)
            KeyType.LANGUAGE -> listener.onLanguageToggle()
            KeyType.EMOJI_COMMA -> setPanel(Panel.EMOJI)
            KeyType.PERIOD -> listener.onKeyText(key.output)
        }
    }

    private fun attachDeleteRepeat(b: View) {
        var repeating = false
        val repeater = object : Runnable {
            override fun run() {
                if (repeating) { listener.onDelete(); handler.postDelayed(this, 50) }
            }
        }
        b.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    repeating = true
                    handler.postDelayed({
                        if (repeating) { listener.onDelete(); handler.postDelayed(repeater, 50) }
                    }, 400)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> repeating = false
            }
            false
        }
    }

    private fun showAlternates(anchor: View, key: KeyDef) {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            setBackgroundColor(palette.keyBg and 0x00FFFFFF or (0xF0 shl 24))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val popup = PopupWindow(row, ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT, true)
        key.longPress.forEach { alt ->
            val btn = plainButton(alt, 20f)
            btn.setOnClickListener { listener.onKeyText(alt); popup.dismiss() }
            row.addView(btn, LinearLayout.LayoutParams(dp(48), dp(52)))
        }
        popup.showAsDropDown(anchor, 0, -anchor.height * 2)
    }

    // ---------- Panels ----------
    private fun panelHeader(title: String): LinearLayout {
        val bar = LinearLayout(context).apply { orientation = HORIZONTAL }
        val back = plainButton("→", 18f)
        back.setOnClickListener { setPanel(Panel.KEYS) }
        bar.addView(back, LinearLayout.LayoutParams(dp(52), dp(42)))
        bar.addView(label(title, weight = 1f))
        return bar
    }

    private fun renderEmojiPanel() {
        body.addView(panelHeader(if (lang == Lang.AR) "الإيموجي" else "Emoji"))
        val scroll = ScrollView(context)
        val grid = GridLayout(context).apply { columnCount = 8 }
        val all = (recentEmojis + EmojiData.EMOJIS).distinct()
        for (e in all) {
            val b = plainButton(e, 24f)
            b.setOnClickListener { listener.onFeedback(); listener.onKeyText(e) }
            grid.addView(b, GridLayout.LayoutParams().apply {
                width = dp(44); height = dp(48)
            })
        }
        scroll.addView(grid)
        body.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(settings.keyHeightDp * 4)))
    }

    private fun renderClipboardPanel() {
        body.addView(panelHeader(if (lang == Lang.AR) "الحافظة" else "Clipboard"))
        val scroll = ScrollView(context)
        val list = LinearLayout(context).apply { orientation = VERTICAL }
        if (clips.isEmpty()) {
            list.addView(label(
                if (lang == Lang.AR)
                    "لا مقاطع محفوظة بعد. انسخ نصًا ثم عُد هنا.\n(أندرويد 10+ يقيّد قراءة الحافظة في الخلفية، فتُحفظ المقاطع أثناء استخدام اللوحة.)"
                else "No saved clips yet. Copy text, then come back.\n(Android 10+ limits background clipboard reads.)",
                weight = 0f))
        }
        for (clip in clips) {
            val row = LinearLayout(context).apply { orientation = HORIZONTAL }
            val tv = label(clip.replace("\n", " ").take(80), weight = 1f)
            tv.gravity = Gravity.START
            tv.setOnClickListener { listener.onClipPicked(clip) }
            val pin = plainButton(if (clip in pinnedClips) "📌" else "📍", 16f)
            pin.setOnClickListener { listener.onClipPinToggle(clip) }
            val del = plainButton("🗑", 16f)
            del.setOnClickListener { listener.onClipDelete(clip) }
            row.addView(tv); row.addView(pin, LinearLayout.LayoutParams(dp(44), dp(44)))
            row.addView(del, LinearLayout.LayoutParams(dp(44), dp(44)))
            list.addView(row)
        }
        scroll.addView(list)
        body.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(settings.keyHeightDp * 4)))
    }

    private fun renderToolsPanel() {
        body.addView(panelHeader(if (lang == Lang.AR) "الأدوات" else "Tools"))
        val grid = GridLayout(context).apply { columnCount = 4 }
        val ar = lang == Lang.AR
        val items = listOf(
            "😊" to (if (ar) "إيموجي" else "Emoji"),
            "✂️" to (if (ar) "اختصارات" else "Shortcuts"),
            "📋" to (if (ar) "الحافظة" else "Clipboard"),
            "🎨" to (if (ar) "الثيم" else "Theme"),
            "🕶" to (if (ar) "التخفي" else "Incognito"),
            "🔢" to (if (ar) "صف الأرقام" else "Numbers"),
            "🎤" to (if (ar) "الصوت" else "Voice"),
            "⚙" to (if (ar) "الإعدادات" else "Settings")
        )
        for ((glyph, name) in items) {
            val b = plainButton("$glyph\n$name", 13f)
            b.setOnClickListener { listener.onToolsPanelAction(name) }
            grid.addView(b, GridLayout.LayoutParams().apply {
                width = dp(84); height = dp(64)
            })
        }
        body.addView(grid)
    }

    private fun renderShortcutsPanel() {
        body.addView(panelHeader(if (lang == Lang.AR) "الاختصارات" else "Shortcuts"))
        val scroll = ScrollView(context)
        val list = LinearLayout(context).apply { orientation = VERTICAL }
        val usable = shortcuts.filter { it.value.isNotBlank() }
        if (usable.isEmpty()) {
            list.addView(label(
                if (lang == Lang.AR) "أضف اختصارات من الإعدادات أولًا."
                else "Add shortcuts in Settings first.", weight = 0f))
        }
        for ((trigger, expansion) in usable) {
            val tv = label("$trigger ← ${expansion.take(60)}", weight = 0f)
            tv.gravity = Gravity.START
            tv.setOnClickListener { listener.onShortcutPicked(expansion) }
            list.addView(tv, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        }
        scroll.addView(list)
        body.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(settings.keyHeightDp * 4)))
    }

    // ---------- Helpers ----------
    private fun keyBackground(special: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            setColor(if (special) palette.specialBg else palette.keyBg)
            cornerRadius = if (settings.roundedKeys) dp(10).toFloat() else dp(2).toFloat()
            setStroke(dp(1), palette.border)
        }
    }

    private fun plainButton(text: String, sizeSp: Float): Button = Button(context).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(palette.stripText)
        setBackgroundColor(Color.TRANSPARENT)
        setPadding(0, 0, 0, 0)
    }

    private fun label(text: String, weight: Float): TextView = TextView(context).apply {
        this.text = text
        textSize = 16f
        gravity = Gravity.CENTER
        setTextColor(palette.stripText)
        layoutParams = LinearLayout.LayoutParams(0, dp(38)).apply { this.weight = weight }
    }

    private fun divider(): View = View(context).apply {
        setBackgroundColor(palette.border)
        layoutParams = LinearLayout.LayoutParams(dp(1), dp(38))
    }

    private fun spacer(w: Float): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, dp(settings.keyHeightDp)).apply { weight = w }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
