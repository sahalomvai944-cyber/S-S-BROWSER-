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
import android.app.AlertDialog
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : Activity() {
    private val navy = Color.rgb(10, 25, 61)
    private val blue = Color.rgb(20, 105, 240)
    private val ink = Color.rgb(28, 39, 58)
    private val muted = Color.rgb(105, 119, 143)
    private val ownerEmail = "sahalomvai944@gmail.com"
    private lateinit var auth: FirebaseAuth
    private val googleRequestCode = 7104
    private var signingIn = false
    private val firestore by lazy { FirebaseFirestore.getInstance() }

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
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            minHeight = dp(50)
            elevation = dp(3).toFloat()
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setTextColor(if (primary) Color.WHITE else navy)
            background = rounded(if (primary) blue else Color.rgb(232, 240, 253), 16)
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
        setPadding(dp(24), dp(24), dp(24), dp(24))
        setBackgroundColor(Color.rgb(247, 250, 255))
    }

    private fun showWelcome(message: String? = null) {
        signingIn = false
        val root = base()
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_owner_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "S S BROWSER OWNER premium logo"
        }
        root.addView(logo, LinearLayout.LayoutParams(dp(126), dp(126)))
        root.addView(text("S S BROWSER OWNER", 23f, navy, true).apply {
            setPadding(0, dp(4), 0, dp(2))
        })
        root.addView(text("YOUR BROWSER  ·  YOUR CONTROL", 10f, muted, true).apply { letterSpacing = .13f })
        root.addView(TextView(this), LinearLayout.LayoutParams(1, dp(26)))
        root.addView(text("Owner access", 25f, ink, true))
        root.addView(text("Sign in with the authorized Owner Google account.", 14f, muted).apply {
            setPadding(0, dp(8), 0, dp(18))
        })
        if (!message.isNullOrBlank()) {
            root.addView(TextView(this).apply {
                text = message
                textSize = 12f
                setTextColor(Color.rgb(164, 48, 48))
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = rounded(Color.rgb(255, 238, 238), 12)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        }
        root.addView(button(if (signingIn) "Opening Google…" else "Continue with Google", true) {
            startGoogleSignIn()
        }, LinearLayout.LayoutParams(-1, dp(56)))
        root.addView(button("Username & Password (coming soon)") {
            showNotice("Username and password login is not connected yet. Please use Google sign-in.")
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })
        root.addView(text("Only the configured Super Owner account can enter.", 11f, muted).apply {
            setPadding(0, dp(22), 0, 0)
        })
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        })
    }

    private fun startGoogleSignIn() {
        if (signingIn) return
        signingIn = true
        try {
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestIdToken(getString(R.string.default_web_client_id))
                .build()
            startActivityForResult(GoogleSignIn.getClient(this, options).signInIntent, googleRequestCode)
        } catch (e: Exception) {
            showWelcome("Google setup error: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    @Deprecated("Deprecated by Android, retained for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != googleRequestCode) return

        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                showWelcome("Google returned no ID token. Check the Web OAuth client in Firebase.")
                return
            }
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(this) { result ->
                    if (!result.isSuccessful) {
                        showWelcome("Firebase login failed: ${result.exception?.localizedMessage ?: "Unknown error"}")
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
        } catch (e: ApiException) {
            val reason = when (e.statusCode) {
                12501 -> "Google sign-in was cancelled (status 12501). If you did not cancel, check the Android SHA-1 certificate in Firebase."
                10 -> "Developer configuration error (status 10). Add this APK's SHA-1 certificate to Firebase Project settings."
                7 -> "Network error. Check your internet connection and try again."
                12500 -> "Google sign-in failed (status 12500). Verify the OAuth consent screen and Firebase Google provider."
                else -> "Google sign-in error ${e.statusCode}: ${e.status.statusMessage ?: e.localizedMessage}"
            }
            showWelcome(reason)
        } catch (e: Exception) {
            showWelcome("Sign-in error: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    private fun showDashboard() {
        val currentEmail = auth.currentUser?.email ?: ownerEmail
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
            setBackgroundColor(Color.rgb(247, 250, 255))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_owner_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(72), dp(72)))
        header.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text("S S BROWSER OWNER", 19f, navy, true).apply { gravity = Gravity.START })
            addView(text("SUPER OWNER CONTROL CENTER", 10f, muted, true).apply { gravity = Gravity.START })
        })
        page.addView(header)
        page.addView(text("Signed in: $currentEmail", 12f, blue).apply { setPadding(0, dp(10), 0, dp(18)) })
        val backendStatus = TextView(this).apply {
            text = "Connecting to secure settings…"
            textSize = 12f
            setTextColor(Color.rgb(126, 78, 0))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(255, 246, 224), 12)
        }
        page.addView(backendStatus)
        page.addView(text("Management", 18f, ink, true).apply {
            gravity = Gravity.START
            setPadding(0, dp(20), 0, dp(10))
        })
        page.addView(dashboardCard("Browser identity", "App name, logo, theme and homepage"))
        page.addView(button("Change browser name") { editBrowserName() },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        page.addView(button("Turn maintenance mode ON / OFF") { toggleMaintenanceMode() },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        page.addView(button("Refresh database status") { refreshSettings(backendStatus) },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Branding & appearance", "Browser logo, theme colour and homepage"))
        page.addView(button("Change logo image URL") { editConfigField("logo_url", "Change browser logo", "https://... image URL") },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        page.addView(button("Change homepage URL") { editConfigField("homepage_url", "Change homepage", "https://...") },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) })
        page.addView(button("Change theme colour") { editConfigField("theme_color", "Change theme colour", "#1769E8") },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Search & navigation", "Search service endpoint and browser navigation"))
        page.addView(button("Change search service URL") { editConfigField("search_endpoint", "Change search service URL", "https://...") },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Updates & announcements", "Publish a notice for supported browser versions"))
        page.addView(button("Publish announcement") { editConfigField("announcement", "Publish announcement", "Write a message for browser users") },
            LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Features & permissions", "Remote feature controls for supported browser versions"))
        page.addView(button("Tabs: ON / OFF") { toggleConfigFlag("feature_tabs_enabled", "Tabs") }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        page.addView(button("Downloads: ON / OFF") { toggleConfigFlag("feature_downloads_enabled", "Downloads") }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        page.addView(button("Voice search: ON / OFF") { toggleConfigFlag("feature_voice_search_enabled", "Voice search") }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        page.addView(button("Incognito: ON / OFF") { toggleConfigFlag("feature_incognito_enabled", "Incognito") }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Users & diagnostics", "Opt-in anonymous usage totals and crash diagnostics. No browsing history or passwords."))
        page.addView(button("Enable / disable anonymous diagnostics") { toggleConfigFlag("telemetry_enabled", "Anonymous diagnostics", false) }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        page.addView(button("View user & crash report summary") { showDiagnosticsSummary() }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        page.addView(dashboardCard("Security & system", "Super Owner access, backend health and system safeguards."))
        page.addView(button("Check security & backend") { checkSecurityStatus() }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(7) })
        page.addView(button("Review Super Owner account") { showNotice("Authorized Owner: " + (auth.currentUser?.email ?: ownerEmail)) }, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(14) })
        refreshSettings(backendStatus)
        page.addView(button("Sign out") {
            auth.signOut()
            GoogleSignIn.getClient(this, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
            showWelcome()
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(18) })
        setContentView(ScrollView(this).apply { addView(page) })
    }


    private fun toggleConfigFlag(field: String, label: String, defaultValue: Boolean = true) {
        val ref = firestore.collection("browser_config").document("settings")
        ref.get().addOnSuccessListener { doc ->
            val next = !(doc.getBoolean(field) ?: defaultValue)
            ref.set(mapOf(field to next), com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener { showNotice(label + " is now " + if (next) "ON." else "OFF.") }
                .addOnFailureListener { showNotice("Could not update " + label + ": " + it.localizedMessage) }
        }.addOnFailureListener { showNotice("Could not read setting: " + it.localizedMessage) }
    }

    private fun showDiagnosticsSummary() {
        firestore.collection("browser_stats").document("summary").get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) showNotice("No reports yet. Usage and crash reports will appear after the opt-in browser telemetry update.")
                else showNotice("Active users: " + (doc.getLong("active_users") ?: 0L) + " | Crash reports: " + (doc.getLong("crash_reports") ?: 0L))
            }
            .addOnFailureListener { showNotice("Diagnostics unavailable: " + it.localizedMessage) }
    }

    private fun checkSecurityStatus() {
        firestore.collection("browser_config").document("settings").get()
            .addOnSuccessListener { doc ->
                val mode = if (doc.getBoolean("maintenance_mode") == true) "ON" else "OFF"
                showNotice("Backend reachable. Maintenance mode: " + mode + ". Owner account: " + (auth.currentUser?.email ?: "signed out"))
            }
            .addOnFailureListener { showNotice("Backend check failed: " + it.localizedMessage) }
    }

    private fun refreshSettings(status: TextView) {
        status.text = "Connecting to Firestore…"
        firestore.collection("browser_config").document("settings").get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    status.text = "Database connected, but browser_config/settings was not found."
                    return@addOnSuccessListener
                }
                val name = doc.getString("browser_name") ?: "Not set"
                val maintenance = doc.getBoolean("maintenance_mode") ?: false
                status.text = "Firestore connected ✓\nBrowser: " + name + "\nMaintenance mode: " + (if (maintenance) "ON" else "OFF")
                status.setTextColor(Color.rgb(20, 115, 70))
                status.background = rounded(Color.rgb(229, 248, 238), 12)
            }
            .addOnFailureListener { error ->
                status.text = "Database connection failed: " + (error.localizedMessage ?: "Check Firestore Rules and internet.")
                status.setTextColor(Color.rgb(164, 48, 48))
            }
    }

    private fun editBrowserName() {
        val field = EditText(this).apply {
            setText("S S BROWSER")
            setSelection(text.length)
            hint = "Browser name"
        }
        AlertDialog.Builder(this)
            .setTitle("Change browser name")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val value = field.text.toString().trim()
                if (value.isBlank()) {
                    showNotice("Browser name cannot be empty.")
                } else {
                    firestore.collection("browser_config").document("settings")
                        .update("browser_name", value)
                        .addOnSuccessListener { showNotice("Browser name saved to Firestore.") }
                        .addOnFailureListener { showNotice("Save failed: " + it.localizedMessage) }
                }
            }.show()
    }

    private fun editConfigField(fieldName: String, title: String, hintText: String) {
        val ref = firestore.collection("browser_config").document("settings")
        ref.get().addOnSuccessListener { doc ->
            val current = doc.getString(fieldName).orEmpty()
            val input = EditText(this).apply {
                hint = hintText
                setText(current)
                setSelection(text.length)
                setPadding(dp(16), dp(12), dp(16), dp(12))
                if (fieldName == "announcement") minLines = 3
                inputType = if (fieldName == "announcement")  textInputType() else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            }
            AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save") { _, _ ->
                    val value = input.text.toString().trim()
                    if (fieldName != "announcement" && value.isBlank()) {
                        showNotice("This field cannot be empty.")
                        return@setPositiveButton
                    }
                    if (fieldName.endsWith("_url") || fieldName == "search_endpoint") {
                        val parsed = android.net.Uri.parse(value)
                        if (parsed.scheme != "https" || parsed.host.isNullOrBlank()) {
                            showNotice("Please enter a valid HTTPS URL.")
                            return@setPositiveButton
                        }
                    }
                    if (fieldName == "theme_color" && !value.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                        showNotice("Use a colour like #1769E8.")
                        return@setPositiveButton
                    }
                    ref.set(mapOf(fieldName to value), com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener { showNotice("Saved. Browser clients will apply this after their remote-config update.") }
                        .addOnFailureListener { showNotice("Save failed: " + it.localizedMessage) }
                }.show()
        }.addOnFailureListener { showNotice("Could not load current value: " + it.localizedMessage) }
    }

    private fun textInputType(): Int =
        android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE

    private fun toggleMaintenanceMode() {
        val ref = firestore.collection("browser_config").document("settings")
        ref.get().addOnSuccessListener { doc ->
            if (!doc.exists()) {
                showNotice("Settings document was not found.")
                return@addOnSuccessListener
            }
            val next = !(doc.getBoolean("maintenance_mode") ?: false)
            ref.update("maintenance_mode", next)
                .addOnSuccessListener { showNotice("Maintenance mode is now " + (if (next) "ON." else "OFF.")) }
                .addOnFailureListener { showNotice("Update failed: " + it.localizedMessage) }
        }.addOnFailureListener { showNotice("Could not read settings: " + it.localizedMessage) }
    }

    private fun dashboardCard(title: String, detail: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(Color.WHITE, 16)
            elevation = dp(2).toFloat()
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
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(10)
        card.layoutParams = params
        return card
    }

    private fun showNotice(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
