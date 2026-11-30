package com.ahmed.huroof.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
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
import com.ahmed.huroof.engine.DesignTokens
import com.ahmed.huroof.engine.EmojiData
import com.ahmed.huroof.engine.KeyDef
import com.ahmed.huroof.engine.KeyLayouts
import com.ahmed.huroof.engine.KeyType
import com.ahmed.huroof.engine.KeyboardSettings
import com.ahmed.huroof.engine.KeyboardThemeId
import com.ahmed.huroof.engine.Lang

enum class ToolbarAction { GRID, CLIPBOARD, TOOLS, SETTINGS, MIC }
enum class Panel { KEYS, EMOJI, CLIPBOARD, TOOLS, SHORTCUTS }

/**
 * Colour palette per theme. Geometry lives in engine.DesignTokens.
 * GLASS (DEFAULT, elevated in v1.1.0): iPhone-style frosted glass per Ahmed's
 * standing order — translucent layered surfaces over a dark backdrop, a
 * translucent glass sheet, capsule keys whose faces are vertical gradients
 * of white translucency over a darker shadow layer, glass strip band, and
 * the green glass accent v1.0.0 established. NOTE: a real backdrop blur is
 * not reliably available to IME windows, so the frost is built from layered
 * translucency + highlight edges (Shaghal's simulated-glass language).
 * TONAL = the same researched geometry in opaque Material surfaces
 * (optional). See DESIGN-RESEARCH.md.
 */
data class Palette(
    val bg: Int, val keyBg: Int, val keyText: Int, val specialBg: Int,
    val specialText: Int, val border: Int, val stripText: Int,
    val backdrop: Int, val panelBg: Int, val stripBg: Int,
    val keyTop: Int, val keyBottom: Int, val keyShadow: Int,
    val specialTop: Int, val specialBottom: Int,
    val spaceTop: Int, val spaceBottom: Int,
    val accent: Int, val accentTop: Int, val accentBottom: Int, val accentText: Int,
    val pressedTop: Int, val pressedBottom: Int
) {
    companion object {
        fun of(theme: KeyboardThemeId): Palette = when (theme) {
            KeyboardThemeId.TONAL -> Palette(
                bg = Color.rgb(13, 15, 20), keyBg = Color.rgb(57, 61, 76), keyText = Color.WHITE,
                specialBg = Color.rgb(68, 72, 89), specialText = Color.rgb(198, 203, 255),
                border = Color.argb(36, 255, 255, 255), stripText = Color.WHITE,
                backdrop = Color.rgb(13, 15, 20), panelBg = Color.rgb(30, 33, 43),
                stripBg = Color.rgb(36, 39, 51),
                keyTop = Color.rgb(63, 68, 84), keyBottom = Color.rgb(51, 55, 69),
                keyShadow = Color.rgb(18, 20, 27),
                specialTop = Color.rgb(74, 78, 96), specialBottom = Color.rgb(62, 66, 82),
                spaceTop = Color.rgb(70, 75, 92), spaceBottom = Color.rgb(58, 62, 78),
                accent = Color.rgb(139, 139, 246),
                accentTop = Color.rgb(109, 109, 240), accentBottom = Color.rgb(88, 88, 214),
                accentText = Color.WHITE,
                pressedTop = Color.rgb(84, 90, 110), pressedBottom = Color.rgb(70, 76, 94)
            )
            // Elevated frosted glass (v1.1.0): every surface is a translucent
            // layer — backdrop < sheet < strip band < key faces (gradient of
            // white translucency) — so depth comes from layering, and the 1dp
            // near-white border is the glass edge highlight, not the drawing.
            KeyboardThemeId.GLASS -> Palette(
                bg = Color.argb(228, 16, 18, 24),
                keyBg = Color.argb(72, 255, 255, 255),
                keyText = Color.WHITE,
                specialBg = Color.argb(165, 43, 95, 68),
                specialText = Color.rgb(216, 242, 226),
                border = Color.argb(105, 255, 255, 255),
                stripText = Color.WHITE,
                backdrop = Color.argb(228, 16, 18, 24),
                panelBg = Color.argb(96, 110, 120, 145),
                stripBg = Color.argb(52, 255, 255, 255),
                keyTop = Color.argb(88, 255, 255, 255), keyBottom = Color.argb(48, 255, 255, 255),
                keyShadow = Color.argb(70, 0, 0, 0),
                specialTop = Color.argb(185, 52, 110, 74), specialBottom = Color.argb(150, 36, 84, 58),
                spaceTop = Color.argb(96, 255, 255, 255), spaceBottom = Color.argb(56, 255, 255, 255),
                accent = Color.rgb(120, 230, 170),
                accentTop = Color.argb(200, 46, 110, 72), accentBottom = Color.argb(200, 38, 96, 64),
                accentText = Color.WHITE,
                pressedTop = Color.argb(150, 255, 255, 255), pressedBottom = Color.argb(120, 255, 255, 255)
            )
            KeyboardThemeId.LIGHT -> Palette(
                bg = Color.rgb(214, 217, 224), keyBg = Color.WHITE, keyText = Color.rgb(20, 20, 20),
                specialBg = Color.rgb(196, 224, 205), specialText = Color.rgb(20, 60, 35),
                border = Color.rgb(180, 184, 192), stripText = Color.rgb(20, 20, 20),
                backdrop = Color.rgb(214, 217, 224), panelBg = Color.rgb(214, 217, 224),
                stripBg = Color.rgb(214, 217, 224),
                keyTop = Color.WHITE, keyBottom = Color.WHITE,
                keyShadow = Color.rgb(180, 184, 192),
                specialTop = Color.rgb(196, 224, 205), specialBottom = Color.rgb(196, 224, 205),
                spaceTop = Color.WHITE, spaceBottom = Color.WHITE,
                accent = Color.rgb(20, 60, 35),
                accentTop = Color.rgb(196, 224, 205), accentBottom = Color.rgb(196, 224, 205),
                accentText = Color.rgb(20, 60, 35),
                pressedTop = Color.rgb(180, 184, 192), pressedBottom = Color.rgb(180, 184, 192)
            )
            KeyboardThemeId.DARK -> Palette(
                bg = Color.rgb(20, 22, 26), keyBg = Color.rgb(43, 47, 54),
                keyText = Color.WHITE, specialBg = Color.rgb(46, 75, 63),
                specialText = Color.rgb(216, 242, 226), border = Color.rgb(70, 76, 86),
                stripText = Color.WHITE,
                backdrop = Color.rgb(20, 22, 26), panelBg = Color.rgb(20, 22, 26),
                stripBg = Color.rgb(20, 22, 26),
                keyTop = Color.rgb(43, 47, 54), keyBottom = Color.rgb(43, 47, 54),
                keyShadow = Color.rgb(70, 76, 86),
                specialTop = Color.rgb(46, 75, 63), specialBottom = Color.rgb(46, 75, 63),
                spaceTop = Color.rgb(43, 47, 54), spaceBottom = Color.rgb(43, 47, 54),
                accent = Color.rgb(140, 230, 180),
                accentTop = Color.rgb(46, 75, 63), accentBottom = Color.rgb(46, 75, 63),
                accentText = Color.rgb(216, 242, 226),
                pressedTop = Color.rgb(70, 76, 86), pressedBottom = Color.rgb(70, 76, 86)
            )
            KeyboardThemeId.BLACK -> Palette(
                bg = Color.BLACK, keyBg = Color.rgb(22, 22, 22), keyText = Color.WHITE,
                specialBg = Color.rgb(30, 51, 41), specialText = Color.rgb(216, 242, 226),
                border = Color.rgb(45, 45, 45), stripText = Color.WHITE,
                backdrop = Color.BLACK, panelBg = Color.BLACK, stripBg = Color.BLACK,
                keyTop = Color.rgb(22, 22, 22), keyBottom = Color.rgb(22, 22, 22),
                keyShadow = Color.rgb(45, 45, 45),
                specialTop = Color.rgb(30, 51, 41), specialBottom = Color.rgb(30, 51, 41),
                spaceTop = Color.rgb(22, 22, 22), spaceBottom = Color.rgb(22, 22, 22),
                accent = Color.rgb(140, 230, 180),
                accentTop = Color.rgb(30, 51, 41), accentBottom = Color.rgb(30, 51, 41),
                accentText = Color.rgb(216, 242, 226),
                pressedTop = Color.rgb(45, 45, 45), pressedBottom = Color.rgb(45, 45, 45)
            )
        }
    }
}

