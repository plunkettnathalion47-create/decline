package app.callgate

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusDot: TextView
    private lateinit var statusText: TextView
    private lateinit var listBox: LinearLayout

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun col(id: Int) = getColor(id)

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(col(R.color.cg_card), 28)
        setPadding(dp(20), dp(18), dp(20), dp(18))
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(12) }
    }

    private fun label(
        text: String,
        size: Float = 16f,
        color: Int = col(R.color.cg_text),
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun pill(text: String, filled: Boolean, onClick: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            stateListAnimator = null
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            val fg = if (filled) col(R.color.cg_on_primary) else col(R.color.cg_primary)
            setTextColor(fg)
            val base = if (filled) {
                rounded(col(R.color.cg_primary), 100)
            } else {
                rounded(Color.TRANSPARENT, 100).apply { setStroke(dp(1), col(R.color.cg_primary)) }
            }
            val ripple = ColorStateList.valueOf((fg and 0x00FFFFFF) or 0x33000000)
            background = RippleDrawable(ripple, base, rounded(Color.WHITE, 100))
            minHeight = dp(48)
            minimumHeight = dp(48)
            setPadding(dp(24), 0, dp(24), 0)
            setOnClickListener { onClick() }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = col(R.color.cg_bg)
        window.navigationBarColor = col(R.color.cg_bg)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (!night) {
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        // Header
        root.addView(label("CallGate", 34f, bold = true).apply { setPadding(dp(4), 0, 0, 0) })
        root.addView(label("Auto-decline WhatsApp calls", 15f, col(R.color.cg_text_dim)).apply {
            setPadding(dp(4), dp(2), 0, dp(20))
        })

        // Card 1: access status
        val c1 = card()
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = label("●", 18f).apply { setPadding(0, 0, dp(10), 0) }
        statusText = label("", 16f, bold = true)
        statusRow.addView(statusDot)
        statusRow.addView(statusText)
        c1.addView(statusRow)
        c1.addView(label("CallGate needs notification access to see incoming WhatsApp calls.", 14f, col(R.color.cg_text_dim)).apply {
            setPadding(0, dp(6), 0, dp(14))
        })
        c1.addView(pill("Notification access", false) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        root.addView(c1)

        // Card 2: master switch
        val c2 = card()
        val switchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
        }
        texts.addView(label("Auto-decline", 18f, bold = true))
        texts.addView(label("Declines matching WhatsApp calls", 14f, col(R.color.cg_text_dim)))
        switchRow.addView(texts)
        switchRow.addView(Switch(this).apply {
            isChecked = Prefs.enabled(this@MainActivity)
            setOnCheckedChangeListener { _, on -> Prefs.setEnabled(this@MainActivity, on) }
        })
        c2.addView(switchRow)
        root.addView(c2)

        // Card 3: mode
        val c3 = card()
        c3.addView(label("Who gets declined", 18f, bold = true).apply { setPadding(0, 0, 0, dp(8)) })
        val group = RadioGroup(this)
        val block = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Only the people on my list"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(col(R.color.cg_text))
        }
        val allow = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Everyone except my list"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(col(R.color.cg_text))
        }
        group.addView(block)
        group.addView(allow)
        if (Prefs.mode(this) == Prefs.MODE_ALLOW) allow.isChecked = true else block.isChecked = true
        group.setOnCheckedChangeListener { _, id ->
            Prefs.setMode(this, if (id == allow.id) Prefs.MODE_ALLOW else Prefs.MODE_BLOCK)
        }
        c3.addView(group)
        root.addView(c3)

        // Card 4: people list
        val c4 = card()
        c4.addView(label("My list", 18f, bold = true))
        c4.addView(label("Type the name exactly as WhatsApp shows it.", 14f, col(R.color.cg_text_dim)).apply {
            setPadding(0, dp(2), 0, dp(12))
        })
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val input = EditText(this).apply {
            hint = "Name"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setSingleLine()
            setTextColor(col(R.color.cg_text))
            setHintTextColor(col(R.color.cg_text_dim))
            background = rounded(col(R.color.cg_field), 16)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(10) }
        }
        inputRow.addView(input)
        inputRow.addView(pill("Add", true) {
            val name = input.text.toString().trim()
            if (name.isNotEmpty()) {
                Prefs.addName(this, name)
                input.setText("")
                refreshList()
            }
        })
        c4.addView(inputRow)
        listBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        c4.addView(listBox)
        root.addView(c4)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(col(R.color.cg_bg))
            isFillViewport = true
            addView(root)
        })
        refreshList()
    }

    override fun onResume() {
        super.onResume()
        val granted = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        if (granted) {
            statusDot.setTextColor(col(R.color.cg_primary))
            statusText.text = "Notification access granted"
        } else {
            statusDot.setTextColor(col(R.color.cg_error))
            statusText.text = "Notification access needed"
        }
    }

    private fun refreshList() {
        listBox.removeAllViews()
        val names = Prefs.names(this)
        if (names.isEmpty()) {
            listBox.addView(label("No one added yet.", 15f, col(R.color.cg_text_dim)).apply {
                setPadding(0, dp(8), 0, dp(4))
            })
            return
        }
        for (name in names) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(4), 0, dp(4))
            }
            row.addView(label(name, 17f).apply {
                layoutParams = LinearLayout.LayoutParams(0, WRAP, 1f)
            })
            row.addView(label("Remove", 14f, col(R.color.cg_error), bold = true).apply {
                setPadding(dp(12), dp(10), dp(4), dp(10))
                setOnClickListener {
                    Prefs.removeName(this@MainActivity, name)
                    refreshList()
                }
            })
            listBox.addView(row)
        }
    }
}
