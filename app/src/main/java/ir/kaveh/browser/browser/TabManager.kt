package ir.kaveh.browser.browser

import ir.kaveh.browser.ui.i18n.tr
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
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView.HitTestResult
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
    /** Tab group this tab belongs to, or null when the tab is ungrouped. */
    var groupId by mutableStateOf<String?>(null)
    /** Parent tab when this tab is nested inside another tab, or null for a top-level tab. */
    var parentId by mutableStateOf<String?>(null)
    /** True while the local Chrome-like new tab / search page is shown instead of a WebView page. */
    var isNewTabPage by mutableStateOf(false)
    /** Pinned tabs stay at the top of the tab switcher and cannot be closed by "close all". */
    var pinned by mutableStateOf(false)
    /** Sleeping tabs are paused in the background to save memory and battery until reopened. */
    var isSleeping by mutableStateOf(false)
}

/** Chrome-like tab group: a named, colored and collapsible container for tabs. */
data class TabGroup(
    val id: String,
    val name: String,
    val colorIndex: Int = 0,
    val collapsed: Boolean = false,
)

/**
 * A link (or image) the user long-pressed on a page, or received from another app. The link
 * action menu shows quick actions for it instead of the default WebView context menu.
 */
data class LinkTarget(
    val url: String,
    val text: String = "",
    val isImage: Boolean = false,
    val imageUrl: String? = null,
    /** True when the link arrived from another app through a share/open intent. */
    val fromExternalApp: Boolean = false,
)

/** Snapshot kept after closing a regular tab so the user can undo the close. */
data class ClosedTab(
    val title: String,
    val url: String,
    val groupId: String?,
    val groupName: String?,
    val groupColorIndex: Int?,
    val parentId: String?,
    val isNewTabPage: Boolean,
)

/**
 * Owns WebView instances and tab state. One shared [WebView] engine per tab; tabs stay alive
 * while the user moves between Compose screens because the WebView objects live here.
 */
class TabManager(private val activity: Activity) {

    val tabs = mutableStateListOf<BrowserTab>()

    val groups = mutableStateListOf<TabGroup>()

    var activeTabId by mutableStateOf<String?>(null)
        private set

    var progress by mutableStateOf(0)

    var pageError by mutableStateOf<String?>(null)

    var blockedAds by mutableStateOf(0)

    /** Google search URLs that already failed once and were retried on Bing (loop guard). */
    private val googleFallbacks = mutableSetOf<String>()

    /** Last regular tab that was closed, for the "undo close" bar in the tab switcher. */
    var lastClosed by mutableStateOf<ClosedTab?>(null)
        private set

    /** Link/image currently shown in the link action menu, or null when it is closed. */
    var linkMenuTarget by mutableStateOf<LinkTarget?>(null)
        private set

    /** External link waiting to be opened from a VIEW/SEND intent, consumed by the UI. */
    var pendingExternalLink by mutableStateOf<String?>(null)
        private set

    /** Whether the pending external link should open the link action menu first. */
    var pendingExternalLinkMenu by mutableStateOf(false)
        private set

    /** Small cached preview bitmaps (by tab id) used by the Chrome-style tab grid. */
    private val previews = mutableMapOf<String, Bitmap>()