/** A key button that also draws its small superscript hint (digit) in the top corner. */
class KeyButton(ctx: Context) : Button(ctx) {
    var hintText: String? = null
    var subText: String? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Spring-like press motion (permanent iOS-glass theme: press = slight
        // scale-down + face change, NO ripple): shrink fast on touch-down,
        // snap back with an overshoot interpolator (≈ spring) on release.
        // Pure view-property animation — click, long-press and the delete
        // repeat listener are unaffected.
        when (event.action) {
            MotionEvent.ACTION_DOWN -> animate().scaleX(0.96f).scaleY(0.94f)
                .setDuration(90)
                .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                animate().scaleX(1f).scaleY(1f)
                    .setDuration(180)
                    .setInterpolator(android.view.animation.OvershootInterpolator(2.0f)).start()
        }
        return super.onTouchEvent(event)
    }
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
    private var tokens = DesignTokens.of(settings.theme)

    private val panelView = LinearLayout(ctx)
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
        // All three bands live inside one panel so TONAL can render them as a
        // single floating sheet (margins + panel radius from DesignTokens);
        // flat themes get a radius-0 panel = the old edge-to-edge slab.
        panelView.orientation = VERTICAL
        panelView.addView(strip); panelView.addView(toolbar); panelView.addView(body)
        addView(panelView)
        applySettings(settings)
    }

    fun applySettings(s: KeyboardSettings) {
        settings = s.sanitized()
        palette = Palette.of(settings.theme)
        tokens = DesignTokens.of(settings.theme)
        if (settings.theme == KeyboardThemeId.GLASS) {
            // Glow backdrop (permanent iOS-glass theme: a coloured glow/gradient
            // must live behind the glass) — a deep indigo-to-black vertical
            // gradient with a green hint at the base, behind the floating sheet.
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                setColors(intArrayOf(
                    Color.rgb(26, 28, 44), Color.rgb(13, 14, 20), Color.rgb(10, 16, 14)))
            }
        } else {
            setBackgroundColor(palette.backdrop)
        }
        setPadding(
            dp(tokens.panelMarginHDp), dp(tokens.panelMarginTopDp),
            dp(tokens.panelMarginHDp), dp(tokens.panelMarginBottomDp)
        )
        panelView.background = panelBackground()
        renderToolbar()
        renderStrip(emptyList())
        renderBody()
    }

    private fun panelBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(palette.panelBg)
        cornerRadius = dp(tokens.panelRadiusDp).toFloat()
        if (tokens.panelRadiusDp > 0) {
            // Light top stroke = the floating sheet's highlight edge.
            setStroke(dp(1), Color.argb(28, 255, 255, 255))
        }
    }

    fun setPanel(p: Panel) { panel = p; renderBody() }
    fun currentPanel(): Panel = panel
    fun isSymbolsMode() = symbolsMode
    fun setSymbolsMode(v: Boolean) { symbolsMode = v; symbolsPage = 1; renderBody() }

    // ---------- Suggestion strip ----------
    fun renderStrip(suggestions: List<String>) {
        strip.removeAllViews()
        strip.setBackgroundColor(palette.stripBg)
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
            // The primary (centre) candidate carries the theme accent.
            if (i == 0) tv.setTextColor(palette.accent)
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
        toolbar.setBackgroundColor(palette.stripBg)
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
        b.setTextColor(when {
            key.type == KeyType.ENTER -> palette.accentText
            key.special -> palette.specialText
            else -> palette.keyText
        })
        b.textSize = if (key.type == KeyType.SPACE || key.label.length > 2) 15f else 19f
        b.setPadding(0, 0, 0, 0)
        b.background = keyBackground(key)
        val lp = LinearLayout.LayoutParams(0, dp(settings.keyHeightDp)).apply {
            weight = key.weight
            setMargins(dp(tokens.gapHDp), dp(tokens.gapVDp), dp(tokens.gapHDp), dp(tokens.gapVDp))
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
            background = GradientDrawable().apply {
                setColor(palette.stripBg)
                cornerRadius = dp(tokens.popupRadiusDp).toFloat()
                setStroke(dp(1), palette.border)
            }
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        val popup = PopupWindow(row, ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT, true)
        popup.elevation = dp(8).toFloat()
        key.longPress.forEach { alt ->
            val btn = plainButton(alt, 20f)
            btn.setTextColor(palette.keyText)
            btn.background = GradientDrawable().apply {
                setColors(intArrayOf(palette.keyTop, palette.keyBottom))
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                cornerRadius = dp(10).toFloat()
            }
            btn.setOnClickListener { listener.onKeyText(alt); popup.dismiss() }
            row.addView(btn, LinearLayout.LayoutParams(dp(48), dp(52)).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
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
    /**
     * Key face = vertical gradient (top/bottom from the palette) over a darker
     * shadow layer that peeks out at the bottom edge (iOS-style physical
     * depth; depth from DesignTokens). The pressed state is a brighter face
     * with NO shadow — the key visibly "sinks". Enter carries the accent.
     */
    private fun keyBackground(key: KeyDef): Drawable {
        val radius = if (settings.roundedKeys) dp(tokens.keyRadiusDp).toFloat() else dp(2).toFloat()
        val (top, bottom) = when {
            key.type == KeyType.ENTER -> palette.accentTop to palette.accentBottom
            key.special -> palette.specialTop to palette.specialBottom
            key.type == KeyType.SPACE -> palette.spaceTop to palette.spaceBottom
            else -> palette.keyTop to palette.keyBottom
        }
        val (pTop, pBottom) =
            if (key.type == KeyType.ENTER) palette.accentTop to palette.accentTop
            else palette.pressedTop to palette.pressedBottom
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed),
                layeredFace(pTop, pBottom, radius, 0))
            addState(intArrayOf(), layeredFace(top, bottom, radius, tokens.shadowDepthDp))
        }
    }

    private fun layeredFace(top: Int, bottom: Int, radius: Float, shadowDepthDp: Int): Drawable {
        val face = GradientDrawable().apply {
            orientation = GradientDrawable.Orientation.TOP_BOTTOM
            setColors(intArrayOf(top, bottom))
            cornerRadius = radius
            if (tokens.borderWidthDp > 0) setStroke(dp(tokens.borderWidthDp), palette.border)
        }
        if (shadowDepthDp <= 0) return face
        val shadow = GradientDrawable().apply {
            setColor(palette.keyShadow)
            cornerRadius = radius
        }
        return LayerDrawable(arrayOf(shadow, face)).apply {
            setLayerInset(1, 0, 0, 0, dp(shadowDepthDp))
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
