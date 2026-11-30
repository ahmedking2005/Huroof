package com.ahmed.huroof

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.ahmed.huroof.data.PrefsStore
import com.ahmed.huroof.engine.KeyboardSettings
import com.ahmed.huroof.engine.KeyboardThemeId

/**
 * Settings for حُروف — Arabic, RTL, plain framework Views (no Material/AppCompat,
 * so there are no library attribute/style pitfalls and the APK stays tiny).
 * The keyboard re-reads these on every open, so changes apply live.
 */
class MainActivity : Activity() {

    private lateinit var store: PrefsStore
    private var settings: KeyboardSettings = KeyboardSettings.DEFAULT
    private lateinit var shortcutsList: LinearLayout
    private lateinit var step1Status: TextView
    private lateinit var step2Status: TextView

    /** My IME id, e.g. com.ahmed.huroof/.ime.HuroofImeService */
    private val myImeId: String
        get() = "$packageName/.ime.HuroofImeService"

    private fun isHuroofEnabled(): Boolean {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        return imm.inputMethodList.any { it.id == myImeId }
    }

    private fun isHuroofDefault(): Boolean =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) == myImeId

    /** Re-checked on every resume so the wizard reflects what the user just did in system settings. */
    private fun refreshWizardStatus() {
        if (!::step1Status.isInitialized) return
        val enabled = isHuroofEnabled()
        val isDefault = isHuroofDefault()
        step1Status.text = if (enabled) "✅ الخطوة ١: حُروف مُفعّلة" else "⬜ الخطوة ١: فعّل حُروف من قائمة لوحات المفاتيح المتاحة"
        step2Status.text = if (isDefault) "✅ الخطوة ٢: حُروف هي لوحتك الحالية" else "⬜ الخطوة ٢: اختر حُروف كلوحة افتراضية"
        step1Status.setTextColor(if (enabled) Color.rgb(120, 230, 150) else Color.rgb(255, 200, 120))
        step2Status.setTextColor(if (isDefault) Color.rgb(120, 230, 150) else Color.rgb(255, 200, 120))
    }

    override fun onResume() {
        super.onResume()
        refreshWizardStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PrefsStore(this)
        settings = store.loadSettings()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(Color.rgb(16, 17, 20))
        }
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        root.addView(title("⌨️ حُروف — لوحة مفاتيح عربية زجاجية"))
        root.addView(note("خصوصية كاملة: لا يوجد إذن إنترنت في التطبيق أصلًا، وكل التعلّم والحافظة والاختصارات على جهازك فقط."))

        root.addView(section("البدء — خطوتان فقط"))
        step1Status = note("")
        step2Status = note("")
        root.addView(step1Status)
        root.addView(actionButton("الخطوة ١: تفعيل حُروف") {
            // Opens the system's available-keyboards settings to toggle حُروف on.
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        root.addView(step2Status)
        root.addView(actionButton("الخطوة ٢: اختيار حُروف كلوحة افتراضية") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        refreshWizardStatus()
        root.addView(actionButton("طلب إذن الميكروفون (للإدخال الصوتي)") {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 7)
        })

        root.addView(section("٢) الثيم — الزجاجي (آيفون) هو الافتراضي والرئيسي"))
        val themeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        val themeNames = linkedMapOf(
            KeyboardThemeId.GLASS to "زجاجي (آيفون) — الافتراضي، مُرقّى في v1.1.0",
            KeyboardThemeId.TONAL to "العمق اللوني (Material)",
            KeyboardThemeId.LIGHT to "فاتح",
            KeyboardThemeId.DARK to "داكن",
            KeyboardThemeId.BLACK to "أسود نقي (AMOLED)"
        )
        for ((id, name) in themeNames) {
            val rb = RadioButton(this).apply {
                text = name; setTextColor(Color.WHITE); textSize = 16f
                isChecked = settings.theme == id
                setOnClickListener { settings = settings.copy(theme = id); persist() }
            }
            themeGroup.addView(rb)
        }
        root.addView(themeGroup)

        root.addView(section("٣) الإحساس والكتابة"))
        root.addView(toggle("اهتزاز عند الضغط", settings.vibration) {
            settings = settings.copy(vibration = it); persist()
        })
        root.addView(toggle("صوت عند الضغط", settings.sound) {
            settings = settings.copy(sound = it); persist()
        })
        root.addView(toggle("مفاتيح مستديرة", settings.roundedKeys) {
            settings = settings.copy(roundedKeys = it); persist()
        })
        root.addView(toggle("صف أرقام دائم", settings.numberRow) {
            settings = settings.copy(numberRow = it); persist()
        })
        root.addView(toggle("شريط الاقتراحات", settings.suggestionsEnabled) {
            settings = settings.copy(suggestionsEnabled = it); persist()
        })
        root.addView(toggle("التصحيح التلقائي (المحافظ)", settings.autocorrectEnabled) {
            settings = settings.copy(autocorrectEnabled = it); persist()
        })

        val heightLabel = note("ارتفاع المفتاح: ${settings.keyHeightDp}")
        root.addView(heightLabel)
        val seek = SeekBar(this).apply {
            max = KeyboardSettings.MAX_KEY_HEIGHT_DP - KeyboardSettings.MIN_KEY_HEIGHT_DP
            progress = settings.keyHeightDp - KeyboardSettings.MIN_KEY_HEIGHT_DP
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + KeyboardSettings.MIN_KEY_HEIGHT_DP
                    heightLabel.text = "ارتفاع المفتاح: $v"
                    settings = settings.copy(keyHeightDp = v); persist()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(seek)

        root.addView(section("٤) اختصارات النص"))
        root.addView(note("اكتب الاختصار ثم مسافة في أي تطبيق، فيتوسّع تلقائيًا. اضغط على اختصار لحذفه."))
        shortcutsList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(shortcutsList)
        renderShortcuts()

        val triggerInput = input("الاختصار (مثال: @@)")
        val expansionInput = input("النص الكامل (مثال: بريدك الإلكتروني)")
        root.addView(triggerInput); root.addView(expansionInput)
        root.addView(actionButton("حفظ الاختصار") {
            val t = triggerInput.text.toString().trim()
            val e = expansionInput.text.toString()
            if (t.isEmpty()) { toast("اكتب الاختصار أولًا"); return@actionButton }
            val map = store.loadShortcuts(); map[t] = e; store.saveShortcuts(map)
            triggerInput.text.clear(); expansionInput.text.clear()
            renderShortcuts(); toast("تم الحفظ ✓")
        })

        root.addView(section("٥) الخصوصية"))
        root.addView(note(
            "• لا إذن INTERNET في التطبيق — مستحيل تقنيًا إرسال أي حرف تكتبه.\n" +
            "• التعلّم (الكلمة التالية) والحافظة محفوظة محليًا فقط.\n" +
            "• وضع التخفي من لوحة الأدوات (⊞) يوقف التعلّم وحفظ الحافظة فورًا، " +
            "ويعمل تلقائيًا في حقول كلمات المرور."
        ))
    }

    private fun renderShortcuts() {
        shortcutsList.removeAllViews()
        for ((trigger, expansion) in store.loadShortcuts()) {
            val tv = TextView(this).apply {
                text = if (expansion.isBlank()) "$trigger ← (فارغ — عدّله هنا)"
                       else "$trigger ← ${expansion.take(50)}"
                setTextColor(Color.rgb(200, 220, 255)); textSize = 15f
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener {
                    val map = store.loadShortcuts(); map.remove(trigger)
                    store.saveShortcuts(map); renderShortcuts(); toast("حُذف $trigger")
                }
            }
            shortcutsList.addView(tv)
        }
    }

    private fun persist() { store.saveSettings(settings) }

    // ---------- small UI helpers ----------
    private fun title(t: String) = TextView(this).apply {
        text = t; textSize = 22f; setTextColor(Color.WHITE)
        gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(10))
    }
    private fun section(t: String) = TextView(this).apply {
        text = t; textSize = 18f; setTextColor(Color.rgb(140, 200, 255))
        setPadding(0, dp(18), 0, dp(8))
    }
    private fun note(t: String) = TextView(this).apply {
        text = t; textSize = 14f; setTextColor(Color.rgb(200, 200, 205))
        setPadding(0, dp(4), 0, dp(4))
    }
    private fun actionButton(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; textSize = 16f
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(4), 0, dp(4)) }
        setOnClickListener { onClick() }
    }
    private fun toggle(t: String, checked: Boolean, onChange: (Boolean) -> Unit) =
        Switch(this).apply {
            text = t; textSize = 16f; setTextColor(Color.WHITE)
            isChecked = checked
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
    private fun input(hint: String) = EditText(this).apply {
        this.hint = hint; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        textSize = 15f
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(4), 0, dp(4)) }
    }
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