    private var counter = 0
    private var groupCounter = 0
    private val defaultUserAgent: String = WebSettings.getDefaultUserAgent(activity)

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId }

    // ------------------------------------------------------------------ tab lifecycle

    @SuppressLint("SetJavaScriptEnabled")
    fun newTab(
        url: String? = null,
        isPrivate: Boolean = false,
        select: Boolean = true,
        groupId: String? = null,
        parentId: String? = null,
    ): BrowserTab {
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
        val parent = parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
        // Private tabs never join a regular tab group, whichever caller passes one.
        val resolvedGroup = if (isPrivate) null else groupId ?: parent?.groupId
        if (resolvedGroup != null && groups.any { it.id == resolvedGroup }) {
            tab.groupId = resolvedGroup
            setGroupCollapsed(resolvedGroup, false)
        }
        if (parent != null) {
            tab.parentId = parent.id
        }
        configure(webView, tab)
        tabs.add(tab)
        if (select) {
            activeTabId = id
            pageError = null
            progress = 100
        }
        if (App.tor.isBlocking) {
            // Fail closed: never start a direct request while the Tor space is not connected.
            pageError = tr("فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد.", "Tor space is not connected; loading stopped to prevent leaks.")
            applyPagePolicy(webView, "")
        } else if (url.isNullOrBlank()) {
            // New tabs open the built-in Chrome-like search page instead of an external site.
            tab.isNewTabPage = true
            applyPagePolicy(webView, "")
        } else {
            val target = url
            if (App.parental.isBlocked(target)) {
                pageError = tr("این نشانی توسط کنترل والدین مسدود شده است.", "This address is blocked by parental controls.")
                applyPagePolicy(webView, "")
            } else {
                tab.isNewTabPage = false
                applyPagePolicy(webView, target)
                webView.loadUrl(target)
            }
        }
        return tab
    }

    /** Opens [url] as a child tab nested under [parentId] (and inherits the parent's group). */
    fun openChildTab(url: String, parentId: String? = activeTabId): BrowserTab {
        val parent = parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
        return newTab(url = url, groupId = parent?.groupId, parentId = parent?.id)
    }

    fun selectTab(id: String) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        tab.groupId?.let { gid -> setGroupCollapsed(gid, false) }
        linkMenuTarget = null
        wakeTab(tab)
        activeTabId = id
        pageError = null
        progress = 100
    }

    /** Pins or unpins a tab (pinned tabs sort first in the tab switcher). */
    fun togglePinned(id: String) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        tab.pinned = !tab.pinned
    }

    /** Puts an inactive tab to sleep: its WebView is paused until the user opens it again. */
    fun sleepTab(id: String): Boolean {
        val tab = tabs.firstOrNull { it.id == id } ?: return false
        if (id == activeTabId || tab.pinned || tab.isSleeping) return false
        runCatching {
            tab.webView.stopLoading()
            tab.webView.onPause()
        }
        tab.isSleeping = true
        previews.remove(tab.id)
        return true
    }

    /** Puts every inactive, unpinned tab to sleep. Returns how many tabs were put to sleep. */
    fun sleepBackgroundTabs(): Int {
        var count = 0
        tabs.toList().forEach { tab ->
            if (tab.id != activeTabId && !tab.pinned && !tab.isSleeping) {
                runCatching {
                    tab.webView.stopLoading()
                    tab.webView.onPause()
                }
                tab.isSleeping = true
                previews.remove(tab.id)
                count += 1
            }
        }
        return count
    }

    private fun wakeTab(tab: BrowserTab) {
        if (!tab.isSleeping) return
        tab.isSleeping = false
        runCatching { tab.webView.onResume() }
    }

    // ------------------------------------------------------------------ link action menu

    /** Called from MainActivity when another app opens or shares a link with Kaveh. */
    fun receiveExternalLink(url: String, showMenu: Boolean) {
        if (url.isBlank()) return
        pendingExternalLink = url
        pendingExternalLinkMenu = showMenu
    }

    /** Returns (url, showMenu) once and clears the pending external link. */
    fun consumeExternalLink(): Pair<String, Boolean>? {
        val url = pendingExternalLink ?: return null
        val showMenu = pendingExternalLinkMenu
        pendingExternalLink = null
        pendingExternalLinkMenu = false
        return url to showMenu
    }

    fun showLinkMenu(target: LinkTarget) {
        linkMenuTarget = target
    }

    fun dismissLinkMenu() {
        linkMenuTarget = null
    }

    /** Opens [url] as a background tab (no tab switch) in the active tab's group, if any. */
    fun openLinkInBackground(url: String, groupId: String? = activeTab?.groupId): BrowserTab =
        newTab(url = url, select = false, groupId = groupId)

    /** Opens [url] in a fresh colored tab group and returns the group id. */
    fun openLinkInNewGroup(url: String): String {
        val group = createGroup(name = tr("گروه ${groups.size + 1}", "Group ${groups.size + 1}"), colorIndex = groups.size)
        newTab(url = url, groupId = group.id)
        return group.id
    }

    fun closeTab(id: String) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        linkMenuTarget = null
        val groupId = tab.groupId
        val group = groupId?.let { gid -> groups.firstOrNull { it.id == gid } }
        // Remember the group's remaining tabs so closing the active tab keeps the user inside
        // the same group (Chrome picks a neighbouring tab of the group).
        val groupSiblings = if (groupId != null) {
            tabs.filter { it.groupId == groupId && it.id != id }.map { it.id }
        } else {
            emptyList()
        }
        // Private and Tor tabs are never restorable, so closing them really wipes their state.
        if (!tab.isPrivate && !tab.isTorSpace) {
            lastClosed = ClosedTab(
                title = tab.title,
                url = tab.url,
                groupId = groupId,
                groupName = group?.name,
                groupColorIndex = group?.colorIndex,
                parentId = tab.parentId,
                isNewTabPage = tab.isNewTabPage,
            )
        } else {
            lastClosed = null
        }
        // Promote nested children to the closed tab's parent so they are not orphaned.
        tabs.forEach { child ->
            if (child.parentId == tab.id) child.parentId = tab.parentId
        }
        detachAndDestroy(tab)
        if (tab.isPrivate) clearPrivateArtifacts()
        tabs.remove(tab)
        if (groupId != null && tabs.none { it.groupId == groupId }) {
            groups.removeAll { it.id == groupId }
        }
        if (activeTabId == id) activeTabId = groupSiblings.lastOrNull() ?: tabs.lastOrNull()?.id
        if (tabs.isEmpty()) {
            activeTabId = null
            progress = 0
            pageError = null
        }
    }

    fun closeAll() {
        linkMenuTarget = null
        tabs.toList().forEach { detachAndDestroy(it) }
        tabs.clear()
        groups.clear()
        activeTabId = null
        progress = 0
        pageError = null
        lastClosed = null
    }

    fun clearLastClosed() {
        lastClosed = null
    }

    /**
     * Re-opens the last closed regular tab, restoring its group (re-creating it if needed) and
     * its parent when still available. Returns the restored tab.
     */
    fun restoreLastClosed(): BrowserTab? {
        val closed = lastClosed ?: return null
        lastClosed = null
        var groupId = closed.groupId
        if (groupId != null && groups.none { it.id == groupId }) {
            groupId = createGroup(
                name = closed.groupName ?: tr("گروه", "Group"),
                colorIndex = closed.groupColorIndex ?: 0,
            ).id
        }
        val parentId = closed.parentId?.takeIf { pid -> tabs.any { it.id == pid } }
        val tab = newTab(
            url = if (closed.isNewTabPage) null else closed.url.ifBlank { null },
            select = true,
            groupId = groupId,
            parentId = parentId,
        )
        if (closed.title.isNotBlank()) tab.title = closed.title
        groupId?.let { setGroupCollapsed(it, false) }
        return tab
    }

    // ------------------------------------------------------------------ tab groups & nesting

    fun groupOf(tab: BrowserTab): TabGroup? =
        tab.groupId?.let { gid -> groups.firstOrNull { it.id == gid } }

    fun tabsInGroup(groupId: String): List<BrowserTab> = tabs.filter { it.groupId == groupId }

    fun createGroup(
        name: String,
        colorIndex: Int = 0,
        tabIds: List<String> = emptyList(),
    ): TabGroup {
        val id = "g-${++groupCounter}"
        val cleanName = name.trim().ifBlank { tr("گروه ${groups.size + 1}", "Group ${groups.size + 1}") }
        val group = TabGroup(id, cleanName, ((colorIndex % GROUP_COLORS) + GROUP_COLORS) % GROUP_COLORS)
        groups.add(group)
        tabIds.forEach { tid ->
            val tab = tabs.firstOrNull { it.id == tid } ?: return@forEach
            tab.groupId = id
            if (tab.parentId != null && tabs.none { it.id == tab.parentId && it.groupId == id }) {
                tab.parentId = null
            }
        }
        return group
    }

    fun addTabToGroup(tabId: String, groupId: String) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        val group = groups.firstOrNull { it.id == groupId } ?: return
        if (tab.parentId != null && tabs.none { it.id == tab.parentId && it.groupId == group.id }) {
            tab.parentId = null
        }
        tab.groupId = groupId
        setGroupCollapsed(groupId, false)
    }

    fun removeTabFromGroup(tabId: String) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        val groupId = tab.groupId ?: return
        tabs.forEach { child ->
            if (child.parentId == tab.id) child.parentId = null
        }
        tab.parentId = null
        tab.groupId = null
        if (tabs.none { it.groupId == groupId }) {
            groups.removeAll { it.id == groupId }
        }
    }

    fun setTabParent(tabId: String, parentId: String?) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        val parent = parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
        if (parent == null || parent.id == tab.id) {
            tab.parentId = null
            return
        }
        // Never create a cycle: the new parent must not be a descendant of this tab.
        var cursor: BrowserTab? = parent
        var guard = 0
        while (cursor != null && guard < 64) {
            if (cursor.id == tab.id) return
            cursor = cursor.parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
            guard += 1
        }
        tab.parentId = parent.id
        // A nested tab always lives in its parent's group (or stays ungrouped with it).
        tab.groupId = parent.groupId
    }

    fun renameGroup(groupId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val index = groups.indexOfFirst { it.id == groupId }
        if (index < 0) return
        groups[index] = groups[index].copy(name = clean)
    }

    fun setGroupColor(groupId: String, colorIndex: Int) {
        val index = groups.indexOfFirst { it.id == groupId }
        if (index < 0) return
        val safe = ((colorIndex % GROUP_COLORS) + GROUP_COLORS) % GROUP_COLORS
        groups[index] = groups[index].copy(colorIndex = safe)
    }

    fun setGroupCollapsed(groupId: String, collapsed: Boolean) {
        val index = groups.indexOfFirst { it.id == groupId }
        if (index < 0) return
        if (groups[index].collapsed == collapsed) return
        groups[index] = groups[index].copy(collapsed = collapsed)
    }

    fun toggleGroupCollapsed(groupId: String) {
        val group = groups.firstOrNull { it.id == groupId } ?: return
        setGroupCollapsed(groupId, !group.collapsed)
    }

    /** Dissolves a group while keeping its tabs open and ungrouped. */
    fun ungroup(groupId: String) {
        tabs.forEach { tab ->
            if (tab.groupId == groupId) {
                tab.groupId = null
                tab.parentId = null
            }
        }
        groups.removeAll { it.id == groupId }
    }

    /** Closes all tabs of a group and removes the group itself. */
    fun closeGroup(groupId: String) {
        val ids = tabs.filter { it.groupId == groupId }.map { it.id }
        ids.forEach { closeTab(it) }
        groups.removeAll { it.id == groupId }
    }

    /** Used when the Tor space is switched off: close its tabs and wipe browsing state. */
    fun closeAllAndClear() {
        closeAll()
        clearWebViewData()
    }

    private fun detachAndDestroy(tab: BrowserTab) {
        previews.remove(tab.id)
        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
        runCatching {
            tab.webView.stopLoading()
            tab.webView.clearHistory()
            tab.webView.destroy()
        }
    }

    // ------------------------------------------------------------------ navigation

    fun navigate(input: String, tabId: String? = null) {
        val text = input.trim()
        if (text.isEmpty()) return
        if (App.tor.isBlocking) {
            pageError = tr("فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد.", "Tor space is not connected; loading stopped to prevent leaks.")
            return
        }
        val url = UrlUtils.normalize(text, App.store.searchEngine().searchUrl)
        if (url.isBlank()) return
        if (UrlUtils.isOnion(url) && App.tor.power != TorPower.CONNECTED) {
            pageError = tr("برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید.", "To open .onion addresses, turn on Tor space first.")
            return
        }
        if (App.parental.isBlocked(url)) {
            pageError = tr("این نشانی توسط کنترل والدین مسدود شده است.", "This address is blocked by parental controls.")
            return
        }
        val tab = tabId?.let { tid -> tabs.firstOrNull { it.id == tid } } ?: activeTab
        if (tab == null) {
            newTab(url)
            return
        }
        if (tab.id != activeTabId) selectTab(tab.id)
        linkMenuTarget = null
        pageError = null
        tab.isNewTabPage = false
        tab.title = ""
        tab.url = url
        previews.remove(tab.id)
        progress = 30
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
        // Privacy: reject third-party cookies when the user enabled cross-site tracking protection.
        runCatching {
            CookieManager.getInstance()
                .setAcceptThirdPartyCookies(webView, !App.store.blockThirdPartyCookies)
        }
        // Dark pages: let WebView darken light sites when the user enabled dark pages.
        applyDarkPages(webView)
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

    private fun applyDarkPages(webView: WebView) {
        val enabled = App.store.darkPages
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, enabled)
            }
        }
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(
                    webView.settings,
                    if (enabled) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF,
                )
            }
        }
    }

    fun applySettingsToAll() {
        tabs.forEach {
            applyPagePolicy(it.webView, it.url)
        }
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

    // ------------------------------------------------------------------ save page as PDF

    /**
     * Opens the system print dialog for the active page. Android's print UI includes a
     * "Save as PDF" printer, so the user can store the page as a PDF document. Returns false when
     * there is no loaded page or the print service is unavailable.
     */
    fun printActivePage(): Boolean {
        val tab = activeTab ?: return false
        if (tab.isNewTabPage || tab.url.isBlank()) return false
        return runCatching {
            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = tab.webView.createPrintDocumentAdapter("Kaveh")
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
            printManager.print("Kaveh", adapter, attributes)
            true
        }.getOrDefault(false)
    }

    // ------------------------------------------------------------------ tab utilities

    /**
     * Closes duplicate regular tabs (same URL, the first occurrence is kept). Private and Tor
     * tabs are ignored so their isolated state is never touched. Returns how many were closed.
     */
    fun closeDuplicateTabs(): Int {
        val seen = HashSet<String>()
        val duplicates = ArrayList<String>()
        tabs.forEach { tab ->
            if (tab.isPrivate || tab.isTorSpace) return@forEach
            val key = if (tab.isNewTabPage) "kaveh://newtab" else tab.url.trim()
            if (key.isBlank()) return@forEach
            if (!seen.add(key)) duplicates.add(tab.id)
        }
        duplicates.forEach { closeTab(it) }
        return duplicates.size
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

    /** Cached preview bitmap for the tab grid, when one has been captured. */
    fun previewOf(tabId: String): Bitmap? = previews[tabId]

    /**
     * Captures a small scaled snapshot of [tab]'s WebView while it is laid out and attached.
     * Called when leaving the browser and shortly after a page finishes loading.
     */
    fun capturePreview(tab: BrowserTab? = activeTab) {
        val target = tab ?: return
        if (target.isNewTabPage || target.url.isBlank()) {
            previews.remove(target.id)
            return
        }
        val view = target.webView
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return
        runCatching {
            val outW = 300
            val outH = (outW.toFloat() * h / w).toInt().coerceIn(120, 900)
            val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            canvas.scale(outW.toFloat() / w, outH.toFloat() / h)
            view.draw(canvas)
            previews[target.id] = bitmap
        }
    }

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
            // مثل کروم: پیوندهای «باز شدن در پنجرهٔ جدید» به‌جای باز شدن در همین صفحه،
            // به‌صورت تب بعدی همان گروه باز می‌شوند (در onCreateWindow مدیریت می‌شود).
            setSupportMultipleWindows(true)
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = defaultUserAgent
            // Privacy hardening: a browser renders remote pages, it never needs local files,
            // content-provider access, geolocation or form autofill stored inside WebView.
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            saveFormData = false
            @Suppress("DEPRECATION")
            setGeolocationEnabled(false)
            // Safe Browsing in Android WebView asks Google's service about visited URLs.
            // Kaveh already blocks ads/trackers locally and keeps browsing history on-device.
            safeBrowsingEnabled = false
        }

        // Dark pages follow the user's setting (off by default so pages keep the light look).
        applyDarkPages(webView)
        runCatching {
            CookieManager.getInstance()
                .setAcceptThirdPartyCookies(webView, !App.store.blockThirdPartyCookies)
        }

        webView.webViewClient = object : WebViewClient() {

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                // Ad and tracker blocking is always on; there is no user-facing switch.
                val host = request.url?.host
                AdBlocker.ensureLoaded(activity)
                if (AdBlocker.isBlockedHost(host)) {
                    val category = AdBlocker.classify(host)
                    activity.runOnUiThread {
                        blockedAds += 1
                        App.store.recordBlocked(host, category)
                    }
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
                        pageError = tr("فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد.", "Tor space is not connected; loading stopped to prevent leaks.")
                        return true
                    }
                    if (UrlUtils.isOnion(target) && App.tor.power != TorPower.CONNECTED) {
                        pageError = tr("برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید.", "To open .onion addresses, turn on Tor space first.")
                        return true
                    }
                    if (App.parental.isBlocked(target)) {
                        pageError = tr("این نشانی توسط کنترل والدین مسدود شده است.", "This address is blocked by parental controls.")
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
                tab.isNewTabPage = false
                if (tab.id == activeTabId) {
                    pageError = null
                    linkMenuTarget = null
                }
                applyPagePolicy(view, url ?: "")
            }

            override fun onPageFinished(view: WebView, url: String?) {
                val current = url ?: return
                tab.url = current
                if (tab.title.isBlank()) tab.title = view.title ?: current
                if (!tab.isPrivate && !tab.isTorSpace && !App.tor.isArmed) {
                    App.store.addHistory(tab.title, current)
                    // Every normal page the user opens is also recorded as its own home shortcut.
                    val lower = current.lowercase()
                    if (lower.startsWith("http://") || lower.startsWith("https://")) {
                        App.store.addQuickLink(view.title ?: tab.title, current)
                    }
                }
                if (tab.id == activeTabId) progress = 100
                // Grab a small preview once the page has painted, for the tab grid.
                runCatching {
                    view.postDelayed({
                        if (tabs.any { it.id == tab.id }) capturePreview(tab)
                    }, 450)
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (!request.isForMainFrame) return
                // Google search is unreachable on some networks (e.g. Iran). When a Google
                // search fails to load, retry the same query on Bing once instead of showing an
                // error page. Other Google pages (Gmail, Drive…) are left untouched.
                val failedUrl = request.url?.toString().orEmpty()
                val failedHost = request.url?.host?.lowercase(Locale.ROOT).orEmpty()
                val googleSearch = failedHost.endsWith("google.com") ||
                    failedHost.endsWith("google.ir") || failedHost.endsWith("google.co")
                if (googleSearch && failedUrl !in googleFallbacks) {
                    val query = request.url?.getQueryParameter("q")
                    if (!query.isNullOrBlank()) {
                        googleFallbacks.add(failedUrl)
                        val bingUrl = "https://www.bing.com/search?q=" + Uri.encode(query)
                        view.post { runCatching { webView.loadUrl(bingUrl) } }
                        return
                    }
                }
                if (tab.id != activeTabId) return
                pageError = if (App.tor.isArmed) {
                    tr("اتصال از مسیر تور برقرار نشد. وضعیت فضای تور را بررسی کنید.", "Could not connect through Tor. Check the Tor space status.")
                } else {
                    tr("بارگذاری صفحه ممکن نشد: ${error.description}", "Could not load the page: ${error.description}")
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                if (tab.id == activeTabId) {
                    pageError = tr("گواهی امنیتی این سایت معتبر نیست؛ برای امنیت شما بارگذاری متوقف شد.", "This site’s security certificate is not valid; loading stopped for your safety.")
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message,
            ): Boolean {
                // مثل کروم: صفحه‌ای که در پنجرهٔ جدید باز می‌شود، به‌عنوان تب بعدی همان گروه
                // (کنار تب‌های قبلی) باز می‌شود و در همان صفحه جای تب فعلی را نمی‌گیرد.
                val owner = tabs.firstOrNull { it.webView === view } ?: return false
                capturePreview(owner)
                val child = newTab(
                    url = null,
                    groupId = owner.groupId,
                    select = true,
                )
                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                transport.webView = child.webView
                resultMsg.sendToTarget()
                return true
            }

            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (tab.id == activeTabId) progress = newProgress
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) tab.title = title
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            downloadUrl(url, contentDisposition, mimetype, userAgent)
        }

        wireLongPress(webView)
    }

    /**
     * Long-press on a link or image opens Kaveh's own action menu instead of the WebView
     * context menu. Long-press on plain text falls through so text selection still works.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun wireLongPress(webView: WebView) {
        webView.setOnLongClickListener { v ->
            val wv = v as? WebView ?: return@setOnLongClickListener false
            val hit = wv.hitTestResult ?: return@setOnLongClickListener false
            val extra = hit.extra.orEmpty()
            when (hit.type) {
                HitTestResult.SRC_ANCHOR_TYPE -> {
                    if (extra.isBlank()) return@setOnLongClickListener false
                    linkMenuTarget = LinkTarget(url = extra)
                    refineLinkDetails(wv, extra)
                    true
                }
                HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    resolveImageAnchor(wv, extra)
                    true
                }
                HitTestResult.IMAGE_TYPE -> {
                    if (extra.isBlank()) return@setOnLongClickListener false
                    linkMenuTarget = LinkTarget(url = extra, isImage = true, imageUrl = extra)
                    refineLinkDetails(wv, extra)
                    true
                }
                else -> false
            }
        }
    }

    /** Fills in the link text and image URL once the focused DOM node reports them. */
    private fun refineLinkDetails(webView: WebView, url: String) {
        runCatching {
            val handler = object : Handler(Looper.getMainLooper()) {
                override fun handleMessage(msg: Message) {
                    val data = msg.data ?: return
                    val title = data.getString("title").orEmpty()
                    val src = data.getString("src")?.takeIf { it.isNotBlank() }
                    val current = linkMenuTarget ?: return
                    if (current.url != url) return
                    if (title.isBlank() && src == null) return
                    linkMenuTarget = current.copy(
                        text = if (title.isNotBlank()) title else current.text,
                        imageUrl = src ?: current.imageUrl,
                    )
                }
            }
            webView.requestFocusNodeHref(handler.obtainMessage())
        }
    }

    /** A linked image has two targets: the anchor URL and the image URL (hit-test extra). */
    private fun resolveImageAnchor(webView: WebView, imageUrl: String) {
        runCatching {
            val handler = object : Handler(Looper.getMainLooper()) {
                override fun handleMessage(msg: Message) {
                    val data = msg.data
                    val anchor = data?.getString("url")?.takeIf { it.isNotBlank() }
                    val title = data?.getString("title").orEmpty()
                    val src = data?.getString("src")?.takeIf { it.isNotBlank() } ?: imageUrl
                    if (anchor == null) {
                        if (src.isNotBlank() && App.store.linkMenuImageActions) {
                            linkMenuTarget = LinkTarget(
                                url = src,
                                isImage = true,
                                imageUrl = src,
                            )
                        }
                    } else {
                        linkMenuTarget = LinkTarget(
                            url = anchor,
                            text = title,
                            isImage = App.store.linkMenuImageActions && src.isNotBlank(),
                            imageUrl = src.takeIf { it.isNotBlank() },
                        )
                    }
                }
            }
            webView.requestFocusNodeHref(handler.obtainMessage())
        }.onFailure {
            if (imageUrl.isNotBlank()) {
                linkMenuTarget = LinkTarget(url = imageUrl, isImage = true, imageUrl = imageUrl)
            }
        }
    }

    /** Downloads [url] through Android's DownloadManager; shared by page downloads and the link menu. */
    fun downloadUrl(
        url: String,
        contentDisposition: String? = null,
        mimetype: String? = null,
        userAgent: String = defaultUserAgent,
    ) {
        if (App.tor.isArmed) {
            toast(tr("در فضای تور دانلود غیرفعال است تا ترافیک از مسیر تور خارج نشود.", "Downloads are disabled in Tor space so traffic never leaves the Tor path."))
            return
        }
        if (url.startsWith("data:") || url.startsWith("blob:")) {
            toast(tr("این نوع دانلود پشتیبانی نمی‌شود.", "This type of download is not supported."))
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
                setDescription(tr("دانلود کاوه", "Kaveh Download"))
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            App.store.addDownload(
                DownloadItem(
                    id = id,
                    fileName = fileName,
                    url = url,
                    mimeType = mimetype.orEmpty(),
                    status = DownloadItem.STATUS_RUNNING,
                ),
            )
            toast(tr("دانلود شروع شد: $fileName", "Download started: $fileName"))
        }.onFailure {
            toast(tr("شروع دانلود ممکن نشد.", "Could not start the download."))
        }
    }

    private fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val GROUP_COLORS = 8

        private const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Safari/537.36"
    }
}
