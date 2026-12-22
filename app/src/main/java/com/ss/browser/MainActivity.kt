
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
              * { box-sizing:border-box; }
              body { margin:0; overflow-x:hidden; font-family:Arial,sans-serif; background:radial-gradient(ellipse at 50% 15%,#123c76 0%,#101827 48%,#080d19 100%); color:white; min-height:100vh; display:flex; align-items:center; justify-content:center; position:relative; }
              body:before { content:"S S"; position:fixed; left:50%; top:48%; transform:translate(-50%,-50%) rotate(-13deg); font-size:clamp(150px,42vw,330px); font-weight:900; letter-spacing:-18px; color:rgba(90,190,255,.055); text-shadow:0 0 45px rgba(0,150,255,.16); white-space:nowrap; pointer-events:none; }
              body:after { content:""; position:fixed; width:78vw; height:78vw; max-width:520px; max-height:520px; border:1px solid rgba(49,180,255,.14); border-radius:50%; box-shadow:0 0 55px rgba(0,120,255,.08),inset 0 0 55px rgba(0,120,255,.06); pointer-events:none; }
              main { position:relative; z-index:1; width:88%; max-width:520px; text-align:center; padding:34px 20px; border:1px solid rgba(112,190,255,.2); border-radius:28px; background:linear-gradient(145deg,rgba(23,48,82,.72),rgba(9,17,32,.76)); box-shadow:0 22px 65px rgba(0,0,0,.35),inset 0 1px rgba(255,255,255,.08); }
              .mark { width:88px; height:88px; margin:0 auto 18px; display:grid; place-items:center; border-radius:25px; font-size:43px; font-weight:900; font-style:italic; letter-spacing:-8px; padding-right:7px; color:#fff; background:linear-gradient(145deg,#8be8ff,#0875e8 48%,#182d88); border:2px solid rgba(255,255,255,.55); box-shadow:0 9px 28px rgba(0,130,255,.38),inset 0 2px 5px rgba(255,255,255,.65); text-shadow:2px 3px 0 #16428a; }
              h1 { font-size:34px; margin:0 0 8px; letter-spacing:1px; text-shadow:0 2px 18px rgba(50,170,255,.45); }
              p { color:#aabbd2; margin:0 0 28px; }
              form { display:flex; gap:8px; }
              input { flex:1; min-width:0; padding:15px; border:1px solid rgba(125,190,255,.35); background:rgba(3,12,27,.8); color:white; border-radius:12px; font-size:16px; outline:none; }
              input::placeholder { color:#8b9bb1; }
              button { padding:0 18px; border:1px solid #74dfff; border-radius:12px; background:linear-gradient(135deg,#168bea,#253fba); color:white; font-weight:bold; box-shadow:0 5px 18px rgba(0,120,255,.3); }
              .sites { margin-top:28px; color:#cbd5e1; font-size:14px; line-height:2.2; }
              .tag { margin-top:22px; color:rgba(170,205,245,.5); font-size:10px; letter-spacing:4px; }
            </style></head><body><main>
              <div class="mark">SS</div><h1>S S BROWSER</h1><p>Your browser. Your world.</p>
              <form action="https://www.google.com/search" method="get">
                <input name="q" type="search" placeholder="Search anything..." autofocus>
                <button type="submit">SEARCH</button>
              </form>
              <div class="sites">Instagram · Facebook · YouTube · TikTok · Wikipedia</div><div class="tag">FAST • SECURE • PRIVATE</div>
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
                "https://www.google.com/search?q=" + Uri.encode(input)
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

        openHome()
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
