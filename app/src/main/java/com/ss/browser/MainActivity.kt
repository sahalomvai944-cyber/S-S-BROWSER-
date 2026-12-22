package com.ss.browser

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var progress: View
    private lateinit var backButton: TextView
    private lateinit var forwardButton: TextView
    private val prefs by lazy { getSharedPreferences("ss_browser", Context.MODE_PRIVATE) }
    private val bookmarks = mutableSetOf<String>()
    private val history = mutableListOf<String>()
    private var homeVisible = true

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            includeFontPadding = false
        }
    }

    private fun action(text: String, description: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            contentDescription = description
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(224, 239, 255))
            background = shape(Color.rgb(27, 43, 66), Color.rgb(55, 82, 116), 15)
            setOnClickListener { onClick() }
        }
    }

    private fun openHome() {
        homeVisible = true
        address.setText("")
        val html = """
            <!doctype html><html><head>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
              *{box-sizing:border-box} body{margin:0;min-height:100vh;padding:42px 20px 30px;font-family:Arial,sans-serif;color:#edf6ff;background:radial-gradient(ellipse at 50% 5%,#1b4777 0%,#101d31 45%,#080e19 100%);display:flex;align-items:center;justify-content:center;overflow-x:hidden}
              body:before{content:"S S";position:fixed;left:50%;top:48%;transform:translate(-50%,-50%) rotate(-12deg);font-size:42vw;font-weight:900;letter-spacing:-18px;color:rgba(125,190,255,.035);pointer-events:none;white-space:nowrap}
              .wrap{position:relative;width:100%;max-width:520px;text-align:center;padding:34px 22px 27px;border:1px solid rgba(173,220,255,.24);border-radius:30px;background:linear-gradient(145deg,rgba(255,255,255,.13),rgba(255,255,255,.035));box-shadow:0 25px 70px rgba(0,0,0,.4),inset 0 1px rgba(255,255,255,.2);backdrop-filter:blur(18px)}
              .logo{width:82px;height:82px;margin:0 auto 20px;border-radius:25px;display:grid;place-items:center;font-size:40px;font-weight:900;font-style:italic;letter-spacing:-7px;padding-right:7px;background:linear-gradient(145deg,#b9f2ff,#1889ee 48%,#1a367f);border:1px solid rgba(255,255,255,.7);box-shadow:0 12px 28px rgba(0,120,255,.38),inset 0 2px 7px rgba(255,255,255,.7);text-shadow:2px 3px 0 #16428a}
              h1{font-size:28px;letter-spacing:1.5px;margin:0 0 8px} p{margin:0 0 26px;color:#a9bfd8;font-size:14px}
              form{display:flex;gap:8px}input{width:100%;min-width:0;padding:15px 16px;border:1px solid rgba(165,211,255,.3);border-radius:15px;background:rgba(4,13,26,.72);color:white;font-size:16px;outline:none}input::placeholder{color:#91a8c2}
              button{border:1px solid rgba(176,229,255,.6);border-radius:14px;padding:0 17px;color:white;font-weight:bold;background:linear-gradient(135deg,#168fe9,#3153bd);box-shadow:0 7px 20px rgba(0,105,255,.25)}
              .tiles{display:flex;flex-wrap:wrap;justify-content:center;gap:9px;margin-top:25px}.tiles a{color:#d5e8fb;text-decoration:none;font-size:12px;padding:10px 12px;border:1px solid rgba(170,210,255,.16);border-radius:12px;background:rgba(255,255,255,.055)}
              .tag{margin-top:25px;color:#7795b5;font-size:10px;letter-spacing:3px}
            </style></head><body><main class="wrap"><div class="logo">SS</div><h1>S S BROWSER</h1><p>Your browser. Your world.</p>
            <form action="https://www.google.com/search" method="get"><input name="q" type="search" placeholder="Search or enter a website"><button type="submit">GO</button></form>
            <div class="tiles"><a href="https://www.youtube.com">YouTube</a><a href="https://www.facebook.com">Facebook</a><a href="https://www.instagram.com">Instagram</a><a href="https://www.tiktok.com">TikTok</a><a href="https://web.telegram.org">Telegram</a><a href="https://www.wikipedia.org">Wikipedia</a></div>
            <div class="tag">FAST • YOUR SPACE • YOUR CONTROL</div></main></body></html>
        """.trimIndent()
        web.loadDataWithBaseURL("https://ssbrowser.local/", html, "text/html", "UTF-8", null)
        updateNavigation()
    }

    private fun openAddress(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        homeVisible = false
        val known = mapOf(
            "youtube" to "https://www.youtube.com", "facebook" to "https://www.facebook.com",
            "instagram" to "https://www.instagram.com", "tiktok" to "https://www.tiktok.com",
            "telegram" to "https://web.telegram.org", "whatsapp" to "https://web.whatsapp.com",
            "wikipedia" to "https://www.wikipedia.org"
        )
        val value = input.lowercase()
        val url = when {
            known.containsKey(value) -> known[value]!!
            input.startsWith("https://") || input.startsWith("http://") -> input
            !input.contains(" ") && input.contains(".") -> "https://$input"
            else -> "https://www.google.com/search?q=" + Uri.encode(input)
        }
        web.loadUrl(url)
    }

    private fun updateNavigation() {
        if (!::web.isInitialized) return
        backButton.alpha = if (web.canGoBack()) 1f else .42f
        forwardButton.alpha = if (web.canGoForward()) 1f else .42f
    }

    private fun showMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Add bookmark").setOnMenuItemClickListener {
            val url = web.url ?: ""
            if (url.isNotBlank() && !url.startsWith("https://ssbrowser.local")) {
                bookmarks.add(url)
                prefs.edit().putStringSet("bookmarks", bookmarks).apply()
                Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show()
            }
            true
        }
        menu.menu.add("Bookmarks").setOnMenuItemClickListener {
            if (bookmarks.isEmpty()) Toast.makeText(this, "No bookmarks yet", Toast.LENGTH_SHORT).show()
            else showSavedItems("Bookmarks", bookmarks.toList())
            true
        }
        menu.menu.add("History").setOnMenuItemClickListener {
            if (history.isEmpty()) Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show()
            else showSavedItems("History", history.reversed())
            true
        }
        menu.menu.add("Share page").setOnMenuItemClickListener {
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, web.url ?: "")
            }
            startActivity(android.content.Intent.createChooser(send, "Share page"))
            true
        }
        menu.menu.add("Clear history").setOnMenuItemClickListener {
            history.clear()
            prefs.edit().remove("history").apply()
            Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show()
            true
        }
        menu.show()
    }

    private fun showSavedItems(title: String, items: List<String>) {
        val dialog = android.app.AlertDialog.Builder(this).setTitle(title)
        val shown = items.take(80)
        dialog.setItems(shown.toTypedArray()) { _, which -> openAddress(shown[which]) }
        dialog.setNegativeButton("Close", null).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 15, 27)
        window.navigationBarColor = Color.rgb(8, 15, 27)
        window.decorView.systemUiVisibility = 0

        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        history.addAll(prefs.getStringSet("history", emptySet()) ?: emptySet())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(8, 15, 27))
        }

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(8), dp(5), dp(10))
        }
        val brand = label("SS", 23f, Color.rgb(119, 205, 255), true)
        brand.background = shape(Color.rgb(24, 67, 112), Color.rgb(75, 153, 218), 13)
        header.addView(brand, LinearLayout.LayoutParams(dp(48), dp(42)))
        val name = label("  S S BROWSER", 17f, Color.WHITE, true).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(name, LinearLayout.LayoutParams(0, dp(42), 1f))
        val menuButton = action("⋮", "Browser menu") { showMenu(menuButtonAnchor) }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(44), dp(42)))
        val menuButtonAnchor = menuButton

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(5), 0)
            background = shape(Color.rgb(24, 37, 55), Color.rgb(53, 78, 107), 18)
        }
        address = EditText(this).apply {
            hint = "Search or enter website"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(139, 160, 185))
            setBackgroundColor(Color.TRANSPARENT)
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(5), 0, dp(5), 0)
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, dp(50), 1f))
        val go = label("➜", 20f, Color.WHITE, true).apply {
            background = shape(Color.rgb(30, 112, 190), radius = 14)
            setOnClickListener { openAddress(address.text.toString()) }
        }
        addressRow.addView(go, LinearLayout.LayoutParams(dp(42), dp(40)))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, dp(9))
        }
        fun addControl(text: String, desc: String, callback: () -> Unit): TextView {
            val item = action(text, desc, callback)
            controls.addView(item, LinearLayout.LayoutParams(0, dp(43), 1f).apply {
                marginStart = dp(3); marginEnd = dp(3)
            })
            return item
        }
        backButton = addControl("‹", "Back") { if (web.canGoBack()) web.goBack() }
        forwardButton = addControl("›", "Forward") { if (web.canGoForward()) web.goForward() }
        addControl("↻", "Reload") { if (homeVisible) openHome() else web.reload() }
        addControl("⌂", "Home") { openHome() }
        addControl("☆", "Bookmark and menu") { showMenu(itAnchor) }
        val itAnchor = controls.getChildAt(controls.childCount - 1)

        progress = View(this).apply {
            setBackgroundColor(Color.rgb(55, 170, 255))
            visibility = View.GONE
        }
        web = WebView(this).apply {
            setBackgroundColor(Color.rgb(8, 15, 27))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return true
                return !(url.startsWith("https://") || url.startsWith("http://"))
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (!url.isNullOrBlank() && !url.startsWith("https://ssbrowser.local")) {
                    val display = if (url.contains("google.com/search")) {
                        Uri.parse(url).getQueryParameter("q") ?: url
                    } else url
                    address.setText(display)
                    history.remove(url)
                    history.add(url)
                    while (history.size > 100) history.removeAt(0)
                    prefs.edit().putStringSet("history", history.toSet()).apply()
                    homeVisible = false
                }
                updateNavigation()
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                progress.layoutParams = progress.layoutParams.apply { width = (resources.displayMetrics.widthPixels * newProgress / 100) }
            }
        }
        web.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            try {
                val request = DownloadManager.Request(Uri.parse(url))
                    .setMimeType(mimeType)
                    .addRequestHeader("User-Agent", userAgent)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "SS_" + System.currentTimeMillis())
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Could not start download", Toast.LENGTH_SHORT).show()
            }
        })

        address.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                openAddress(address.text.toString())
                true
            } else false
        }

        root.addView(header)
        root.addView(addressRow)
        root.addView(controls)
        root.addView(progress, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)))
        root.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        openHome()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
