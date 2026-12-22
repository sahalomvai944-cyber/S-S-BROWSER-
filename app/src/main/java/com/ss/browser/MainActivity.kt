
package com.ss.browser

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.widget.*
import android.graphics.Color
import android.view.ViewGroup
import android.net.Uri
import android.webkit.CookieManager

class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var address: EditText

    private fun openHome() {
        address.setText("")
        val html = """
            <!doctype html>
            <html><head>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
              body { margin:0; font-family:Arial,sans-serif; background:#101827; color:white; min-height:100vh; display:flex; align-items:center; justify-content:center; }
              main { width:88%; max-width:520px; text-align:center; }
              h1 { font-size:38px; margin:0 0 8px; letter-spacing:1px; }
              p { color:#aab6c8; margin:0 0 28px; }
              form { display:flex; gap:8px; }
              input { flex:1; min-width:0; padding:15px; border:0; border-radius:12px; font-size:16px; }
              button { padding:0 18px; border:0; border-radius:12px; background:#2f80ed; color:white; font-weight:bold; }
              .sites { margin-top:28px; color:#cbd5e1; font-size:14px; line-height:2.2; }
            </style></head><body><main>
              <h1>S S BROWSER</h1><p>Your browser. Your world.</p>
              <form action="https://duckduckgo.com/" method="get">
                <input name="q" type="search" placeholder="Search anything..." autofocus>
                <button type="submit">SEARCH</button>
              </form>
              <div class="sites">Instagram · Facebook · YouTube · TikTok · Wikipedia</div>
            </main></body></html>
        """.trimIndent()
        web.loadDataWithBaseURL("https://ssbrowser.local/", html, "text/html", "UTF-8", null)
    }

    private fun openAddress(text: String) {
        val input = text.trim()
        if (input.isEmpty()) return

        val sites = mapOf(
            "instagram" to "https://www.instagram.com",
            "facebook" to "https://www.facebook.com",
            "youtube" to "https://www.youtube.com",
            "tiktok" to "https://www.tiktok.com",
            "telegram" to "https://web.telegram.org",
            "whatsapp" to "https://web.whatsapp.com",
            "google" to "https://www.google.com",
            "wikipedia" to "https://www.wikipedia.org"
        )

        val name = input.lowercase()

        val url = when {
            sites.containsKey(name) -> sites[name]!!
            input.startsWith("https://") ||
                input.startsWith("http://") -> input
            !input.contains(" ") && input.contains(".") ->
                "https://$input"
            else ->
                "https://duckduckgo.com/?q=" + Uri.encode(input)
        }

        web.loadUrl(url)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.WHITE)

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setPadding(5, 8, 5, 8)

        address = EditText(this)
        address.hint = "Search or enter website"
        address.setSingleLine(true)
        address.setTextColor(Color.BLACK)

        val go = Button(this)
        go.text = "GO"

        bar.addView(
            address,
            LinearLayout.LayoutParams(0, 55, 1f)
        )
        bar.addView(go)

        web = WebView(this)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.javaScriptCanOpenWindowsAutomatically = false
        web.settings.setSupportMultipleWindows(false)

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(web, true)

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return true

                return !(
                    url.startsWith("https://") ||
                    url.startsWith("http://")
                )
            }

            override fun onPageFinished(
                view: WebView?,
                url: String?
            ) {
                super.onPageFinished(view, url)
                if (!url.isNullOrEmpty()) {
                    address.setText(url)
                }
            }
        }

        web.webChromeClient = WebChromeClient()

        go.setOnClickListener {
            openAddress(address.text.toString())
        }

        address.setOnEditorActionListener { _, _, _ ->
            openAddress(address.text.toString())
            true
        }

        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.HORIZONTAL

        fun addButton(label: String, action: () -> Unit) {
            val button = Button(this)
            button.text = label
            controls.addView(
                button,
                LinearLayout.LayoutParams(0, 55, 1f)
            )
            button.setOnClickListener { action() }
        }

        addButton("←") {
            if (web.canGoBack()) web.goBack()
        }

        addButton("→") {
            if (web.canGoForward()) web.goForward()
        }

        addButton("↻") {
            web.reload()
        }

        addButton("⌂") {
            openHome()
        }

        root.addView(bar)
        root.addView(controls)

        root.addView(
            web,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)

        web.loadUrl("https://duckduckgo.com/")
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) {
            web.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
