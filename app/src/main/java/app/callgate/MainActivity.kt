package app.callgate

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var listBox: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(20))
        }

        root.addView(TextView(this).apply {
            text = "CallGate"
            textSize = 28f
        })
        root.addView(TextView(this).apply {
            text = "Auto-decline WhatsApp calls by contact"
            setPadding(0, 0, 0, dp(16))
        })

        status = TextView(this).apply { setPadding(0, 0, 0, dp(8)) }
        root.addView(status)

        root.addView(Button(this).apply {
            text = "Open notification access settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        })

        root.addView(Switch(this).apply {
            text = "Auto-decline is ON"
            isChecked = Prefs.enabled(this@MainActivity)
            setPadding(0, dp(16), 0, dp(8))
            setOnCheckedChangeListener { _, on -> Prefs.setEnabled(this@MainActivity, on) }
        })

        val group = RadioGroup(this)
        val block = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Decline only the people on my list"
        }
        val allow = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Decline everyone EXCEPT my list"
        }
        group.addView(block)
        group.addView(allow)
        if (Prefs.mode(this) == Prefs.MODE_ALLOW) allow.isChecked = true else block.isChecked = true
        group.setOnCheckedChangeListener { _, id ->
            Prefs.setMode(this, if (id == allow.id) Prefs.MODE_ALLOW else Prefs.MODE_BLOCK)
        }
        root.addView(group)

        val input = EditText(this).apply {
            hint = "Name exactly as WhatsApp shows it"
            setSingleLine()
        }
        root.addView(input)
        root.addView(Button(this).apply {
            text = "Add to list"
            setOnClickListener {
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    Prefs.addName(this@MainActivity, name)
                    input.setText("")
                    refreshList()
                }
            }
        })

        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)

        setContentView(ScrollView(this).apply { addView(root) })
        refreshList()
    }

    override fun onResume() {
        super.onResume()
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        status.text = if (enabled) "Notification access: granted" else
            "Notification access: NOT granted. Tap the button below and turn CallGate on."
    }

    private fun refreshList() {
        listBox.removeAllViews()
        val names = Prefs.names(this)
        if (names.isEmpty()) {
            listBox.addView(TextView(this).apply {
                text = "List is empty."
                setPadding(0, dp(12), 0, 0)
            })
            return
        }
        for (name in names) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(TextView(this).apply {
                text = name
                textSize = 18f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(Button(this).apply {
                text = "Remove"
                setOnClickListener {
                    Prefs.removeName(this@MainActivity, name)
                    refreshList()
                }
            })
            listBox.addView(row)
        }
    }
}
