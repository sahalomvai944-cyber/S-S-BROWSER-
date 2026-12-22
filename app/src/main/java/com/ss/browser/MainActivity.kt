package com.ss.browser

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var searchInput: EditText
    private lateinit var progress: View
    private lateinit var backButton: TextView
    private val prefs by lazy { getSharedPreferences("ss_browser", Context.MODE_PRIVATE) }
    private val bookmarks = mutableSetOf<String>()
    private val history = mutableListOf<String>()
    private val network = Executors.newSingleThreadExecutor()
    private var homeVisible = true
    private val searchEndpoint = "https://ss-browser-search.sahalomvai944.workers.dev/"

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun shape(color: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 18) =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke) }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER; includeFontPadding = false
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun action(value: String, description: String, click: () -> Unit) = label(value, 19f, Color.rgb(40,52,68)).apply {
        contentDescription = description
        background = shape(Color.rgb(245,247,250), Color.rgb(224,228,234), 15)
        setOnClickListener { click() }
    }

    private fun openHome() {
        homeVisible = true
        address.setText("")
        val html = """
        <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>
        *{box-sizing:border-box}body{margin:0;min-height:100vh;padding:30px 18px;font-family:Arial;color:#202124;background:#fff;display:flex;align-items:flex-start;justify-content:center}
        .wrap{width:100%;max-width:520px;text-align:center;padding:42px 18px 27px;background:#fff;animation:rise .35s ease-out}
        @keyframes rise{from{opacity:0;transform:translateY(14px)}to{opacity:1;transform:none}}
        .logo{width:64px;height:64px;margin:0 auto 18px;border-radius:20px;display:grid;place-items:center;font-size:29px;font-weight:900;letter-spacing:-5px;padding-right:5px;color:#fff;background:linear-gradient(145deg,#4285f4,#1765cc);box-shadow:0 5px 14px #1a73e833}
        h1{font-size:25px;letter-spacing:1px;margin:0 0 8px;color:#202124}p{margin:0 0 26px;color:#5f6368;font-size:14px}form{display:flex;gap:8px}
        input{width:100%;min-width:0;padding:16px 18px;border:1px solid #dadce0;border-radius:28px;background:#fff;color:#202124;font-size:16px;outline:none;box-shadow:0 1px 5px #00000012}
        button{border:0;border-radius:24px;padding:0 18px;color:#fff;font-weight:bold;background:#1a73e8}
        .tiles{display:flex;flex-wrap:wrap;justify-content:center;gap:9px;margin-top:25px}.tiles a{color:#d5e8fb;text-decoration:none;font-size:12px;padding:10px 12px;border:1px solid #a ad2ff29;border-radius:12px;background:#ffffff0e}
        .tag{margin-top:30px;color:#80868b;font-size:10px;letter-spacing:2px}
        </style></head><body><main class="wrap"><div class="logo">SS</div><h1>S S BROWSER</h1><p>Your browser. Your world.</p>
        <div class="tag">Enter a website address in the top bar, or search the web.</div>
        <div class="tiles"><a href="https://www.youtube.com">YouTube</a><a href="https://www.facebook.com">Facebook</a><a href="https://www.instagram.com">Instagram</a><a href="https://www.tiktok.com">TikTok</a><a href="https://web.telegram.org">Telegram</a><a href="https://www.wikipedia.org">Wikipedia</a></div><div class="tag">FAST • YOUR SPACE • YOUR CONTROL</div></main></body></html>
        """.replace("#a ad2ff29", "#aad2ff29").trimIndent()
        web.loadDataWithBaseURL("https://ssbrowser.local/", html, "text/html", "UTF-8", null)
        updateNavigation()
    }

    private fun openAddress(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        when {
            input.startsWith("https://") || input.startsWith("http://") -> loadWebsite(input)
            !input.contains(" ") && input.contains(".") -> loadWebsite("https://$input")
            else -> search(input)
        }
    }

    private fun loadWebsite(url: String) { homeVisible = false; web.loadUrl(url) }

    private fun escapeHtml(s: String) = s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;")

    private fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        homeVisible = false
        address.setText(q)
        progress.visibility = View.VISIBLE
        web.loadDataWithBaseURL("https://ssbrowser.local/", loadingHtml(q), "text/html", "UTF-8", null)
        network.execute {
            var conn: HttpURLConnection? = null
            try {
                val encoded = URLEncoder.encode(q, "UTF-8")
                conn = (URL(searchEndpoint + "?q=" + encoded).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"; connectTimeout = 15000; readTimeout = 20000
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (code !in 200..299) throw IllegalStateException("Search service returned HTTP $code")
                val results = JSONObject(body).optJSONObject("web")?.optJSONArray("results")
                val cards = StringBuilder()
                if (results != null) for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val title = item.optString("title", "Untitled result")
                    val link = item.optString("url", "")
                    val desc = item.optString("description", "")
                    if (link.startsWith("https://") || link.startsWith("http://")) {
                        val host = Uri.parse(link).host ?: ""
                        val origin = "https://" + host
                        cards.append("<article class='result'><div class='site'><span class='iconWrap'><img class='favicon' data-origin='")
                            .append(escapeHtml(origin)).append("' data-step='0' src='").append(escapeHtml("https://www.google.com/s2/favicons?domain=" + URLEncoder.encode(host.removePrefix("www."), "UTF-8") + "&sz=64"))
                            .append("' onerror=\"var p=['/favicon.png','/favicon.svg','/apple-touch-icon.png','/apple-touch-icon-precomposed.png'];var n=+(this.dataset.step||0);if(n<p.length){this.dataset.step=n+1;this.src=this.dataset.origin+p[n];}else{this.style.display='none';this.nextElementSibling.style.display='grid';}\"><span class='faviconFallback'>")
                            .append(escapeHtml(host.take(1).uppercase())).append("</span></span><span>")
                            .append(escapeHtml(host)).append("</span></div><a class='resultTitle' href='")                            .append(escapeHtml(link)).append("'>").append(escapeHtml(title))
                            .append("</a><p>").append(escapeHtml(desc)).append("</p></article>")
                    }
                }
                val page = resultsHtml(q, if (cards.isEmpty()) "<p class='empty'>No results found. Try another search.</p>" else cards.toString())
                runOnUiThread { progress.visibility = View.GONE; web.loadDataWithBaseURL("https://ssbrowser.local/", page, "text/html", "UTF-8", null) }
            } catch (e: Exception) {
                val msg = e.message ?: "Please try again."
                runOnUiThread { progress.visibility = View.GONE; web.loadDataWithBaseURL("https://ssbrowser.local/", errorHtml(q, msg), "text/html", "UTF-8", null) }
            } finally { conn?.disconnect() }
        }
    }

    private fun loadingHtml(q: String) = """
    <html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;background:#fff;color:#202124;font-family:Arial;padding:30px 20px}.box{max-width:650px;margin:12vh auto;padding:28px;border:1px solid #dadce0;border-radius:20px;background:#fff;text-align:center}p{color:#5f6368}</style></head>
    <body><div class="box"><h2>S S BROWSER</h2><p>Searching for “__QUERY__”...</p></div></body></html>
    """.trimIndent().replace("__QUERY__", escapeHtml(q))

    private fun resultsHtml(q: String, cards: String) = """
    <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>
    *{box-sizing:border-box}body{margin:0;background:#fff;color:#202124;font-family:Arial;padding:22px 16px 40px}
    .top{max-width:720px;margin:0 auto 20px}.brand{font-size:12px;letter-spacing:2px;color:#5f6368;font-weight:bold}.query{font-size:23px;margin:10px 0;overflow-wrap:anywhere}
    .result{max-width:720px;margin:0 auto 12px;padding:17px 4px;border-bottom:1px solid #e8eaed;background:#fff}
    .site{display:flex;align-items:center;gap:9px;color:#5f6368;font-size:12px;margin-bottom:9px}.iconWrap{width:24px;height:24px;position:relative;display:inline-grid;place-items:center;flex:0 0 24px}.favicon{width:22px;height:22px;border-radius:5px;background:#fff;object-fit:contain;padding:1px}.faviconFallback{display:none;position:absolute;inset:0;place-items:center;border-radius:6px;background:#e8f0fe;color:#1967d2;font-size:12px;font-weight:bold}.resultTitle{display:block;color:#1a0dab;font-size:17px;font-weight:500;text-decoration:none;line-height:1.4}.result p{font-size:13px;line-height:1.55;color:#4d5156;margin:9px 0 0}.empty{max-width:720px;margin:0 auto;color:#bdcde0}
    </style></head><body><header class="top"><div class="brand">S S BROWSER</div><h1 class="query">__QUERY__</h1></header>__CARDS__</body></html>
    """.trimIndent().replace("__QUERY__", escapeHtml(q)).replace("__CARDS__", cards)

    private fun errorHtml(q: String, error: String) = """
    <html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;background:#fff;color:#202124;font-family:Arial;padding:25px 18px}.box{max-width:650px;margin:8vh auto;padding:24px;border:1px solid #dadce0;border-radius:20px;background:#fff}p{color:#5f6368;line-height:1.5}</style></head>
    <body><div class="box"><b>S S BROWSER</b><h2>Search temporarily unavailable</h2><p>Query: __QUERY__</p><p>__ERROR__</p></div></body></html>
    """.trimIndent().replace("__QUERY__", escapeHtml(q)).replace("__ERROR__", escapeHtml(error))

    private fun updateNavigation() { if (::web.isInitialized) backButton.alpha = if (web.canGoBack()) 1f else .42f }

    private fun showMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Add bookmark").setOnMenuItemClickListener {
            val url = web.url ?: ""
            if (url.isNotBlank() && !url.startsWith("https://ssbrowser.local")) {
                bookmarks.add(url); prefs.edit().putStringSet("bookmarks", bookmarks).apply()
                Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show()
            }; true
        }
        menu.menu.add("Bookmarks").setOnMenuItemClickListener { if (bookmarks.isEmpty()) Toast.makeText(this,"No bookmarks yet",Toast.LENGTH_SHORT).show() else showSavedItems("Bookmarks",bookmarks.toList()); true }
        menu.menu.add("History").setOnMenuItemClickListener { if (history.isEmpty()) Toast.makeText(this,"No history yet",Toast.LENGTH_SHORT).show() else showSavedItems("History",history.reversed()); true }
        menu.menu.add("Share page").setOnMenuItemClickListener {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, web.url ?: "") }
            startActivity(Intent.createChooser(send,"Share page")); true
        }
        menu.menu.add("Clear history").setOnMenuItemClickListener { history.clear(); prefs.edit().remove("history").apply(); Toast.makeText(this,"History cleared",Toast.LENGTH_SHORT).show(); true }
        menu.show()
    }

    private fun showSavedItems(title: String, items: List<String>) {
        val shown = items.take(80)
        android.app.AlertDialog.Builder(this).setTitle(title).setItems(shown.toTypedArray()) { _, i -> openAddress(shown[i]) }.setNegativeButton("Close",null).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.WHITE; window.navigationBarColor = Color.WHITE; window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        history.addAll(prefs.getStringSet("history", emptySet()) ?: emptySet())
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12),dp(8),dp(12),dp(8)); setBackgroundColor(Color.WHITE) }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL; setPadding(dp(5),dp(8),dp(5),dp(10)) }
        val brand = label("SS",23f,Color.WHITE,true).apply { background = shape(Color.rgb(26,115,232),radius=13) }
        header.addView(brand,LinearLayout.LayoutParams(dp(48),dp(42)))
        header.addView(label("  S S BROWSER",17f,Color.rgb(32,33,36),true).apply { gravity = Gravity.CENTER_VERTICAL },LinearLayout.LayoutParams(0,dp(42),1f))
        header.addView(action("⋮","Browser menu") { showMenu(header) },LinearLayout.LayoutParams(dp(44),dp(42)))
        val addressRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12),0,dp(5),0); background = shape(Color.rgb(255,255,255),Color.rgb(218,220,224),24) }
        address = EditText(this).apply { hint = "Search or enter URL"; setSingleLine(true); textSize = 14f; setTextColor(Color.rgb(32,33,36)); setHintTextColor(Color.rgb(95,99,104)); setBackgroundColor(Color.TRANSPARENT); imeOptions = EditorInfo.IME_ACTION_GO; setPadding(dp(5),0,dp(5),0) }
        addressRow.addView(address,LinearLayout.LayoutParams(0,dp(50),1f))
        addressRow.addView(label("➜",20f,Color.WHITE,true).apply { background = shape(Color.rgb(26,115,232),radius=18); setOnClickListener { openAddress(address.text.toString()) } },LinearLayout.LayoutParams(dp(42),dp(40)))
        val searchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12),0,dp(6),0); background = shape(Color.WHITE,Color.rgb(218,220,224),25) }
        searchInput = EditText(this).apply {
            hint = "Search the web"; setSingleLine(true); textSize = 15f
            setTextColor(Color.rgb(32,33,36)); setHintTextColor(Color.rgb(95,99,104))
            setBackgroundColor(Color.TRANSPARENT); imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(4),0,dp(4),0)
        }
        searchRow.addView(searchInput, LinearLayout.LayoutParams(0,dp(50),1f))
        searchRow.addView(action("🎙","Voice search") {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search")
                }
                startActivityForResult(intent, 101)
            } catch (_: Exception) { Toast.makeText(this,"Voice search is unavailable",Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(dp(42),dp(42)))
        searchRow.addView(action("▣","Choose an image") {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            try { startActivityForResult(Intent.createChooser(intent,"Choose image"),102) }
            catch (_: Exception) { Toast.makeText(this,"No image picker found",Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(dp(42),dp(42)))
        searchInput.setOnEditorActionListener { _,id,_ ->
            if (id == EditorInfo.IME_ACTION_SEARCH || id == EditorInfo.IME_ACTION_DONE || id == EditorInfo.IME_ACTION_GO) {
                search(searchInput.text.toString()); true
            } else false
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0,dp(9),0,dp(9)) }
        fun addControl(t: String,d: String,cb: () -> Unit): TextView { val v=action(t,d,cb); controls.addView(v,LinearLayout.LayoutParams(0,dp(43),1f).apply { marginStart=dp(3); marginEnd=dp(3) }); return v }
        backButton = addControl("‹","Back") { if (web.canGoBack()) web.goBack() }
        addControl("›","Forward") { if (web.canGoForward()) web.goForward() }
        addControl("↻","Reload") { if (homeVisible) openHome() else web.reload() }
        addControl("⌂","Home") { openHome() }
        addControl("☆","Bookmark and menu") { showMenu(controls) }
        progress = View(this).apply { setBackgroundColor(Color.rgb(55,170,255)); visibility=View.GONE }
        web = WebView(this).apply {
            setBackgroundColor(Color.WHITE); settings.javaScriptEnabled=true; settings.domStorageEnabled=true
            settings.javaScriptCanOpenWindowsAutomatically=false; settings.setSupportMultipleWindows(false)
            settings.loadsImagesAutomatically=true; settings.useWideViewPort=true; settings.loadWithOverviewMode=true
            settings.setSupportZoom(true); settings.builtInZoomControls=true; settings.displayZoomControls=false
        }
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web,true)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return true
                if (uri.scheme == "ssbrowser" && uri.host == "search") { search(Uri.decode(uri.path?.removePrefix("/") ?: "")); return true }
                val u = uri.toString()
                return !(u.startsWith("https://") || u.startsWith("http://"))
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view,url)
                if (!url.isNullOrBlank() && !url.startsWith("https://ssbrowser.local") && (url.startsWith("https://") || url.startsWith("http://"))) {
                    address.setText(url); history.remove(url); history.add(url); while(history.size>100) history.removeAt(0)
                    prefs.edit().putStringSet("history",history.toSet()).apply(); homeVisible=false
                }
                updateNavigation()
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, value: Int) {
                progress.visibility=if(value in 1..99) View.VISIBLE else View.GONE
                progress.layoutParams=progress.layoutParams.apply { width=resources.displayMetrics.widthPixels*value/100 }
            }
        }
        web.setDownloadListener(DownloadListener { url,ua,_,mime,_ ->
            try {
                val req=DownloadManager.Request(Uri.parse(url)).setMimeType(mime).addRequestHeader("User-Agent",ua)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,"SS_"+System.currentTimeMillis())
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                Toast.makeText(this,"Download started",Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(this,"Could not start download",Toast.LENGTH_SHORT).show() }
        })
        address.setOnEditorActionListener { _,id,_ -> if(id==EditorInfo.IME_ACTION_GO || id==EditorInfo.IME_ACTION_DONE){openAddress(address.text.toString());true}else false }
        root.addView(addressRow); root.addView(searchRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)).apply { topMargin = dp(8) }); root.addView(header); root.addView(controls)
        root.addView(progress,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(2)))
        root.addView(web,LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f))
        setContentView(root); openHome()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        if (requestCode == 101) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) { searchInput.setText(spoken); search(spoken) }
        } else if (requestCode == 102) {
            val uri = data?.data
            if (uri != null) {
                val share = Intent(Intent.ACTION_SEND).apply { type = "image/*"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                startActivity(Intent.createChooser(share, "Search or open image with"))
            }
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() { if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed() }

    override fun onDestroy() { network.shutdownNow(); if (::web.isInitialized) web.destroy(); super.onDestroy() }
}
