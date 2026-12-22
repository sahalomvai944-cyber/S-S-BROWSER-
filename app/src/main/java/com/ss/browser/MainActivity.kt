
package com.ss.browser

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.widget.*
import android.view.View
import android.graphics.Color

class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var address: EditText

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
        address.singleLine = true
        address.setTextColor(Color.BLACK)

        val go = Button(this)
        go.text = "GO"

        bar.addView(address, LinearLayout.LayoutParams(0, 55, 1f))
        bar.addView(go)

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()
        web.webChromeClient = WebChromeClient()

        go.setOnClickListener {
            var url = address.text.toString().trim()
            if (url.isEmpty()) return@setOnClickListener

            if (url.contains(" ") || !url.contains(".")) {
                url = "https://www.google.com/search?q=" +
                    android.net.Uri.encode(url)
            } else if (!url.startsWith("http")) {
                url = "https://$url"
            }

            web.loadUrl(url)
        }

        web.setOnLongClickListener {
            false
        }

        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.HORIZONTAL

        fun addButton(label: String, action: () -> Unit) {
            val button = Button(this)
            button.text = label
            button.setOnClickListener { action() }
            controls.addView(button, LinearLayout.LayoutParams(0, 55, 1f))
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
            web.loadUrl("https://www.google.com")
        }

        root.addView(bar)
        root.addView(controls)
        root.addView(
            web,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
        web.loadUrl("https://www.google.com")
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) {
            web.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
