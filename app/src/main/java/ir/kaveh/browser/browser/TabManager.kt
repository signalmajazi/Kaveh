package ir.kaveh.browser.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Environment
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import ir.kaveh.browser.App
import ir.kaveh.browser.data.AdBlocker
import ir.kaveh.browser.data.DownloadItem
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.tor.TorSecurityLevel
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrowserTab(
    val id: String,
    val isPrivate: Boolean,
    val webView: WebView,
) {
    var title by mutableStateOf("")
    var url by mutableStateOf("")
    var isTorSpace by mutableStateOf(false)
}

/**
 * Owns WebView instances and tab state. One shared [WebView] engine per tab; tabs stay alive
 * while the user moves between Compose screens because the WebView objects live here.
 */
class TabManager(private val activity: Activity) {

    val tabs = mutableStateListOf<BrowserTab>()

    var activeTabId by mutableStateOf<String?>(null)
        private set

    var progress by mutableStateOf(0)

    var pageError by mutableStateOf<String?>(null)

    var blockedAds by mutableStateOf(0)

    private var counter = 0
    private val defaultUserAgent: String = WebSettings.getDefaultUserAgent(activity)

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId }

    // ------------------------------------------------------------------ tab lifecycle

    @SuppressLint("SetJavaScriptEnabled")
    fun newTab(url: String? = null, isPrivate: Boolean = false, select: Boolean = true): BrowserTab {
        val id = "tab-${++counter}"
        // Always give WebView a light-mode context so pages (Google/Bing/etc.) request their light
        // theme via prefers-color-scheme instead of turning black on phones using night mode.
        val lightContext = runCatching {
            val config = Configuration(activity.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
            ContextThemeWrapper(
                activity.createConfigurationContext(config),
                android.R.style.Theme_DeviceDefault_Light_NoActionBar,
            )
        }.getOrElse { activity }
        val webView = WebView(lightContext)
        webView.setBackgroundColor(Color.WHITE)
        val tab = BrowserTab(id, isPrivate, webView)
        tab.isTorSpace = App.tor.isArmed
        configure(webView, tab)
        tabs.add(tab)
        if (select) {
            activeTabId = id
            pageError = null
        }
        if (App.tor.isBlocking) {
            // Fail closed: never start a direct request while the Tor space is not connected.
            pageError = "فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد."
            applyPagePolicy(webView, "")
        } else {
            val target = if (url.isNullOrBlank()) App.store.searchEngine().homeUrl else url
            if (App.parental.isBlocked(target)) {
                pageError = "این نشانی توسط کنترل والدین مسدود شده است."
                applyPagePolicy(webView, "")
            } else {
                applyPagePolicy(webView, target)
                webView.loadUrl(target)
            }
        }
        return tab
    }

    fun selectTab(id: String) {
        if (tabs.any { it.id == id }) {
            activeTabId = id
            pageError = null
            progress = 100
        }
    }

    fun closeTab(id: String) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        detachAndDestroy(tab)
        if (tab.isPrivate) clearPrivateArtifacts()
        tabs.remove(tab)
        if (activeTabId == id) activeTabId = tabs.lastOrNull()?.id
        if (tabs.isEmpty()) {
            activeTabId = null
            progress = 0
            pageError = null
        }
    }

    fun closeAll() {
        tabs.toList().forEach { detachAndDestroy(it) }
        tabs.clear()
        activeTabId = null
        progress = 0
        pageError = null
    }

    /** Used when the Tor space is switched off: close its tabs and wipe browsing state. */
    fun closeAllAndClear() {
        closeAll()
        clearWebViewData()
    }

    private fun detachAndDestroy(tab: BrowserTab) {
        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
        runCatching {
            tab.webView.stopLoading()
            tab.webView.clearHistory()
            tab.webView.destroy()
        }
    }

    // ------------------------------------------------------------------ navigation

    fun navigate(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return
        if (App.tor.isBlocking) {
            pageError = "فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد."
            return
        }
        val url = UrlUtils.normalize(text, App.store.searchEngine().searchUrl)
        if (url.isBlank()) return
        if (UrlUtils.isOnion(url) && App.tor.power != TorPower.CONNECTED) {
            pageError = "برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید."
            return
        }
        if (App.parental.isBlocked(url)) {
            pageError = "این نشانی توسط کنترل والدین مسدود شده است."
            return
        }
        val tab = activeTab
        if (tab == null) {
            newTab(url)
            return
        }
        pageError = null
        applyPagePolicy(tab.webView, url)
        tab.webView.loadUrl(url)
    }

    fun goBack() {
        val w = activeTab?.webView ?: return
        if (w.canGoBack()) w.goBack()
    }

    fun goForward() {
        val w = activeTab?.webView ?: return
        if (w.canGoForward()) w.goForward()
    }

    fun canGoBack(): Boolean = activeTab?.webView?.canGoBack() == true

    fun canGoForward(): Boolean = activeTab?.webView?.canGoForward() == true

    fun reload() {
        pageError = null
        activeTab?.webView?.reload()
    }

    fun stopLoading() {
        activeTab?.webView?.stopLoading()
    }

    // ------------------------------------------------------------------ page settings

    @SuppressLint("SetJavaScriptEnabled")
    fun applyPagePolicy(webView: WebView, url: String) {
        val s = webView.settings
        s.userAgentString = if (App.store.desktopMode) DESKTOP_UA else defaultUserAgent
        if (App.tor.isArmed) {
            when (App.tor.securityLevel) {
                TorSecurityLevel.STANDARD -> {
                    s.javaScriptEnabled = true
                    s.loadsImagesAutomatically = true
                }
                TorSecurityLevel.SAFER -> {
                    s.javaScriptEnabled = url.startsWith("https://", ignoreCase = true)
                    s.loadsImagesAutomatically = true
                }
                TorSecurityLevel.SAFEST -> {
                    s.javaScriptEnabled = false
                    s.loadsImagesAutomatically = false
                }
            }
        } else {
            s.javaScriptEnabled = true
            s.loadsImagesAutomatically = !App.store.dataSaver
        }
    }

    fun applySettingsToAll() {
        tabs.forEach { applyPagePolicy(it.webView, it.url) }
        tabs.forEach { it.webView.reload() }
    }

    // ------------------------------------------------------------------ data cleanup

    fun clearWebViewData() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.removeSessionCookies(null)
            cm.flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    private fun clearPrivateArtifacts() {
        runCatching {
            CookieManager.getInstance().removeSessionCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    // ------------------------------------------------------------------ find in page

    fun findInPage(text: String) {
        val w = activeTab?.webView ?: return
        if (text.isBlank()) w.clearMatches() else w.findAllAsync(text)
    }

    fun findNext(forward: Boolean) {
        activeTab?.webView?.findNext(forward)
    }

    fun clearFind() {
        activeTab?.webView?.clearMatches()
    }

    // ------------------------------------------------------------------ reader mode

    /**
     * Extracts the visible readable text of the active page with a small DOM script. Returns an
     * empty string when JavaScript is disabled (e.g. Tor SAFEST) or when extraction fails.
     */
    fun extractArticle(onResult: (title: String, text: String) -> Unit) {
        val w = activeTab?.webView
        if (w == null || !w.settings.javaScriptEnabled) {
            onResult("", "")
            return
        }
        val script = """
            (function(){
              try {
                var root = document.querySelector('article') || document.querySelector('main') || document.body;
                if (!root) return JSON.stringify({t: document.title || '', x: ''});
                var clone = root.cloneNode(true);
                var junk = clone.querySelectorAll('script,style,nav,footer,header,aside,form,noscript,iframe,svg,button');
                for (var i = 0; i < junk.length; i++) { junk[i].remove(); }
                var text = (clone.innerText || clone.textContent || '')
                  .replace(/[ \t]+/g, ' ')
                  .replace(/\n{3,}/g, '\n\n')
                  .trim();
                if (text.length > 30000) text = text.substring(0, 30000);
                return JSON.stringify({t: document.title || '', x: text});
              } catch (e) {
                return JSON.stringify({t: '', x: ''});
              }
            })()
        """.trimIndent()
        runCatching {
            w.evaluateJavascript(script) { raw ->
                val result = runCatching {
                    val decoded = org.json.JSONArray("[$raw]").optString(0)
                    val obj = org.json.JSONObject(decoded)
                    obj.optString("t") to obj.optString("x")
                }.getOrDefault("" to "")
                onResult(result.first, result.second)
            }
        }.onFailure { onResult("", "") }
    }

    // ------------------------------------------------------------------ screenshot

    fun captureScreenshot(): String? {
        val w = activeTab?.webView ?: return null
        if (w.width <= 0 || w.height <= 0) return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(w.width, w.height, Bitmap.Config.ARGB_8888)
            w.draw(Canvas(bitmap))
            val base = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: activity.filesDir
            val dir = File(base, "Kaveh")
            if (!dir.exists()) dir.mkdirs()
            val name = "kaveh-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.png"
            val out = File(dir, name)
            FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            out.absolutePath
        }.getOrNull()
    }

    // ------------------------------------------------------------------ WebView wiring

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(webView: WebView, tab: BrowserTab) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = defaultUserAgent
        }

        // Keep pages light and Chrome-like: disable algorithmic darkening / force dark.
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, false)
            }
        }
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(webView.settings, WebSettingsCompat.FORCE_DARK_OFF)
            }
        }

        webView.webViewClient = object : WebViewClient() {

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                if (!App.store.adBlockEnabled) return null
                val host = request.url?.host
                AdBlocker.ensureLoaded(activity)
                if (AdBlocker.isBlockedHost(host)) {
                    activity.runOnUiThread { blockedAds += 1 }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: ""
                if (scheme == "http" || scheme == "https") {
                    if (!request.isForMainFrame) return false
                    val target = uri.toString()
                    if (App.tor.isBlocking) {
                        pageError = "فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد."
                        return true
                    }
                    if (UrlUtils.isOnion(target) && App.tor.power != TorPower.CONNECTED) {
                        pageError = "برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید."
                        return true
                    }
                    if (App.parental.isBlocked(target)) {
                        pageError = "این نشانی توسط کنترل والدین مسدود شده است."
                        return true
                    }
                    return false
                }
                if (scheme == "about" || scheme == "data" || scheme == "javascript" ||
                    scheme == "blob" || scheme == "file"
                ) {
                    return false
                }
                if (!request.isForMainFrame) return true
                return try {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (t: Throwable) {
                    true
                }
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                tab.url = url ?: tab.url
                if (tab.id == activeTabId) pageError = null
                applyPagePolicy(view, url ?: "")
            }

            override fun onPageFinished(view: WebView, url: String?) {
                val current = url ?: return
                tab.url = current
                if (tab.title.isBlank()) tab.title = view.title ?: current
                if (!tab.isPrivate && !tab.isTorSpace && !App.tor.isArmed) {
                    App.store.addHistory(tab.title, current)
                }
                if (tab.id == activeTabId) progress = 100
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (!request.isForMainFrame) return
                if (tab.id != activeTabId) return
                pageError = if (App.tor.isArmed) {
                    "اتصال از مسیر تور برقرار نشد. وضعیت فضای تور را بررسی کنید."
                } else {
                    "بارگذاری صفحه ممکن نشد: ${error.description}"
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                if (tab.id == activeTabId) {
                    pageError = "گواهی امنیتی این سایت معتبر نیست؛ برای امنیت شما بارگذاری متوقف شد."
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (tab.id == activeTabId) progress = newProgress
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) tab.title = title
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            startDownload(url, userAgent, contentDisposition, mimetype)
        }
    }

    private fun startDownload(
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimetype: String?,
    ) {
        if (App.tor.isArmed) {
            toast("در فضای تور دانلود غیرفعال است تا ترافیک از مسیر تور خارج نشود.")
            return
        }
        if (url.startsWith("data:") || url.startsWith("blob:")) {
            toast("این نوع دانلود پشتیبانی نمی‌شود.")
            return
        }
        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimetype)
                addRequestHeader("User-Agent", userAgent)
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                setTitle(fileName)
                setDescription("دانلود کاوه")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            App.store.addDownload(DownloadItem(id, fileName, url))
            toast("دانلود شروع شد: $fileName")
        }.onFailure {
            toast("شروع دانلود ممکن نشد.")
        }
    }

    private fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Safari/537.36"
    }
}
