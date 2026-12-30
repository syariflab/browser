package com.litebrowser.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_TABS = 5
private const val MAX_HISTORY = 100
private const val DEFAULT_HOME = "https://www.google.com"

class MainActivity : Activity() {
    private val tabs = mutableListOf<WebView>()
    private var current = 0
    private val web get() = tabs[current]
    private val prefs by lazy { getSharedPreferences("lite", MODE_PRIVATE) }
    private val homepage get() = prefs.getString("home", DEFAULT_HOME) ?: DEFAULT_HOME

    private lateinit var container: FrameLayout
    private lateinit var address: EditText
    private lateinit var titleView: TextView
    private lateinit var progress: ProgressBar

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(R.layout.main)
        container = findViewById(R.id.container)
        address = findViewById(R.id.address)
        titleView = findViewById(R.id.title)
        progress = findViewById(R.id.progress)

        address.setOnEditorActionListener { _, action, event ->
            val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN
            if (action == EditorInfo.IME_ACTION_GO || enter) {
                UrlUtil.toUrl(address.text.toString())?.let { open(it) }
                true
            } else false
        }
        click(R.id.back) { if (web.canGoBack()) web.goBack() }
        click(R.id.forward) { if (web.canGoForward()) web.goForward() }
        click(R.id.refresh) { web.reload() }
        click(R.id.home) { open(homepage) }
        click(R.id.tabs) { showTabs() }
        click(R.id.menu) { showMenu(it) }

        val saved = state?.getStringArrayList("urls")
        if (saved.isNullOrEmpty()) {
            addTab(linkFrom(intent) ?: homepage)
        } else {
            saved.forEach { addTab(it) }
            show((state?.getInt("current") ?: 0).coerceIn(0, tabs.lastIndex))
        }
    }

    private fun click(id: Int, action: (View) -> Unit) =
        findViewById<View>(id).setOnClickListener(action)

    private fun linkFrom(i: Intent?) = i?.dataString?.takeIf { UrlUtil.isWeb(it) }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val url = linkFrom(intent) ?: return
        if (tabs.size < MAX_TABS) addTab(url) else open(url)
    }

    private fun open(url: String) {
        address.clearFocus()
        getSystemService(InputMethodManager::class.java)
            .hideSoftInputFromWindow(address.windowToken, 0)
        web.loadUrl(url)
        web.requestFocus()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun newWebView(): WebView {
        val view = WebView(this)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = false
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                if (UrlUtil.isWeb(uri.toString())) return false
                if (uri.scheme in listOf("tel", "mailto", "geo", "market") && request.hasGesture()) openExternal(uri)
                return true
            }

            override fun onPageStarted(v: WebView, url: String, favicon: Bitmap?) = refreshBar(v)
            override fun doUpdateVisitedHistory(v: WebView, url: String, isReload: Boolean) = refreshBar(v)

            override fun onPageFinished(v: WebView, url: String) {
                refreshBar(v)
                if (UrlUtil.isWeb(url)) addHistory(url, v.title ?: url)
            }

            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                val i = tabs.indexOf(v)
                if (i < 0) return true
                val url = v.url ?: homepage
                destroy(v)
                tabs[i] = newWebView().apply { loadUrl(url) }
                if (i == current) show(i)
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, value: Int) {
                if (v !== tabs.getOrNull(current)) return
                progress.progress = value
                progress.visibility = if (value < 100) View.VISIBLE else View.INVISIBLE
            }

            override fun onReceivedTitle(v: WebView, t: String?) = refreshBar(v)
        }
        return view
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi yang bisa membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshBar(v: WebView) {
        if (v !== tabs.getOrNull(current)) return
        titleView.text = v.title
        if (!address.hasFocus()) address.setText(v.url)
    }

    private fun addTab(url: String) {
        val view = newWebView()
        tabs.add(view)
        show(tabs.lastIndex)
        view.loadUrl(url)
    }

    private fun show(index: Int) {
        tabs.getOrNull(current)?.onPause()
        current = index
        container.removeAllViews()
        container.addView(web)
        web.onResume()
        address.clearFocus()
        progress.progress = web.progress
        progress.visibility = if (web.progress in 1..99) View.VISIBLE else View.INVISIBLE
        refreshBar(web)
    }

    private fun destroy(v: WebView) {
        container.removeView(v)
        v.stopLoading()
        v.destroy()
    }

    private fun closeTab() {
        destroy(tabs.removeAt(current))
        if (tabs.isEmpty()) {
            current = 0
            addTab(homepage)
        } else {
            show(current.coerceAtMost(tabs.lastIndex))
        }
    }

    private fun showTabs() {
        val names = tabs.mapIndexed { i, v ->
            (if (i == current) "● " else "") + (v.title?.takeIf { it.isNotBlank() } ?: v.url ?: "Tab baru")
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Tab (${tabs.size}/$MAX_TABS)")
            .setItems(names) { _, i -> show(i) }
            .setPositiveButton("Tab baru") { _, _ ->
                if (tabs.size < MAX_TABS) addTab(homepage)
                else Toast.makeText(this, "Maksimal $MAX_TABS tab", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Tutup tab ini") { _, _ -> closeTab() }
            .show()
    }

    private fun showMenu(anchor: View) {
        PopupMenu(this, anchor).apply {
            menu.add("Riwayat").setOnMenuItemClickListener { showHistory(); true }
            menu.add("Atur beranda").setOnMenuItemClickListener { editHomepage(); true }
            show()
        }
    }

    private fun history() = JSONArray(prefs.getString("history", "[]"))

    private fun addHistory(url: String, name: String) {
        val old = history()
        val out = JSONArray().put(JSONObject().put("u", url).put("t", name))
        for (i in 0 until old.length()) {
            val item = old.getJSONObject(i)
            if (out.length() < MAX_HISTORY && item.getString("u") != url) out.put(item)
        }
        prefs.edit().putString("history", out.toString()).apply()
    }

    private fun showHistory() {
        val data = history()
        val items = List(data.length()) { data.getJSONObject(it) }
        val builder = AlertDialog.Builder(this).setTitle("Riwayat").setNegativeButton("Tutup", null)
        if (items.isEmpty()) {
            builder.setMessage("Belum ada riwayat")
        } else {
            val names = items.map { it.getString("t") + "\n" + it.getString("u").take(60) }.toTypedArray()
            builder.setItems(names) { _, i -> open(items[i].getString("u")) }
            builder.setNeutralButton("Hapus semua") { _, _ -> prefs.edit().remove("history").apply() }
        }
        builder.show()
    }

    private fun editHomepage() {
        val input = EditText(this).apply {
            setSingleLine()
            setText(homepage)
        }
        AlertDialog.Builder(this)
            .setTitle("Alamat beranda")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val url = UrlUtil.toUrl(input.text.toString()) ?: DEFAULT_HOME
                prefs.edit().putString("home", url).apply()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    @SuppressLint("MissingSuperCall", "GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            web.canGoBack() -> web.goBack()
            tabs.size > 1 -> closeTab()
            else -> finish()
        }
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putStringArrayList("urls", ArrayList(tabs.map { it.url ?: homepage }))
        out.putInt("current", current)
    }

    override fun onPause() {
        web.onPause()
        web.pauseTimers()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.resumeTimers()
        web.onResume()
    }

    override fun onDestroy() {
        tabs.forEach { destroy(it) }
        tabs.clear()
        super.onDestroy()
    }
}
