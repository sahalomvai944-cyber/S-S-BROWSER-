package com.ss.browser.owner

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val navy = Color.rgb(16, 29, 56)
    private val blue = Color.rgb(23, 105, 232)
    private val ink = Color.rgb(28, 39, 58)
    private val muted = Color.rgb(105, 119, 143)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int = 18) =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun button(value: String, primary: Boolean = false, action: () -> Unit) =
        Button(this).apply {
            text = value
            isAllCaps = false
            textSize = 15f
            setTextColor(if (primary) Color.WHITE else blue)
            background = rounded(if (primary) blue else Color.rgb(239, 245, 255), 14)
            setOnClickListener { action() }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showWelcome()
    }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(28), dp(24), dp(24))
        setBackgroundColor(Color.WHITE)
    }

    private fun showWelcome() {
        val root = base()
        root.addView(text("SS", 46f, blue, true), LinearLayout.LayoutParams(-1, dp(76)))
        root.addView(text("S S BROWSER OWNER", 23f, navy, true))
        root.addView(text("YOUR BROWSER · YOUR CONTROL", 11f, muted, true).apply {
            letterSpacing = .14f
        })
        val spacer = TextView(this)
        root.addView(spacer, LinearLayout.LayoutParams(1, dp(38)))
        root.addView(text("Owner access", 25f, ink, true))
        root.addView(text("Sign in to manage your S S BROWSER.", 14f, muted).apply {
            setPadding(0, dp(8), 0, dp(26))
        })
        root.addView(button("Continue with Google", true) {
            showNotice("Google sign-in will be enabled after secure owner authentication is configured.")
        }, LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(button("Sign in with Username & Password") {
            showUsernameLogin()
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })
        root.addView(text("Private owner app • Authorized owner only", 12f, muted).apply {
            setPadding(0, dp(30), 0, 0)
        })
        setContentView(root)
    }

    private fun showUsernameLogin() {
        val root = base()
        root.addView(text("Owner Login", 25f, navy, true))
        root.addView(text("Username and password authentication setup", 13f, muted).apply {
            setPadding(0, dp(8), 0, dp(20))
        })
        val username = EditText(this).apply {
            hint = "Username"
            singleLine = true
        }
        val password = EditText(this).apply {
            hint = "Password"
            inputType = 129
            singleLine = true
        }
        root.addView(username, LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(password, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        root.addView(button("Sign in", true) {
            showNotice("Secure owner authentication is not connected yet. No password is stored by this preview.")
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(18) })
        root.addView(button("Back") { showWelcome() }, LinearLayout.LayoutParams(-1, dp(50)))
        setContentView(root)
    }

    private fun showNotice(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
