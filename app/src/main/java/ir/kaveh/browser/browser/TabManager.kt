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
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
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
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import ir.kaveh.browser.App
import ir.kaveh.browser.data.AdBlocker
import ir.kaveh.browser.data.DownloadItem
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL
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

    /**
     * Chrome-like SSL interstitial: set when the active tab hits an invalid certificate for the
     * main frame, so the user can go back or explicitly continue (unsafe). Null when no warning
     * is showing. `null`/empty host means the warning has no host to display.
     */
    data class SslWarning(val tabId: String, val host: String)
    var sslWarning by mutableStateOf<SslWarning?>(null)

    /** Pending SSL handlers waiting for the user's decision, keyed by tab id. */
    private val pendingSslHandlers = mutableMapOf<String, SslErrorHandler>()

    /** Invalid-cert warnings that belong to tabs other than the active one (shown on switch). */
    private val pendingSslWarnings = mutableMapOf<String, String>()

    /** Hosts the user chose to continue to during this session (cleared when app restarts). */
    private val insecureHosts = mutableSetOf<String>()

    var blockedAds by mutableStateOf(0)

    /** Live private (incognito) tabs. Their cookies/storage are isolated and wiped on exit. */
    val privateTabCount: Int
        get() = tabs.count { it.isPrivate }

    /** Google search URLs that already failed once and were retried on Bing (loop guard). */
    private val googleFallbacks = mutableSetOf<String>()

    /** Last regular tab that was closed, for the "undo close" bar in the tab switcher. */
    var lastClosed by mutableStateOf<ClosedTab?>(null)
        private set

    /** Link/image currently shown in the link action menu, or null when it is closed. */
    var linkMenuTarget by mutableStateOf<LinkTarget?>(null)

    /** Media found on the current page for the "download media" chooser. */
    var mediaCandidates by mutableStateOf<List<MediaDownloader.Candidate>>(emptyList())
    var showMediaPicker by mutableStateOf(false)
    var mediaScanning by mutableStateOf(false)
    /** Label of the HLS download currently running, or null when none is running. */
    var mediaDownloadingLabel by mutableStateOf<String?>(null)
    var mediaDownloadProgressText by mutableStateOf("")
    /** Blob downloads waiting for the page's fetch() result, keyed by request id. */
    private val pendingBlobs = mutableMapOf<String, Pair<String, String>>()

    /** External link waiting to be opened from a VIEW/SEND intent, consumed by the UI. */
    var pendingExternalLink by mutableStateOf<String?>(null)
        private set

    /** Whether the pending external link should open the link action menu first. */
    var pendingExternalLinkMenu by mutableStateOf(false)
        private set

    /** Small cached preview bitmaps (by tab id) used by the Chrome-style tab grid. */
    private val previews = mutableMapOf<String, Bitmap>()

    /**
     * Incognito isolation. On Android 10+ private tabs run in a throwaway WebView profile that is
     * deleted when the last private tab closes, so cookies/cache/storage never touch the normal
     * profile. Older WebViews do not support profiles; there cookies are disabled for the
     * duration of the private session and session data is wiped on exit.
     */
    private var privateProfileName: String? = null
    /** Name of the most recent profile handed to a private WebView in this process. */
    private var loadedPrivateProfile: String? = null
    private var privateSessionCount = 0
    private var legacyPrivateCookies = false
    private var privateSessionSeq = 0

    /** True when the browser is (or has just been) in a private session; hides normal suggestions. */
    val isPrivateActive: Boolean
        get() = tabs.any { it.isPrivate } || privateSessionCount > 0

    private var counter = 0
    private var groupCounter = 0
    private var blobCounter = 0
    private val defaultUserAgent: String = WebSettings.getDefaultUserAgent(activity)

    /**
     * مثل «Request desktop site» کروم: UA دسکتاپ با همان نسخهٔ Chromium خود WebView (نه نسخهٔ
     * قدیمی و ثابت) تا سایت‌هایی که نسخهٔ مرورگر را بررسی می‌کنند هم صفحهٔ دسکتاپ بدهند.
     */
    private val desktopUserAgent: String by lazy {
        DesktopMode.userAgent(defaultUserAgent)
    }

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
        // Prepare the ephemeral private profile before the WebView is created (Android 10+).
        if (isPrivate) preparePrivateProfileIfNeeded()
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
        if (isPrivate) {
            val profileName = privateProfileName
            if (profileName != null && supportsPrivateProfiles()) {
                runCatching {
                    // setProfile creates the profile on demand and must be called before any
                    // other WebView setup. Using the String overload avoids holding a Profile
                    // instance in memory (which would block deleteProfile afterwards).
                    WebViewCompat.setProfile(webView, profileName)
                    loadedPrivateProfile = profileName
                }
            }
        }
        webView.setBackgroundColor(Color.WHITE)
        val tab = BrowserTab(id, isPrivate, webView)
        val parent = parentId?.let { pid -> tabs.firstOrNull { it.id == pid } }
        // Private tabs never join a regular tab group, whichever caller passes one.
        // مثل کروم/بریو: تب تازه فقط وقتی عضو گروه می‌شود که صریحاً همان گروه درخواست شده باشد
        // («افزودن تب به گروه جدید/موجود») یا زیر یک تب والدِ عضو گروه باز شده باشد. صرفِ فعال
        // بودن یک تب در گروه، تب تازه را وارد آن گروه نمی‌کند تا سایت بی‌گروه، بی‌گروه بماند.
        val resolvedGroup = GroupResolver.resolve(
            isPrivate = isPrivate,
            explicitGroupId = groupId,
            hasParent = parent != null,
            parentGroupId = parent?.groupId,
            existingGroups = groups.map { it.id },
        )
        if (resolvedGroup != null) {
            tab.groupId = resolvedGroup
            setGroupCollapsed(resolvedGroup, false)
        }
        if (parent != null) {
            tab.parentId = parent.id
        }
        configure(webView, tab)
        tabs.add(tab)
        if (isPrivate) privateSessionCount += 1
        if (select) {
            activeTabId = id
            pageError = null
            progress = 100
            applyLegacyPrivateCookiePolicy(isPrivate)
        }
        if (url.isNullOrBlank()) {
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
        // A nested tab stays private when its parent is private, never joining a regular group.
        return newTab(
            url = url,
            isPrivate = parent?.isPrivate == true,
            groupId = if (parent?.isPrivate == true) null else parent?.groupId,
            parentId = parent?.id,
        )
    }

    fun selectTab(id: String) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        tab.groupId?.let { gid -> setGroupCollapsed(gid, false) }
        linkMenuTarget = null
        // Keep the SSL warning attached to its own tab across tab switches.
        val currentWarning = sslWarning
        if (currentWarning != null && currentWarning.tabId != id) {
            pendingSslWarnings[currentWarning.tabId] = currentWarning.host
            sslWarning = null
        }
        wakeTab(tab)
        activeTabId = id
        applyLegacyPrivateCookiePolicy(tab.isPrivate || privateTabCount > 0)
        pageError = null
        pendingSslWarnings.remove(id)?.let { host ->
            if (pendingSslHandlers.containsKey(id)) sslWarning = SslWarning(id, host)
        }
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

    /** User chose "continue (unsafe)" on the SSL interstitial: proceed and remember the host. */
    fun proceedSslWarning() {
        val warning = sslWarning ?: return
        sslWarning = null
        if (warning.host.isNotEmpty()) insecureHosts.add(warning.host)
        pendingSslWarnings.remove(warning.tabId)
        pendingSslHandlers.remove(warning.tabId)?.proceed()
        if (warning.tabId == activeTabId) pageError = null
    }

    /** User chose "go back / cancel" on the SSL interstitial: stop the load safely. */
    fun cancelSslWarning() {
        val warning = sslWarning ?: return
        sslWarning = null
        pendingSslWarnings.remove(warning.tabId)
        pendingSslHandlers.remove(warning.tabId)?.cancel()
        val tab = tabs.firstOrNull { it.id == warning.tabId }
        if (tab != null) {
            // Chrome returns to the previous page; if there is none, show a safe blank page.
            if (tab.webView.canGoBack()) {
                tab.webView.goBack()
            } else {
                tab.isNewTabPage = true
                tab.url = ""
                tab.webView.loadUrl("about:blank")
            }
        }
        if (warning.tabId == activeTabId) pageError = null
    }

    /**
     * Opens [url] as a background tab (no tab switch). Ungrouped unless the caller passes an
     * explicit [groupId]; the active tab's group is deliberately NOT inherited.
     */
    fun openLinkInBackground(url: String, groupId: String? = null): BrowserTab {
        val owner = activeTab
        // Private tabs stay isolated: background tabs opened from them are private too.
        return if (owner?.isPrivate == true) {
            newTab(url = url, select = false, isPrivate = true)
        } else {
            newTab(url = url, select = false, groupId = groupId)
        }
    }

    /** Opens [url] in a fresh colored tab group and returns the group id. */
    fun openLinkInNewGroup(url: String): String {
        // A private tab must never turn into a saved/regular group.
        if (activeTab?.isPrivate == true) {
            newTab(url = url, isPrivate = true)
            return ""
        }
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
        // Private tabs are never restorable, so closing them really wipes their state.
        if (!tab.isPrivate) {
            lastClosed = ClosedTab(
                title = tab.title,
                url = tab.url,
                groupId = groupId,
                groupName = group?.name,
                groupColorIndex = group?.colorIndex,
                parentId = tab.parentId,
                isNewTabPage = tab.isNewTabPage,
            )
        }
        // Promote nested children to the closed tab's parent so they are not orphaned.
        tabs.forEach { child ->
            if (child.parentId == tab.id) child.parentId = tab.parentId
        }
        detachAndDestroy(tab)
        tabs.remove(tab)
        // Wipe every trace of the private session as soon as the last private tab closes.
        if (tab.isPrivate && tabs.none { it.isPrivate }) clearPrivateArtifacts()
        if (groupId != null && tabs.none { it.groupId == groupId }) {
            groups.removeAll { it.id == groupId }
        }
        if (activeTabId == id) activeTabId = groupSiblings.lastOrNull() ?: tabs.lastOrNull()?.id
        applyLegacyPrivateCookiePolicy(tabs.any { it.isPrivate })
        if (tabs.isEmpty()) {
            activeTabId = null
            progress = 0
            pageError = null
        }
    }

    fun closeAll() {
        val hadPrivate = tabs.any { it.isPrivate }
        linkMenuTarget = null
        tabs.toList().forEach { detachAndDestroy(it) }
        tabs.clear()
        groups.clear()
        activeTabId = null
        progress = 0
        pageError = null
        lastClosed = null
        if (hadPrivate) clearPrivateArtifacts()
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
            // Private tabs never join groups, even if a caller passes their ids.
            if (tab.isPrivate) return@forEach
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
        if (tab.isPrivate) return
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
        // Private and regular tabs never nest under one another.
        if (tab.isPrivate != parent.isPrivate) return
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

    /**
     * Chrome-style merge: moves every tab of [sourceId] into [targetId] and removes the source
     * group. Nested tabs keep their parent only if that parent also ended up in the target group.
     */
    fun mergeGroups(sourceId: String, targetId: String): Boolean {
        if (sourceId == targetId) return false
        val source = groups.firstOrNull { it.id == sourceId } ?: return false
        val target = groups.firstOrNull { it.id == targetId } ?: return false
        val moved = tabs.filter { it.groupId == sourceId }
        if (moved.isEmpty()) return false
        moved.forEach { tab ->
            tab.groupId = targetId
            if (tab.parentId != null) {
                val parent = tabs.firstOrNull { it.id == tab.parentId }
                if (parent == null || parent.groupId != targetId) tab.parentId = null
            }
        }
        groups.removeAll { it.id == sourceId }
        setGroupCollapsed(targetId, false)
        return true
    }

    /** Saves a group's open pages as a bookmark folder so it can be reopened later. */
    fun saveGroupAsBookmarks(groupId: String): Int {
        val group = groups.firstOrNull { it.id == groupId } ?: return 0
        val members = tabs.filter { it.groupId == groupId && !it.isPrivate && it.url.isNotBlank() }
        members.forEach { tab ->
            val label = tab.title.ifBlank { tab.url }
            App.store.addBookmark("${group.name} — $label", tab.url)
        }
        return members.size
    }

    /** Closes all tabs of a group and removes the group itself. */
    fun closeGroup(groupId: String) {
        val ids = tabs.filter { it.groupId == groupId }.map { it.id }
        ids.forEach { closeTab(it) }
        groups.removeAll { it.id == groupId }
    }

    /** Closes every tab and wipes all WebView data (used by clear-on-exit). */
    fun closeAllAndClear() {
        closeAll()
        clearWebViewData()
    }

    private fun detachAndDestroy(tab: BrowserTab) {
        previews.remove(tab.id)
        pendingSslHandlers.remove(tab.id)?.cancel()
        pendingSslWarnings.remove(tab.id)
        if (sslWarning?.tabId == tab.id) sslWarning = null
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
        val url = UrlUtils.normalize(text, App.store.searchEngine().searchUrl)
        if (url.isBlank()) return
        if (UrlUtils.isOnion(url)) {
            pageError = tr("نشانی‌های .onion در این نسخه پشتیبانی نمی‌شوند.", ".onion addresses are not supported in this version.")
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
        if (sslWarning?.tabId == tab.id) {
            sslWarning = null
            pendingSslHandlers.remove(tab.id)?.cancel()
        }
        pendingSslWarnings.remove(tab.id)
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
        s.userAgentString = if (App.store.desktopMode) desktopUserAgent else defaultUserAgent
        // Privacy: reject third-party cookies when the user enabled cross-site tracking protection.
        runCatching {
            CookieManager.getInstance()
                .setAcceptThirdPartyCookies(webView, !App.store.blockThirdPartyCookies)
        }
        // Dark pages: let WebView darken light sites when the user enabled dark pages.
        applyDarkPages(webView)
        s.javaScriptEnabled = true
        s.loadsImagesAutomatically = !App.store.dataSaver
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

    private fun supportsPrivateProfiles(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    private fun profileStoreOrNull(): ProfileStore? =
        if (supportsPrivateProfiles()) runCatching { ProfileStore.getInstance() }.getOrNull() else null

    /**
     * Starts a private session: on Android 10+ a brand-new throwaway WebView profile is prepared
     * (one unique profile per incognito session) and leftover profiles from earlier sessions are
     * queued for deletion. On older WebViews, where profiles do not exist, cookies are disabled
     * for the whole time any private tab is alive and wiped when the session ends.
     */
    private fun preparePrivateProfileIfNeeded() {
        if (tabs.any { it.isPrivate } || privateSessionCount > 0) return
        if (supportsPrivateProfiles()) {
            // Nothing is using an old profile right now (no private tabs exist), so any
            // incognito profile still on disk is stale and can be removed in the background.
            cleanupStalePrivateProfiles()
            val name = "$PRIVATE_PROFILE_PREFIX${System.currentTimeMillis()}-${++privateSessionSeq}"
            privateProfileName = name
        } else {
            legacyPrivateCookies = true
            runCatching { CookieManager.getInstance().setAcceptCookie(false) }
        }
    }

    /** Deletes any leftover incognito profiles from earlier sessions (none has a live WebView). */
    private fun cleanupStalePrivateProfiles() {
        val store = profileStoreOrNull() ?: return
        val names = runCatching { store.allProfileNames }.getOrDefault(emptyList())
        names
            .filter { it.startsWith(PRIVATE_PROFILE_PREFIX) && !isProfileInUse(it) }
            .forEach { scheduleProfileDeletion(it) }
    }

    private fun isProfileInUse(name: String): Boolean = name == privateProfileName || name == loadedPrivateProfile

    /**
     * Deletes an incognito profile once its WebViews have really gone. AndroidX throws
     * IllegalStateException while any WebView still references the profile, and deletion itself
     * runs asynchronously; so retry a few times with a short delay and never force a delete that
     * could throw. Any profile that could not be removed before app exit is cleaned next session.
     */
    private fun scheduleProfileDeletion(name: String?, attempt: Int = 0) {
        if (name.isNullOrBlank() || !supportsPrivateProfiles()) return
        if (name == privateProfileName) return
        val store = profileStoreOrNull() ?: return
        val deleted = runCatching { store.deleteProfile(name) }.getOrDefault(false)
        if (deleted || attempt >= PROFILE_DELETE_RETRIES) return
        Handler(Looper.getMainLooper()).postDelayed(
            { scheduleProfileDeletion(name, attempt + 1) },
            PROFILE_DELETE_RETRY_MS,
        )
    }

    private fun applyLegacyPrivateCookiePolicy(privateActive: Boolean) {
        if (supportsPrivateProfiles()) return
        runCatching {
            val cm = CookieManager.getInstance()
            if (privateActive) cm.setAcceptCookie(false) else cm.setAcceptCookie(true)
        }
    }

    /** Wipes every trace of the private session after its last tab is destroyed. */
    private fun clearPrivateArtifacts() {
        privateSessionCount = 0
        legacyPrivateCookies = false
        if (supportsPrivateProfiles()) {
            val current = privateProfileName
            privateProfileName = null
            scheduleProfileDeletion(current)
            if (loadedPrivateProfile == current) loadedPrivateProfile = null
        } else {
            // Legacy WebView: no profile isolation, so drop every cookie and the HTTP cache that
            // the private session may have written while cookies were disabled.
            runCatching {
                val cm = CookieManager.getInstance()
                cm.removeAllCookies(null)
                cm.removeSessionCookies(null)
                cm.flush()
                cm.setAcceptCookie(true)
            }
        }
        runCatching { App.store.clearPrivateBrowsingState() }
    }

    // ------------------------------------------------------------------ save page as PDF

    /**
     * Opens the system print dialog for the active page. Android's print UI includes a
     * "Save as PDF" printer, so the user can store the page as a PDF document. Returns false when
     * there is no loaded page or the print service is unavailable.
     */
    fun printActivePage(): Boolean {
        val tab = activeTab ?: return false
        // Printing/saving to PDF writes a file to storage, which private mode must not do.
        if (tab.isPrivate) return false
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
     * Closes duplicate regular tabs (same URL, the first occurrence is kept). Private tabs
     * are ignored so their isolated state is never touched. Returns how many were closed.
     */
    fun closeDuplicateTabs(): Int {
        val seen = HashSet<String>()
        val duplicates = ArrayList<String>()
        tabs.forEach { tab ->
            if (tab.isPrivate) return@forEach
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
     * empty string when JavaScript is disabled or when extraction fails.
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
        // Incognito tabs never keep previews: nothing about them survives leaving the page.
        if (target.isPrivate) {
            previews.remove(target.id)
            return
        }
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
        val tab = activeTab ?: return null
        // Saving a private page to shared storage would defeat incognito, so it is refused.
        if (tab.isPrivate) return null
        val w = tab.webView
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
            // مثل کروم: پنجره‌های بازشده با لمس کاربر (مثل لینک‌های منو با target=_blank) مجازند،
            // ولی پاپ‌آپ‌های خودکار بدون لمس در onCreateWindow مسدود می‌شوند.
            javaScriptCanOpenWindowsAutomatically = true
            // مثل کروم: پیوندهای «باز شدن در پنجرهٔ جدید» به‌جای باز شدن در همین صفحه،
            // به‌صورت تب بعدی همان گروه باز می‌شوند (در onCreateWindow مدیریت می‌شود).
            setSupportMultipleWindows(true)
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = if (App.store.desktopMode) desktopUserAgent else defaultUserAgent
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
                    if (!tab.isPrivate) {
                        activity.runOnUiThread {
                            blockedAds += 1
                            App.store.recordBlocked(host, category)
                        }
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
                    if (UrlUtils.isOnion(target)) {
                        pageError = tr("نشانی‌های .onion در این نسخه پشتیبانی نمی‌شوند.", ".onion addresses are not supported in this version.")
                        return true
                    }
                    if (App.parental.isBlocked(target)) {
                        pageError = tr("این نشانی توسط کنترل والدین مسدود شده است.", "This address is blocked by parental controls.")
                        return true
                    }
                    // Track the pending main-frame URL so an SSL warning can tell the page's own
                    // host apart from a third-party subresource.
                    tab.url = target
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
                // Normal browsing data is saved only for a signed-in account with saving enabled;
                // private tabs stop earlier and never reach these calls.
                if (!tab.isPrivate && App.store.isSavingForAccount) {
                    App.store.addHistory(tab.title, current)
                    // Every normal page the user opens is also recorded as its own home shortcut.
                    val lower = current.lowercase()
                    if (lower.startsWith("http://") || lower.startsWith("https://")) {
                        App.store.addQuickLink(view.title ?: tab.title, current)
                    }
                    App.store.touchAccountSync()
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
                pageError = tr("بارگذاری صفحه ممکن نشد: ${error.description}", "Could not load the page: ${error.description}")
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                val failedHost = runCatching { Uri.parse(error.url).host }.getOrNull()
                    ?.lowercase(Locale.ROOT).orEmpty()
                val pageHost = runCatching { Uri.parse(tab.url).host }.getOrNull()
                    ?.lowercase(Locale.ROOT).orEmpty()
                // The user already chose to continue to this host in this session.
                if (failedHost.isNotEmpty() && failedHost in insecureHosts) {
                    handler.proceed()
                    return
                }
                // Only the page's own host (main frame) triggers the Chrome-like warning; a bad
                // certificate on a third-party subresource is just blocked silently, like Chrome.
                val sameHost = pageHost.isEmpty() || failedHost.isEmpty() ||
                    failedHost == pageHost ||
                    failedHost.endsWith(".$pageHost") ||
                    pageHost.endsWith(".$failedHost")
                // Like Chrome, the warning belongs to its tab: if that tab is not active right now
                // it is queued and shown as soon as the user switches to it, instead of being
                // cancelled silently (which left the site blocked with no "continue" option).
                if (!sameHost) {
                    handler.cancel()
                    return
                }
                val host = failedHost.ifEmpty { pageHost }
                if (tab.id != activeTabId) {
                    pendingSslHandlers.remove(tab.id)?.cancel()
                    pendingSslHandlers[tab.id] = handler
                    pendingSslWarnings[tab.id] = host
                    return
                }
                pendingSslHandlers.remove(tab.id)?.cancel()
                pendingSslHandlers[tab.id] = handler
                pendingSslWarnings.remove(tab.id)
                pageError = null
                sslWarning = SslWarning(tab.id, host)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message,
            ): Boolean {
                // مثل کروم: پاپ‌آپ خودکار بدون لمس کاربر مسدود است و فقط پنجرهٔ بازشده با لمس
                // (لینک‌های منو، target=_blank یا window.open در کلیک) باز می‌شود.
                if (!isUserGesture) return false
                // مثل کروم: صفحه‌ای که در پنجرهٔ جدید باز می‌شود، به‌عنوان تب بعدی همان گروه
                // (کنار تب‌های قبلی) باز می‌شود و در همان صفحه جای تب فعلی را نمی‌گیرد.
                val owner = tabs.firstOrNull { it.webView === view } ?: return false
                capturePreview(owner)
                val child = newTab(
                    url = null,
                    isPrivate = owner.isPrivate,
                    groupId = if (owner.isPrivate) null else owner.groupId,
                    select = true,
                )
                if (owner.isPrivate) child.parentId = owner.parentId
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

        // Lets the save-media feature fetch blob: URLs from the page (they only exist inside
        // the page's own JS context). The bridge exposes a single receive method.
        runCatching { webView.addJavascriptInterface(KavehJsBridge(), "KavehBridge") }
        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            // A download started from an incognito page must not write a cookie header, a file
            // in shared storage or a DownloadManager record tied to the user's identity.
            if (tab.isPrivate) {
                toast(tr("در حالت ناشناس دانلود ذخیره نمی‌شود.", "Downloads are not saved in private mode."))
            } else {
                downloadUrl(url, contentDisposition, mimetype, userAgent)
            }
        }

        wireLongPress(webView)
        installDesktopDocumentScript(webView)
    }

    /**
     * حالت دسکتاپ واقعی مثل کروم: فقط تغییر UA کافی نیست، چون سایت‌های واکنش‌گرا با
     * `<meta name="viewport" content="width=device-width">` همچنان چیدمان موبایل می‌گیرند.
     * این اسکریپت در شروع سند (پیش از اجرای اسکریپت‌های سایت) اجرا می‌شود و وقتی UA دسکتاپ است
     * viewport را روی عرض دسکتاپ می‌گذارد و userAgentData.mobile را false می‌کند.
     */
    private fun installDesktopDocumentScript(webView: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        runCatching {
            WebViewCompat.addDocumentStartJavaScript(webView, DESKTOP_VIEWPORT_SCRIPT, setOf("*"))
        }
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
        referer: String? = null,
    ) {
        if (activeTab?.isPrivate == true) {
            toast(tr("در حالت ناشناس دانلود ذخیره نمی‌شود.", "Downloads are not saved in private mode."))
            return
        }
        if (url.startsWith("blob:", ignoreCase = true)) {
            val ext = MediaDownloader.extensionForMime(mimetype)
            val name = safeName(URLUtil.guessFileName(url, contentDisposition, mimetype), "kaveh-file$ext")
            downloadBlobFromPage(url, name, mimetype.orEmpty())
            return
        }
        if (url.startsWith("data:", ignoreCase = true)) {
            val meta = url.substringAfter("data:").substringBefore(',').substringBefore(';')
            val mime = meta.ifBlank { mimetype.orEmpty() }
            val name = safeName(
                URLUtil.guessFileName(url, contentDisposition, mimetype),
                "kaveh-file" + MediaDownloader.extensionForMime(mime),
            )
            val out = MediaDownloader.uniqueFile(downloadDir(), name)
            if (MediaDownloader.saveDataUrl(url, out)) {
                registerLocalDownload(out, mime.ifBlank { MediaDownloader.mimeForKind("video", out.name) })
                toast(tr("ذخیره شد: ${out.name}", "Saved: ${out.name}"))
            } else {
                toast(tr("ذخیرهٔ این فایل ممکن نشد.", "Could not save this file."))
            }
            return
        }
        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            // DownloadManager cannot be routed through the loopback Xray inbound, so while
            // protection is on we never use it: the request would go out directly and leak.
            // Instead, fetch through the local proxy and save into Kaveh's own Downloads folder.
            if (ir.kaveh.browser.browser.ProxyController.isProxied()) {
                downloadThroughLocalProxy(url, fileName, mimetype, userAgent, referer)
                return
            }
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimetype)
                addRequestHeader("User-Agent", userAgent)
                if (!referer.isNullOrBlank()) addRequestHeader("Referer", referer)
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

    // ------------------------------------------------------------------ media download (no button on page)

    /** Scans the active page for playable media and opens the chooser sheet. */
    fun findMedia() {
        val tab = activeTab ?: return
        if (tab.isPrivate) {
            toast(tr("در حالت ناشناس دانلود ذخیره نمی‌شود.", "Downloads are not saved in private mode."))
            return
        }
        if (tab.isNewTabPage) {
            toast(tr("در این صفحه رسانه‌ای برای دانلود پیدا نشد.", "No downloadable media found on this page."))
            return
        }
        mediaCandidates = emptyList()
        mediaScanning = true
        showMediaPicker = true
        runCatching {
            tab.webView.evaluateJavascript(MediaDownloader.SCAN_SCRIPT) { result ->
                val raw = runCatching { JSONTokener(result).nextValue() as? String }
                    .getOrNull() ?: result.orEmpty()
                mediaCandidates = MediaDownloader.parseCandidates(raw)
                mediaScanning = false
            }
        }.onFailure {
            mediaCandidates = emptyList()
            mediaScanning = false
        }
    }

    fun closeMediaPicker() {
        showMediaPicker = false
    }

    /** Saves one chosen media item: direct files via DownloadManager, HLS via segment fetch. */
    fun downloadCandidate(candidate: MediaDownloader.Candidate) {
        val tab = activeTab
        if (tab == null || tab.isPrivate) {
            toast(tr("در حالت ناشناس دانلود ذخیره نمی‌شود.", "Downloads are not saved in private mode."))
            return
        }
        val url = candidate.url
        if (url.startsWith("data:", ignoreCase = true) || url.startsWith("blob:", ignoreCase = true)) {
            downloadUrl(url, mimetype = null)
            return
        }
        val lower = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val isHls = candidate.kind == "hls" || lower.endsWith(".m3u8")
        if (!isHls) {
            downloadUrl(url, referer = tab.url)
            return
        }
        if (mediaDownloadingLabel != null) {
            toast(tr("یک دانلود دیگر در حال انجام است.", "Another download is already in progress."))
            return
        }
        val pageUrl = tab.url
        val name = MediaDownloader.fileNameFor(url, "hls", candidate.label, ".ts")
        mediaDownloadingLabel = candidate.label.ifBlank { name }
        mediaDownloadProgressText = tr("در حال آماده‌سازی…", "Preparing…")
        val userAgent = tab.webView.settings.userAgentString ?: defaultUserAgent
        val cookie = CookieManager.getInstance().getCookie(url)
        MediaDownloader.downloadHls(
            playlistUrl = url,
            pageUrl = pageUrl,
            userAgent = userAgent,
            cookie = cookie,
            dir = downloadDir(),
            preferredName = name,
            onProgress = { done, total ->
                mediaDownloadProgressText = tr("بخش $done از $total", "Segment $done of $total")
            },
            onDone = { file, error ->
                mediaDownloadingLabel = null
                mediaDownloadProgressText = ""
                when {
                    file != null -> {
                        registerLocalDownload(file, MediaDownloader.mimeForKind("video", file.name))
                        toast(tr("ذخیره شد: ${file.name}", "Saved: ${file.name}"))
                    }
                    error == "encrypted" -> toast(
                        tr(
                            "این ویدیو رمزنگاری‌شده (AES) است و دانلود مستقیم ندارد.",
                            "This video is encrypted (AES) and cannot be downloaded directly.",
                        ),
                    )
                    error == "empty" -> toast(
                        tr("این پخش‌کننده بخش قابل دانلودی ندارد.", "This playlist has no downloadable segments."),
                    )
                    else -> toast(tr("دانلود این رسانه ممکن نشد.", "Could not download this media."))
                }
            },
        )
    }

    /** Runs in the page context to fetch a blob: URL and send its bytes back to Kaveh. */
    private fun downloadBlobFromPage(url: String, name: String, mime: String) {
        val wv = activeTab?.webView
        if (wv == null) {
            toast(tr("ذخیرهٔ این فایل ممکن نشد.", "Could not save this file."))
            return
        }
        val requestId = "blob-${System.currentTimeMillis()}-${++blobCounter}"
        pendingBlobs[requestId] = name to mime
        val urlJson = JSONObject.quote(url)
        val idJson = JSONObject.quote(requestId)
        val js = """
(function(){
  function fail(){ try { KavehBridge.onBlobData($idJson, ''); } catch (e) {} }
  try {
    fetch($urlJson).then(function(r){ return r.blob(); }).then(function(b){
      var fr = new FileReader();
      fr.onload = function(){
        try {
          var s = String(fr.result || '');
          var i = s.indexOf(',');
          KavehBridge.onBlobData($idJson, i >= 0 ? s.substring(i + 1) : '');
        } catch (e) { fail(); }
      };
      fr.onerror = fail;
      fr.readAsDataURL(b);
    }).catch(fail);
  } catch (e) { fail(); }
})()
"""
        runCatching { wv.evaluateJavascript(js, null) }.onFailure {
            pendingBlobs.remove(requestId)
            toast(tr("ذخیرهٔ این فایل ممکن نشد.", "Could not save this file."))
        }
    }

    /** Bridge exposed to pages as window.KavehBridge; receives fetched blob bytes. */
    inner class KavehJsBridge {
        @JavascriptInterface
        fun onBlobData(requestId: String, base64: String) {
            val entry = synchronized(pendingBlobs) { pendingBlobs.remove(requestId) } ?: return
            if (base64.isBlank()) {
                Handler(Looper.getMainLooper()).post {
                    toast(tr("ذخیرهٔ این فایل ممکن نشد.", "Could not save this file."))
                }
                return
            }
            val out = MediaDownloader.uniqueFile(downloadDir(), entry.first)
            val ok = MediaDownloader.decodeBase64ToFile(base64, out)
            val mime = entry.second.ifBlank { MediaDownloader.mimeForKind("video", out.name) }
            Handler(Looper.getMainLooper()).post {
                if (ok) {
                    registerLocalDownload(out, mime)
                    toast(tr("ذخیره شد: ${out.name}", "Saved: ${out.name}"))
                } else {
                    toast(tr("ذخیرهٔ این فایل ممکن نشد.", "Could not save this file."))
                }
            }
        }
    }

    /** App-private Downloads folder for HLS/blob/data saves. */
    private fun downloadDir(): File {
        val base = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(activity.filesDir, "downloads")
        if (!base.exists()) base.mkdirs()
        return base
    }

    /**
     * Saves [url] through the loopback Xray proxy without DownloadManager, because
     * DownloadManager bypasses WebView's proxy override. Keeps downloads fail-closed.
     */
    private fun downloadThroughLocalProxy(
        url: String,
        fileName: String,
        mimetype: String?,
        userAgent: String,
        referer: String?,
    ) {
        toast(tr("دانلود از پروکسی کاوه شروع شد…", "Download started through Kaveh proxy…"))
        Thread {
            val main = Handler(Looper.getMainLooper())
            val result = runCatching {
                val proxy = ir.kaveh.browser.browser.ProxyController.javaProxy()
                    ?: throw IllegalStateException("no_proxy")
                val c = URL(url).openConnection(proxy) as java.net.HttpURLConnection
                c.instanceFollowRedirects = true
                c.connectTimeout = 20000
                c.readTimeout = 60000
                c.setRequestProperty("User-Agent", userAgent)
                if (!referer.isNullOrBlank()) c.setRequestProperty("Referer", referer)
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrBlank()) c.setRequestProperty("Cookie", cookie)
                if (c.responseCode !in 200..299) {
                    c.disconnect()
                    throw IllegalStateException("HTTP ${c.responseCode}")
                }
                val out = MediaDownloader.uniqueFile(downloadDir(), safeName(fileName, "kaveh-download"))
                c.inputStream.use { input ->
                    FileOutputStream(out).use { fos ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            fos.write(buf, 0, n)
                        }
                    }
                }
                c.disconnect()
                out
            }
            val out = result.getOrNull()
            main.post {
                if (out != null) {
                    registerLocalDownload(out, mimetype ?: MediaDownloader.mimeForKind("video", out.name))
                    toast(tr("ذخیره شد: ${out.name}", "Saved: ${out.name}"))
                } else {
                    toast(tr("دانلود از پروکسی ناموفق بود.", "Download through the proxy failed."))
                }
            }
        }.start()
    }

    /** Records a file saved directly by Kaveh (not by DownloadManager) in the downloads list. */
    private fun registerLocalDownload(out: File, mime: String) {
        App.store.addDownload(
            DownloadItem(
                id = -System.currentTimeMillis(),
                fileName = out.name,
                url = out.toURI().toString(),
                mimeType = mime,
                localPath = out.absolutePath,
                sizeBytes = out.length(),
                status = DownloadItem.STATUS_DONE,
            ),
        )
    }

    private fun safeName(name: String, fallback: String): String =
        MediaDownloader.safeName(name, fallback)

    private fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val GROUP_COLORS = 8

        private const val PRIVATE_PROFILE_PREFIX = "kaveh-incognito-"
        private const val PROFILE_DELETE_RETRIES = 6
        private const val PROFILE_DELETE_RETRY_MS = 400L

        private const val DESKTOP_VIEWPORT_SCRIPT = """
(function() {
  try {
    var ua = navigator.userAgent || '';
    if (/Mobile|Android/i.test(ua)) return;
    try {
      if (navigator.userAgentData) {
        Object.defineProperty(navigator.userAgentData, 'mobile', { get: function() { return false; } });
        Object.defineProperty(navigator.userAgentData, 'platform', { get: function() { return 'Linux'; } });
      }
    } catch (e) {}
    function applyViewport() {
      var head = document.head;
      if (!head) return;
      var metas = head.querySelectorAll('meta[name="viewport"]');
      for (var i = 0; i < metas.length; i++) {
        if (metas[i].id !== 'kaveh-desktop-viewport') metas[i].setAttribute('name', 'kaveh-viewport');
      }
      var el = document.getElementById('kaveh-desktop-viewport');
      if (!el) {
        el = document.createElement('meta');
        el.id = 'kaveh-desktop-viewport';
        el.setAttribute('name', 'viewport');
        head.appendChild(el);
      }
      if (el.getAttribute('content') !== 'width=980') el.setAttribute('content', 'width=980');
    }
    applyViewport();
    document.addEventListener('DOMContentLoaded', applyViewport);
    var attempts = 0;
    var timer = setInterval(function() {
      applyViewport();
      if (++attempts > 12) clearInterval(timer);
    }, 120);
    function watch() {
      try {
        var root = document.documentElement;
        if (!root || !window.MutationObserver) return;
        new MutationObserver(function(muts) {
          for (var m = 0; m < muts.length; m++) {
            var added = muts[m].addedNodes;
            for (var a = 0; a < added.length; a++) {
              var n = added[a];
              if (n && n.nodeName === 'META' && /viewport/i.test(n.getAttribute('name') || '')) {
                applyViewport();
                return;
              }
            }
          }
        }).observe(root, { childList: true, subtree: true });
      } catch (e) {}
    }
    if (document.documentElement) watch();
    else document.addEventListener('DOMContentLoaded', watch);
  } catch (e) {}
})();
"""
    }
}
