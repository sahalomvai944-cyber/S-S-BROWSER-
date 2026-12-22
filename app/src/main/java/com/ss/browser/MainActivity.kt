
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
            web.loadUrl("https://duckduckgo.com/")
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
