package com.example.samplauncher

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import kotlin.concurrent.thread

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(pad, pad * 2, pad, pad)
        }
        fun field(key: String, label: String, default: String) = EditText(this).apply {
            hint = label
            setText(prefs.getString(key, default))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            root.addView(this)
        }
        val name = field("name", "اسم بازیکن (مثل Ali_Rezaei)", "")
        val host = field("host", "آی‌پی سرور", "")
        val port = field("port", "پورت", "7777")
        val button = Button(this).apply { text = "بررسی سرور"; root.addView(this) }
        val status = TextView(this).apply { textSize = 18f; setPadding(0, pad, 0, 0); root.addView(this) }

        button.setOnClickListener {
            val nick = name.text.toString().trim()
            val ip = host.text.toString().trim()
            val p = port.text.toString().trim().toIntOrNull()
            if (!nick.matches(Regex("[A-Za-z0-9_\\[\\]()$@.=]{3,20}"))) {
                status.text = "اسم باید ۳ تا ۲۰ کاراکتر انگلیسی باشه"
                return@setOnClickListener
            }
            if (ip.isEmpty() || p == null || p !in 1..65535) {
                status.text = "آی‌پی یا پورت درست نیست"
                return@setOnClickListener
            }
            prefs.edit().putString("name", nick).putString("host", ip).putString("port", "$p").apply()
            button.isEnabled = false
            status.text = "در حال بررسی…"
            thread {
                val result = runCatching { queryServer(ip, p) }
                runOnUiThread {
                    button.isEnabled = true
                    status.text = result.fold(
                        { "🟢 ${it.hostname}\nبازیکن‌ها: ${it.players} از ${it.maxPlayers}\nمود: ${it.mode}" +
                            if (it.locked) "\n🔒 رمز داره" else "" },
                        { "🔴 جوابی از سرور نیومد. آی‌پی، پورت و روشن بودن سرور رو چک کن." })
                }
            }
        }
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
