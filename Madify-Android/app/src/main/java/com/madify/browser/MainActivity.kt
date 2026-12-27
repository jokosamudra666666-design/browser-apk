package com.madify.browser

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var meterApiBtn: Button
    private lateinit var urlInput: EditText
    private lateinit var tabCountBtn: Button
    private lateinit var menuBtn: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var contentContainer: FrameLayout
    private lateinit var homeContainer: FrameLayout
    private lateinit var kawahHidupView: KawahHidupView
    private lateinit var homeTitle: TextView

    private val tabs = mutableListOf<BrowserTab>()
    private var activeTabIndex = 0
    private var nextTabId = 1L
    private var forceDarkPages = true

    private val bookmarks = mutableListOf<Pair<String, String>>()
    private val history = mutableListOf<Pair<String, String>>()

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateMemoryMeter()
            expireBaraTabs()
            handler.postDelayed(this, 3000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        applyTheme(ThemeManager.current())

        val initialUrl = intent?.dataString
        createTab(url = initialUrl ?: "", isBara = false)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val tab = currentTab()
                val wv = tab?.webView
                if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else if (tab != null && tab.url.isNotEmpty()) {
                    goHome()
                } else {
                    finish()
                }
            }
        })

        handler.post(ticker)
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        tabs.forEach { it.webView?.destroy() }
        super.onDestroy()
    }

    private fun buildUi() {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top toolbar
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 12)
        }

        meterApiBtn = Button(this).apply {
            text = "🔥 --MB"
            textSize = 11f
            setPadding(16, 4, 16, 4)
            setOnClickListener { sleepOtherTabs() }
        }

        urlInput = EditText(this).apply {
            hint = getString(R.string.search_hint)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 14f
            setPadding(24, 12, 24, 12)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 12
                marginEnd = 12
            }
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_GO ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                ) {
                    loadInputUrl(text.toString())
                    true
                } else false
            }
        }

        tabCountBtn = Button(this).apply {
            text = "1"
            textSize = 12f
            setOnClickListener { showTabSwitcher() }
        }

        menuBtn = Button(this).apply {
            text = "⋮"
            textSize = 16f
            setOnClickListener { showMainMenu() }
        }

        topBar.addView(meterApiBtn)
        topBar.addView(urlInput)
        topBar.addView(tabCountBtn)
        topBar.addView(menuBtn)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 6)
        }

        // Content container (holds Kawah Hidup home + active WebView)
        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        homeContainer = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        kawahHidupView = KawahHidupView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        homeTitle = TextView(this).apply {
            text = "MADIFY\nKawah Hidup"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL or Gravity.TOP
            ).apply { topMargin = 120 }
        }

        homeContainer.addView(kawahHidupView)
        homeContainer.addView(homeTitle)
        contentContainer.addView(homeContainer)

        // Bottom navigation bar
        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 8)
        }

        fun navButton(label: String, onClick: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClick() }
            }
        }

        bottomBar.addView(navButton("◀") { currentTab()?.webView?.takeIf { it.canGoBack() }?.goBack() })
        bottomBar.addView(navButton("▶") { currentTab()?.webView?.takeIf { it.canGoForward() }?.goForward() })
        bottomBar.addView(navButton("🌋") { goHome() })
        bottomBar.addView(navButton("↻") { currentTab()?.webView?.reload() })
        bottomBar.addView(navButton("🔥+") { showNewBaraDialog() })

        rootLayout.addView(topBar)
        rootLayout.addView(progressBar)
        rootLayout.addView(contentContainer)
        rootLayout.addView(bottomBar)

        setContentView(rootLayout)
    }

    private fun applyTheme(theme: MadifyTheme) {
        rootLayout.setBackgroundColor(theme.background)
        topBar.setBackgroundColor(theme.surface)
        bottomBar.setBackgroundColor(theme.surface)
        urlInput.setTextColor(theme.textPrimary)
        urlInput.setHintTextColor(theme.textSecondary)
        urlInput.setBackgroundColor(theme.background)
        meterApiBtn.setTextColor(theme.accent)
        tabCountBtn.setTextColor(theme.textPrimary)
        menuBtn.setTextColor(theme.textPrimary)
        window.statusBarColor = theme.surface
        window.navigationBarColor = theme.surface
    }

    private fun currentTab(): BrowserTab? = tabs.getOrNull(activeTabIndex)

    private fun createTab(url: String = "", isBara: Boolean = false, baraMinutes: Int = 15) {
        val expireAt = if (isBara) System.currentTimeMillis() + baraMinutes * 60_000L else 0L
        val tab = BrowserTab(
            id = nextTabId++,
            title = if (isBara) "Tab Bara" else "Beranda",
            url = url,
            isBara = isBara,
            baraExpireAtMs = expireAt
        )
        tabs.add(tab)
        switchToTab(tabs.lastIndex)
        if (url.isNotEmpty()) {
            loadInputUrl(url)
        }
    }

    private fun switchToTab(index: Int) {
        if (index !in tabs.indices) return
        activeTabIndex = index
        val tab = tabs[index]
        tab.isSleeping = false

        // Remove any existing WebView from contentContainer (keep homeContainer at index 0)
        for (i in contentContainer.childCount - 1 downTo 1) {
            contentContainer.removeViewAt(i)
        }

        if (tab.url.isEmpty()) {
            homeContainer.visibility = View.VISIBLE
            urlInput.setText("")
        } else {
            homeContainer.visibility = View.GONE
            val wv = tab.webView ?: createWebViewForTab(tab).also {
                tab.webView = it
                it.loadUrl(tab.url)
            }
            contentContainer.addView(
                wv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            urlInput.setText(tab.url)
        }
        tabCountBtn.text = if (tab.isBara) "🔥${tabs.size}" else "${tabs.size}"
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebViewForTab(tab: BrowserTab): WebView {
        return WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

            if (tab.isBara) {
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, forceDarkPages)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                    if (AdBlocker.isBlocked(reqUrl)) {
                        return AdBlocker.emptyResponse()
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                    super.onPageFinished(view, loadedUrl)
                    tab.url = loadedUrl ?: tab.url
                    tab.title = view?.title ?: tab.url
                    if (tab == currentTab()) {
                        urlInput.setText(tab.url)
                    }
                    if (!tab.isBara && !loadedUrl.isNullOrBlank()) {
                        history.add(0, (tab.title to loadedUrl))
                        if (history.size > 100) history.removeAt(history.lastIndex)
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    if (tab != currentTab()) return
                    if (newProgress in 1..99) {
                        progressBar.visibility = View.VISIBLE
                        progressBar.progress = newProgress
                    } else {
                        progressBar.visibility = View.GONE
                    }
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimetype)
                    addRequestHeader("User-Agent", userAgent)
                    addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url))
                    setTitle(URLUtil.guessFileName(url, contentDisposition, mimetype))
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        URLUtil.guessFileName(url, contentDisposition, mimetype)
                    )
                }
                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                Toast.makeText(this@MainActivity, "Mengunduh berkas…", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadInputUrl(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=" + URLEncoder.encode(trimmed, "UTF-8")
        }
        val tab = currentTab() ?: return
        tab.url = target
        switchToTab(activeTabIndex)
        tab.webView?.loadUrl(target)
    }

    private fun goHome() {
        val tab = currentTab() ?: return
        tab.url = ""
        tab.title = if (tab.isBara) "Tab Bara" else "Beranda"
        switchToTab(activeTabIndex)
    }

    private fun sleepOtherTabs() {
        var slept = 0
        tabs.forEachIndexed { idx, tab ->
            if (idx != activeTabIndex && tab.webView != null) {
                tab.webView?.destroy()
                tab.webView = null
                tab.isSleeping = true
                slept++
            }
        }
        updateMemoryMeter()
        Toast.makeText(this, "Meter Api: $slept tab ditidurkan", Toast.LENGTH_SHORT).show()
    }

    private fun updateMemoryMeter() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val runtime = Runtime.getRuntime()
        val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).toInt().coerceAtLeast(12)
        meterApiBtn.text = "🔥 ${usedMb}MB"
        val ratio = (usedMb / 256f).coerceIn(0.1f, 1.0f)
        kawahHidupView.memoryRatio = ratio
    }

    private fun expireBaraTabs() {
        val now = System.currentTimeMillis()
        val expiredIndices = tabs.mapIndexedNotNull { idx, tab ->
            if (tab.isBara && now >= tab.baraExpireAtMs) idx else null
        }
        if (expiredIndices.isEmpty()) return

        for (idx in expiredIndices.reversed()) {
            tabs[idx].webView?.clearHistory()
            tabs[idx].webView?.clearCache(true)
            tabs[idx].webView?.destroy()
            tabs.removeAt(idx)
        }
        if (tabs.isEmpty()) {
            createTab()
        } else {
            activeTabIndex = activeTabIndex.coerceIn(0, tabs.lastIndex)
            switchToTab(activeTabIndex)
        }
        Toast.makeText(this, "Tab Bara kedaluwarsa & ditutup otomatis", Toast.LENGTH_SHORT).show()
    }

    private fun showNewBaraDialog() {
        val options = arrayOf("5 menit", "15 menit", "30 menit", "60 menit")
        val minutes = intArrayOf(5, 15, 30, 60)
        AlertDialog.Builder(this)
            .setTitle("Buka Tab Bara (Privat Otomatis)")
            .setItems(options) { _, which ->
                createTab(isBara = true, baraMinutes = minutes[which])
            }
            .show()
    }

    private fun showTabSwitcher() {
        val labels = tabs.mapIndexed { idx, tab ->
            val prefix = if (idx == activeTabIndex) "● " else ""
            val bara = if (tab.isBara) " [🔥 ${tab.remainingBaraMinutes()}m]" else ""
            val sleep = if (tab.isSleeping) " (Tidur)" else ""
            "$prefix${tab.title}$bara$sleep"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Daftar Tab (${tabs.size})")
            .setItems(labels) { _, which -> switchToTab(which) }
            .setPositiveButton("+ Tab Biasa") { _, _ -> createTab() }
            .setNeutralButton("+ Tab Bara") { _, _ -> showNewBaraDialog() }
            .show()
    }

    private fun showMainMenu() {
        val adStatus = if (AdBlocker.enabled) "ON" else "OFF"
        val darkStatus = if (forceDarkPages) "ON" else "OFF"
        val items = arrayOf(
            "Tema (${ThemeManager.current().name})",
            "Pemblokir Iklan ($adStatus)",
            "Gelapkan Situs ($darkStatus)",
            "Simpan Bookmark",
            "Lihat Bookmark (${bookmarks.size})",
            "Riwayat (${history.size})",
            "Terjemahkan Halaman"
        )
        AlertDialog.Builder(this)
            .setTitle("Madify")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> showThemePicker()
                    1 -> {
                        AdBlocker.enabled = !AdBlocker.enabled
                        Toast.makeText(this, "Pemblokir Iklan: ${if (AdBlocker.enabled) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
                    }
                    2 -> {
                        forceDarkPages = !forceDarkPages
                        currentTab()?.webView?.reload()
                    }
                    3 -> {
                        val tab = currentTab()
                        if (tab != null && tab.url.isNotEmpty()) {
                            bookmarks.add(tab.title to tab.url)
                            Toast.makeText(this, "Bookmark disimpan", Toast.LENGTH_SHORT).show()
                        }
                    }
                    4 -> showUrlListDialog("Bookmark", bookmarks)
                    5 -> showUrlListDialog("Riwayat", history)
                    6 -> {
                        val url = currentTab()?.url
                        if (!url.isNullOrEmpty()) {
                            val translateUrl = "https://translate.google.com/translate?sl=auto&tl=id&u=" +
                                URLEncoder.encode(url, "UTF-8")
                            loadInputUrl(translateUrl)
                        }
                    }
                }
            }
            .show()
    }

    private fun showThemePicker() {
        val names = ThemeManager.themes.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Tema (12 Tema)")
            .setItems(names) { _, which ->
                applyTheme(ThemeManager.select(which))
            }
            .show()
    }

    private fun showUrlListDialog(title: String, list: List<Pair<String, String>>) {
        if (list.isEmpty()) {
            Toast.makeText(this, "$title kosong", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = list.map { "${it.first}\n${it.second}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(labels) { _, which -> loadInputUrl(list[which].second) }
            .show()
    }
}
