package com.ss.browser.owner

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class MainActivity : Activity() {
    private val navy = Color.rgb(16, 29, 56)
    private val blue = Color.rgb(23, 105, 232)
    private val ink = Color.rgb(28, 39, 58)
    private val muted = Color.rgb(105, 119, 143)
    private val ownerEmail = "sahalomvai944@gmail.com"
    private lateinit var auth: FirebaseAuth
    private val googleRequestCode = 7104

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
        auth = FirebaseAuth.getInstance()
        val current = auth.currentUser
        if (current != null && current.email.equals(ownerEmail, ignoreCase = true)) {
            showDashboard()
        } else {
            if (current != null) auth.signOut()
            showWelcome()
        }
    }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(24), dp(28), dp(24), dp(24))
        setBackgroundColor(Color.WHITE)
    }

    private fun showWelcome(message: String? = null) {
        val root = base()
        root.addView(text("SS", 46f, blue, true), LinearLayout.LayoutParams(-1, dp(76)))
        root.addView(text("S S BROWSER OWNER", 23f, navy, true))
        root.addView(text("YOUR BROWSER · YOUR CONTROL", 11f, muted, true).apply { letterSpacing = .14f })
        root.addView(TextView(this), LinearLayout.LayoutParams(1, dp(38)))
        root.addView(text("Owner access", 25f, ink, true))
        root.addView(text("Sign in with the authorized Owner Google account.", 14f, muted).apply {
            setPadding(0, dp(8), 0, dp(22))
        })
        if (!message.isNullOrBlank()) {
            root.addView(text(message, 13f, Color.rgb(180, 45, 45)).apply {
                setPadding(0, 0, 0, dp(12))
            })
        }
        root.addView(button("Continue with Google", true) { startGoogleSignIn() },
            LinearLayout.LayoutParams(-1, dp(54)))
        root.addView(button("Username & Password (coming soon)") {
            showNotice("Username and password login has not been connected yet. Use the authorized Google account for now.")
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })
        root.addView(text("Only the configured Super Owner account can enter.", 11f, muted).apply {
            setPadding(0, dp(22), 0, 0)
        })
        setContentView(root)
    }

    private fun startGoogleSignIn() {
        try {
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestIdToken(getString(com.google.firebase.auth.R.string.default_web_client_id))
                .build()
            val client = GoogleSignIn.getClient(this, options)
            startActivityForResult(client.signInIntent, googleRequestCode)
        } catch (e: Exception) {
            showWelcome("Google sign-in setup error: ${e.localizedMessage ?: "Please try again."}")
        }
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != googleRequestCode) return
        if (resultCode != RESULT_OK || data == null) {
            showWelcome("Google sign-in was cancelled. Please try again.")
            return
        }
        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                showWelcome("Google did not return a sign-in token. Check Firebase OAuth setup.")
                return
            }
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(this) { result ->
                    if (!result.isSuccessful) {
                        showWelcome("Login failed: ${result.exception?.localizedMessage ?: "Please try again."}")
                        return@addOnCompleteListener
                    }
                    val signedEmail = auth.currentUser?.email.orEmpty()
                    if (!signedEmail.equals(ownerEmail, ignoreCase = true)) {
                        auth.signOut()
                        GoogleSignIn.getClient(this, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
                        showWelcome("Access denied. This Google account is not the authorized Super Owner.")
                    } else {
                        showDashboard()
                    }
                }
        } catch (e: Exception) {
            showWelcome("Google sign-in failed: ${e.localizedMessage ?: "Please try again."}")
        }
    }

    private fun showDashboard() {
        val currentEmail = auth.currentUser?.email ?: ownerEmail
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
            setBackgroundColor(Color.WHITE)
        }
        page.addView(text("S S BROWSER OWNER", 22f, navy, true))
        page.addView(text("Super Owner Control Center", 13f, muted).apply { setPadding(0, dp(4), 0, dp(8)) })
        page.addView(text("Signed in: $currentEmail", 12f, blue).apply { setPadding(0, 0, 0, dp(18)) })
        page.addView(TextView(this).apply {
            text = "Owner authentication is active. Browser settings still need a secure backend/API connection before changes can affect the live S S BROWSER."
            textSize = 12f
            setTextColor(Color.rgb(126, 78, 0))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(255, 246, 224), 12)
        })
        page.addView(text("Management", 18f, ink, true).apply {
            gravity = Gravity.START
            setPadding(0, dp(20), 0, dp(10))
        })
        page.addView(dashboardCard("Browser identity", "App name, logo, theme and homepage"))
        page.addView(dashboardCard("Search & navigation", "Search provider, suggestions and homepage search"))
        page.addView(dashboardCard("Features & permissions", "Manage browser features and website permissions"))
        page.addView(dashboardCard("Users & statistics", "Active users, usage totals and app activity"))
        page.addView(dashboardCard("Updates & announcements", "Version information and user notices"))
        page.addView(dashboardCard("Security", "Owner access, sessions and security events"))
        page.addView(dashboardCard("System settings", "Backup, configuration and future controls"))
        page.addView(button("Sign out") {
            auth.signOut()
            GoogleSignIn.getClient(this, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
            showWelcome()
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(18) })
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun dashboardCard(title: String, detail: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.rgb(244, 247, 252), 16)
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(navy)
            typeface = Typeface.DEFAULT_BOLD
        })
        card.addView(TextView(this).apply {
            text = detail
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(5), 0, dp(8))
        })
        card.addView(TextView(this).apply {
            text = "Backend connection pending"
            textSize = 11f
            setTextColor(blue)
        })
        return card
    }

    private fun showNotice(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
