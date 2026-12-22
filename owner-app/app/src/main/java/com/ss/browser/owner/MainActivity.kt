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
import android.widget.ScrollView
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
        root.addView(TextView(this), LinearLayout.LayoutParams(1, dp(38)))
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
        root.addView(button("Preview Owner Panel") { showDashboardPreview() }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(12) })
        root.addView(text("Preview only • Authentication and live controls are not connected yet", 11f, muted).apply { setPadding(0, dp(22), 0, 0) })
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
            setSingleLine(true)
        }
        val password = EditText(this).apply {
            hint = "Password"
            inputType = 129
            setSingleLine(true)
        }
        root.addView(username, LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(password, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        root.addView(button("Sign in", true) {
            showNotice("Secure owner authentication is not connected yet. No password is stored by this preview.")
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(18) })
        root.addView(button("Back") { showWelcome() }, LinearLayout.LayoutParams(-1, dp(50)))
        setContentView(root)
    }

    private fun dashboardCard(title: String, detail: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.rgb(244, 247, 252), 16)
        }
        card.addView(TextView(this).apply { text = title; textSize = 16f; setTextColor(navy); typeface = Typeface.DEFAULT_BOLD })
        card.addView(TextView(this).apply { text = detail; textSize = 13f; setTextColor(muted); setPadding(0, dp(5), 0, dp(8)) })
        card.addView(TextView(this).apply { text = "Backend connection pending"; textSize = 11f; setTextColor(blue) })
        return card
    }

    private fun showDashboardPreview() {
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(28)); setBackgroundColor(Color.WHITE) }
        page.addView(text("S S BROWSER OWNER", 22f, navy, true))
        page.addView(text("Control Center · Preview", 13f, muted).apply { setPadding(0, dp(4), 0, dp(18)) })
        page.addView(TextView(this).apply {
            text = "PREVIEW MODE — Settings do not change the live browser yet. Secure owner login and backend connection are required first."
            textSize = 12f; setTextColor(Color.rgb(126, 78, 0)); setPadding(dp(14), dp(12), dp(14), dp(12)); background = rounded(Color.rgb(255, 246, 224), 12)
        })
        page.addView(text("Management", 18f, ink, true).apply { gravity = Gravity.START; setPadding(0, dp(20), 0, dp(10)) })
        page.addView(dashboardCard("Browser identity", "App name, logo, theme and homepage"))
        page.addView(dashboardCard("Search & navigation", "Search provider, suggestions and homepage search"))
        page.addView(dashboardCard("Features & permissions", "Manage browser features and website permissions"))
        page.addView(dashboardCard("Users & statistics", "Active users, usage totals and app activity"))
        page.addView(dashboardCard("Updates & announcements", "Version information and user notices"))
        page.addView(dashboardCard("Security", "Owner access, sessions and security events"))
        page.addView(dashboardCard("System settings", "Backup, configuration and future controls"))
        page.addView(button("Back to Login") { showWelcome() }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(18) })
        setContentView(ScrollView(this).apply { addView(page) })
    }
    private fun showNotice(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
