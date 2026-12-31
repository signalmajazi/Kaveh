package ir.kaveh.browser.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.widget.Toast
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.TabGroup
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.AdSlot
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.util.Support

@Composable
fun BrowserScreen(activity: Activity, nav: NavState, tabs: TabManager) {
    BrowserScreenContent(activity = activity, nav = nav, tabs = tabs)
}

@Composable
private fun BrowserScreenContent(activity: Activity, nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }

    var editing by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var showFind by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var readerLoading by remember { mutableStateOf(false) }
    var readerTitle by remember { mutableStateOf<String?>(null) }
    var readerText by remember { mutableStateOf("") }
    var readerFont by remember { mutableStateOf(17f) }

    val tab = tabs.activeTab
    val inPrivate = tab?.isPrivate == true
    val showBottomBar = App.theme.config.showBottomBar
    val activeGroup = tab?.groupId?.let { gid -> tabs.groups.firstOrNull { it.id == gid } }

    // If the browser opens with no live tab (first launch or after closing the last tab),
    // create one lazily.
    LaunchedEffect(tabs.activeTabId) {
        if (tabs.activeTab == null) {
            tabs.newTab()
        }
    }

    BackHandler(enabled = tabs.canGoBack()) {
        tabs.goBack()
    }

    BackHandler(enabled = readerLoading || readerTitle != null) {
        readerLoading = false
        readerTitle = null
        readerText = ""
    }

    // Highest priority: leaving the address bar closes editing before navigating back.
    BackHandler(enabled = editing) {
        editing = false
        focus.clearFocus()
    }

    // Back closes the open overflow menu/sheets before leaving the page.
    BackHandler(enabled = showMenu) {
        showMenu = false
    }
    BackHandler(enabled = showGroupPicker) {
        showGroupPicker = false
    }
    BackHandler(enabled = showFind) {
        showFind = false
    }

    fun submitAddress() {
        val text = address.trim()
        editing = false
        focus.clearFocus()
        if (text.isNotEmpty()) tabs.navigate(text)
    }

    fun startEditing() {
        val current = tabs.activeTab
        address = if (current == null || current.isNewTabPage) "" else current.url
        editing = true
    }

    fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    fun shareCurrent() {
        val active = tabs.activeTab
        val url = active?.url
        if (url.isNullOrBlank()) return
        val title = active.title.trim()
        val shareText = if (title.isNotBlank() && title != url) {
            "$title\n$url"
        } else {
            url
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { url })
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            activity.startActivity(Intent.createChooser(send, tr("اشتراک‌گذاری صفحه", "Share page")))
        }
    }

    fun screenshot() {
        if (inPrivate) {
            toast(tr("در حالت ناشناس اسکرین‌شات ذخیره نمی‌شود.", "Screenshots are not saved in private mode."))
            return
        }
        val path = tabs.captureScreenshot()
        if (path != null) {
            toast(tr("اسکرین‌شات ذخیره شد: $path", "Screenshot saved: $path"))
        } else {
            toast(tr("تهیهٔ اسکرین‌شات ممکن نشد.", "Could not take a screenshot."))
        }
    }

    fun copyReaderText() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val copied = runCatching {
            clipboard?.setPrimaryClip(ClipData.newPlainText(tr("متن صفحه", "Page text"), readerText))
        }.isSuccess && clipboard != null
        toast(if (copied) tr("متن کپی شد.", "Text copied.") else tr("کپی متن ممکن نشد.", "Could not copy the text."))
    }

    fun openSupport() {
        if (!Support.openEmail(context)) {
            toast(tr("برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}", "No email app found; support address copied: ${Support.EMAIL}"))
        }
    }

    fun openReader() {
        readerLoading = true
        readerTitle = ""
        readerText = ""
        tabs.extractArticle { title, text ->
            readerLoading = false
            if (text.isBlank()) {
                readerTitle = null
                readerText = ""
                toast(tr("متنی برای حالت مطالعه در این صفحه پیدا نشد.", "No text was found for Reader mode on this page."))
            } else {
                readerTitle = title.ifBlank {
                    tabs.activeTab?.title?.ifBlank { tr("حالت مطالعه", "Reader mode") } ?: tr("حالت مطالعه", "Reader mode")
                }
                readerText = text
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(kavehScreenBackground(p.bgBase))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            // ------------------------------------------------------------ compact top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.glassStrong)
                    .statusBarsPadding()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChromeIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = tr("بازگشت", "Back"),
                    onClick = {
                        if (tabs.canGoBack()) tabs.goBack() else nav.back()
                    },
                )
                AccountMenuButton(onClick = { nav.go(KavehScreen.SYNC) })
                Spacer(Modifier.width(2.dp))

                val pillShape = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(pillShape)
                        .background(if (editing) Color.White else p.glass)
                        .border(1.dp, if (editing) p.accent else p.border, pillShape)
                        .let { m ->
                            if (editing) m else m.clickable { startEditing() }
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val newTabPage = tab?.isNewTabPage == true || tab?.url.isNullOrBlank()
                    val secure = tab?.url?.startsWith("https://", ignoreCase = true) == true
                    Icon(
                        imageVector = when {
                            newTabPage -> Icons.Outlined.Search
                            secure -> Icons.Outlined.Lock
                            else -> Icons.Outlined.LockOpen
                        },
                        contentDescription = null,
                        tint = when {
                            newTabPage -> p.accent
                            secure -> p.success
                            else -> p.textMuted
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    if (editing) {
                        BasicTextField(
                            value = address,
                            onValueChange = { address = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester),
                            textStyle = TextStyle(color = p.text, fontSize = 15.sp),
                            cursorBrush = SolidColor(p.accent),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { submitAddress() }),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (address.isEmpty()) {
                                        Text(
                                            text = tr("نشانی یا عبارت جست‌وجو", "Search or type a URL"),
                                            color = p.textMuted,
                                            fontSize = 14.sp,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        if (address.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { address = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = tr("پاک‌کردن", "Clear"),
                                    tint = p.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (newTabPage) {
                                tr("جست‌وجو یا تایپ نشانی اینترنتی", "Search or type a web address")
                            } else {
                                tab?.url?.takeIf { it.isNotBlank() } ?: tr("صفحهٔ جدید", "New page")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (newTabPage) p.textMuted else p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))
                ChromeIconButton(
                    icon = if (tabs.progress in 1..98) Icons.Outlined.Close else Icons.Outlined.Refresh,
                    contentDescription = tr("بارگذاری مجدد", "Reload"),
                    onClick = { if (tabs.progress in 1..98) tabs.stopLoading() else tabs.reload() },
                )
                if (!showBottomBar) {
                    ChromeIconButton(
                        icon = Icons.Outlined.Tab,
                        contentDescription = tr("تب‌ها", "Tabs"),
                        onClick = {
                            tabs.capturePreview()
                            nav.go(KavehScreen.TABS)
                        },
                    )
                    ChromeIconButton(
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = tr("منو", "Menu"),
                        onClick = { showMenu = true },
                    )
                }
            }
            HorizontalDivider(color = p.border, thickness = 1.dp)

            if (editing) {
                LaunchedEffect(Unit) {
                    runCatching { focusRequester.requestFocus() }
                }
            }

            if (tabs.progress in 1..98) {
                LinearProgressIndicator(
                    progress = { tabs.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = p.accent,
                    trackColor = Color.Transparent,
                )
            }

            // Reserved ad slot inside browser search (shown only when a slot id is built in).
            if (editing && BuildConfig.AD_SLOT_ID.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
                }
            }

            if (showFind) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KavehTextField(
                        value = findText,
                        onValueChange = {
                            findText = it
                            tabs.findInPage(it)
                        },
                        placeholder = tr("جست‌وجو در صفحه", "Find in page"),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { tabs.findInPage(findText) }),
                        leadingIcon = Icons.Outlined.FindInPage,
                    )
                    Spacer(Modifier.width(4.dp))
                    ChromeIconButton(
                        icon = Icons.Outlined.ExpandLess,
                        contentDescription = tr("قبلی", "Previous"),
                        onClick = { tabs.findNext(false) },
                    )
                    ChromeIconButton(
                        icon = Icons.Outlined.ExpandMore,
                        contentDescription = tr("بعدی", "Next"),
                        onClick = { tabs.findNext(true) },
                    )
                    ChromeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = tr("بستن", "Close"),
                        onClick = {
                            showFind = false
                            tabs.clearFind()
                        },
                    )
                }
            }

            // ---------------------------------------------------------------- page area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(Color.White)
                    .then(if (showBottomBar || activeGroup != null) Modifier else Modifier.navigationBarsPadding()),
            ) {
                val liveTab = tabs.activeTab
                if (liveTab != null) {
                    val showsStartPage = liveTab.isNewTabPage || liveTab.url.isBlank()
                    if (showsStartPage) {
                        // Built-in Kaveh search page for new tabs instead of a blank WebView.
                        ChromeStartPage(
                            nav = nav,
                            onOpenUrl = { url ->
                                tabs.navigate(url, liveTab.id)
                            },
                            modifier = Modifier.fillMaxSize(),
                            isPrivate = liveTab.isPrivate,
                        )
                    } else {
                        key(liveTab.id) {
                            AndroidView(
                                factory = { ctx ->
                                    // مثل کروم: کشیدن صفحه به پایین در بالای سایت، صفحه را تازه می‌کند.
                                    val swipe = SwipeRefreshLayout(ctx)
                                    swipe.setColorSchemeColors(0xFF1A73E8.toInt())
                                    val webView = liveTab.webView
                                    (webView.parent as? ViewGroup)?.removeView(webView)
                                    swipe.addView(
                                        webView,
                                        ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        ),
                                    )
                                    swipe.setOnChildScrollUpCallback { _, _ ->
                                        webView.scrollY > 0 || webView.canScrollVertically(-1)
                                    }
                                    swipe.setOnRefreshListener {
                                        tabs.reload()
                                        swipe.postDelayed({ swipe.isRefreshing = false }, 850L)
                                    }
                                    swipe
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White),
                            )
                        }
                    }
                }

                val error = tabs.pageError
                if (error != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0B1F1C).copy(alpha = 0.28f))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassCard(strong = true, modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                            Text(
                                text = tr("بارگذاری ممکن نشد", "Could not load"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = tr("تلاش دوباره", "Try again"),
                                    onClick = {
                                        tabs.reload()
                                    },
                                )
                            }
                        }
                    }
                }

                // Chrome-like SSL interstitial: the user can go back or explicitly continue
                // (unsafe) instead of the page being blocked forever.
                val ssl = tabs.sslWarning
                if (ssl != null && ssl.tabId == tab?.id) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0B1F1C).copy(alpha = 0.32f))
                            .padding(18.dp)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassCard(strong = true, modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                            Text(
                                text = tr("این اتصال امن نیست", "Your connection is not private"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Spacer(Modifier.height(6.dp))
                            if (ssl.host.isNotBlank()) {
                                Text(
                                    text = ssl.host,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.accent,
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = tr(
                                    "گواهی امنیتی این سایت معتبر نیست. ممکن است کسی در حال جعل اطلاعات باشد تا خود را به‌جای این سایت جا بزند. اگر ادامه دهید، اطلاعاتی که در این سایت وارد می‌کنید (مثل رمز یا پیام) ممکن است دیده شود.",
                                    "This site’s security certificate is not valid. Someone may be impersonating the site to steal your information. If you continue, anything you enter here (such as passwords or messages) could be seen.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = tr("بازگشت (توصیه‌شده)", "Back to safety (recommended)"),
                                    onClick = { tabs.cancelSslWarning() },
                                )
                                PillButton(
                                    text = tr("ادامه (ناامن)", "Continue (unsafe)"),
                                    filled = false,
                                    onClick = { tabs.proceedSslWarning() },
                                )
                            }
                        }
                    }
                }

                // Chrome-style suggestion panel: drops down over the page while the address bar
                // is being edited. First row is the direct action, followed by matching local
                // recent searches, history, bookmarks and shortcuts. Nothing is sent to a server.
                if (editing && address.isNotBlank()) {
                    val engine = store.searchEngine()
                    val historySnapshot = if (inPrivate) emptyList() else store.history.toList()
                    val bookmarkSnapshot = if (inPrivate) emptyList() else store.bookmarks.toList()
                    val quickSnapshot = if (inPrivate) emptyList() else store.quickLinks.toList()
                    val recentSnapshot = if (inPrivate) emptyList() else store.recentSearches.toList()
                    val suggestions = remember(
                        address,
                        engine,
                        historySnapshot,
                        bookmarkSnapshot,
                        quickSnapshot,
                        recentSnapshot,
                    ) {
                        ir.kaveh.browser.browser.SearchSuggestions.build(
                            query = address,
                            engine = engine,
                            history = historySnapshot,
                            bookmarks = bookmarkSnapshot,
                            quickLinks = quickSnapshot,
                            recentSearches = recentSnapshot,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .clickable(interactionSource = interaction, indication = null) {}
                            .padding(bottom = 6.dp),
                    ) {
                        suggestions.forEachIndexed { index, item ->
                            val icon = when (item.kind) {
                                ir.kaveh.browser.browser.SuggestionKind.SEARCH -> Icons.Outlined.Search
                                ir.kaveh.browser.browser.SuggestionKind.RECENT_SEARCH -> Icons.Outlined.Schedule
                                ir.kaveh.browser.browser.SuggestionKind.HISTORY -> Icons.Outlined.History
                                ir.kaveh.browser.browser.SuggestionKind.BOOKMARK -> Icons.Outlined.Star
                                ir.kaveh.browser.browser.SuggestionKind.QUICK_LINK -> Icons.Outlined.Public
                            }
                            if (index > 0) {
                                HorizontalDivider(color = Color(0xFFEDEFF2), thickness = 1.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editing = false
                                        focus.clearFocus()
                                        address = item.url
                                        tabs.navigate(item.url)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (item.kind == ir.kaveh.browser.browser.SuggestionKind.SEARCH) p.accent else Color(0xFF5F6368),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.text,
                                        color = Color(0xFF202124),
                                        fontSize = 15.sp,
                                        fontWeight = if (item.kind == ir.kaveh.browser.browser.SuggestionKind.SEARCH) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            color = Color(0xFF5F6368),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------------- bottom bar
            // Like Chrome, when the active tab lives in a group the group's strip (name, "+" and
            // one favicon chip per tab) sits above the regular toolbar; the toolbar itself is
            // always reachable so menu, tabs and home keep working inside groups.
            // The group strip is shown for every grouped tab even when the regular bottom bar
            // is turned off, so a grouped tab always behaves and looks like Chrome/Brave.
            if (activeGroup != null) {
                ChromeGroupStrip(
                    tabs = tabs,
                    group = activeGroup,
                    activeTabId = tab?.id,
                    bottomInset = !showBottomBar,
                    onNewTab = { tabs.newTab(null, groupId = activeGroup.id) },
                )
            }
            if (showBottomBar) {
                val barInk = p.text
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NtpBackground)
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp)
                        .height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // RTL row mirrors the physical order: home (right), +, tab pill, menu (left).
                    ChromeBottomSlot(onClick = {
                        tabs.capturePreview()
                        nav.home()
                    }) {
                        ChromeBottomIcon(painterResource(R.drawable.ic_kv_home), tr("خانه", "Home"), barInk)
                    }
                    ChromeBottomSlot(onClick = {
                        tabs.capturePreview()
                        val owner = tabs.activeTab
                        tabs.newTab(
                            null,
                            isPrivate = owner?.isPrivate == true,
                        )
                        nav.replace(KavehScreen.BROWSER)
                    }) {
                        ChromeBottomIcon(painterResource(R.drawable.ic_kv_plus), tr("تب جدید", "New tab"), barInk)
                    }
                    ChromeBottomSlot(onClick = {
                        tabs.capturePreview()
                        nav.go(KavehScreen.TABS)
                    }) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.6.dp, barInk, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = JalaliDate.toPersianDigits(tabs.tabs.size.toString()),
                                color = barInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    ChromeBottomSlot(onClick = { showMenu = true }) {
                        ChromeBottomIcon(painterResource(R.drawable.ic_kv_menu), tr("منو", "Menu"), barInk)
                    }
                }
            }
        }

        // ---------------------------------------------------------------- menu overlay
        if (showMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B1F1C).copy(alpha = 0.32f))
                    .clickable(interactionSource = interaction, indication = null) { showMenu = false },
            ) {
                val host = tabs.activeTab?.url?.let { UrlUtils.hostOf(it) }
                val bookmarked = !inPrivate && tabs.activeTab?.url?.let { store.isBookmarked(it) } == true
                GlassCard(
                    strong = true,
                    radius = 24.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(10.dp),
                    contentPadding = PaddingValues(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp, bottom = 8.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(p.border),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = interaction, indication = null) {}
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (host != null) {
                            Text(
                                text = host,
                                style = MaterialTheme.typography.labelMedium,
                                color = p.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                            val pageUrl = tabs.activeTab?.url.orEmpty()
                            val myRating = if (inPrivate) 0 else store.siteRating(pageUrl)
                            val highlighted = !inPrivate && store.highlightUrl.isNotBlank() &&
                                UrlUtils.hostOf(store.highlightUrl) == host
                            if (!inPrivate) Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr("امتیاز شما:", "Your rating:"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                )
                                Spacer(Modifier.width(4.dp))
                                for (star in 1..5) {
                                    Icon(
                                        imageVector = if (star <= myRating) {
                                            Icons.Outlined.Star
                                        } else {
                                            Icons.Outlined.StarBorder
                                        },
                                        contentDescription = "$star",
                                        tint = if (star <= myRating) p.accent else p.textMuted,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                store.rateSite(pageUrl, if (myRating == star) 0 else star)
                                            }
                                            .padding(3.dp),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (!highlighted) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkAdd,
                                        contentDescription = tr("هایلایت سایت", "Highlight site"),
                                        tint = p.accent,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                store.setHighlight(
                                                    pageUrl,
                                                    tabs.activeTab?.title.orEmpty(),
                                                )
                                                toast(
                                                    tr(
                                                        "این سایت برای استوری ذخیره شد.",
                                                        "Saved this site as a story highlight.",
                                                    ),
                                                )
                                            }
                                            .padding(4.dp),
                                    )
                                }
                            }
                        }
                        MenuItem(
                            iconRes = R.drawable.ic_kv_plus,
                            title = tr("تب جدید", "New tab"),
                            onClick = {
                                showMenu = false
                                tabs.newTab(
                                    null,
                                    isPrivate = inPrivate,
                                )
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_incognito,
                            title = tr("تب ناشناس جدید", "New private tab"),
                            subtitle = tr("تاریخچه ذخیره نمی‌شود؛ کوکی‌ها فقط تا بستن تب", "History is not saved; cookies last only until the tab closes"),
                            onClick = {
                                showMenu = false
                                tabs.newTab(null, isPrivate = true)
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_child,
                            title = tr("تب داخلی جدید", "New nested tab"),
                            subtitle = tr("این صفحه به‌صورت تب تودرتو زیر همین تب باز می‌شود", "This page opens as a nested tab under this tab"),
                            onClick = {
                                showMenu = false
                                val current = tabs.activeTab
                                if (current != null) {
                                    val child = tabs.openChildTab(
                                        if (current.isNewTabPage) "" else current.url,
                                        current.id,
                                    )
                                    tabs.selectTab(child.id)
                                }
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_group,
                            title = tr("افزودن به گروه…", "Add to group…"),
                            subtitle = tr("گروه‌بندی رنگی و قابل جمع‌شدن تب‌ها", "Color-coded collapsible tab groups"),
                            onClick = {
                                showMenu = false
                                if (tabs.activeTab != null) showGroupPicker = true
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_grid,
                            title = tr("همهٔ تب‌ها", "All tabs"),
                            onClick = {
                                showMenu = false
                                tabs.capturePreview()
                                nav.go(KavehScreen.TABS)
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_reading,
                            title = tr("فهرست خواندن", "Reading list"),
                            subtitle = tr("${store.readingList.size} مورد برای خواندن بعدی", "${store.readingList.size} items to read later"),
                            onClick = {
                                showMenu = false
                                nav.go(KavehScreen.READING_LIST)
                            },
                        )
                        if (!inPrivate) {
                            MenuItem(
                                iconRes = R.drawable.ic_kv_bookmark,
                                title = if (bookmarked) tr("حذف از بوکمارک‌ها", "Remove bookmark") else tr("افزودن به بوکمارک‌ها", "Add bookmark"),
                                onClick = {
                                    val current = tabs.activeTab
                                    if (current != null && current.url.isNotBlank()) {
                                        if (bookmarked) {
                                            store.removeBookmark(current.url)
                                            toast(tr("از بوکمارک‌ها حذف شد.", "Removed from bookmarks."))
                                        } else {
                                            store.addBookmark(current.title, current.url)
                                            toast(tr("به بوکمارک‌ها اضافه شد.", "Added to bookmarks."))
                                        }
                                    }
                                    showMenu = false
                                },
                            )
                        }
                        MenuItem(
                            icon = Icons.Outlined.FindInPage,
                            title = tr("جست‌وجو در صفحه", "Find in page"),
                            onClick = {
                                showMenu = false
                                showFind = true
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_reading,
                            title = tr("حالت مطالعه", "Reader mode"),
                            subtitle = tr("نمایش تمیز متن صفحه", "Clean page text view"),
                            onClick = {
                                showMenu = false
                                openReader()
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.AutoAwesome,
                            title = tr("هوش کاوه", "Kaveh AI"),
                            subtitle = if (App.entitlement.has(Feature.AI_SUMMARY)) {
                                tr("خلاصه و پرسش هوشمند", "Smart summary and questions")
                            } else {
                                tr("در پلن کاوه پلاس", "On Kaveh Plus")
                            },
                            onClick = {
                                showMenu = false
                                nav.go(KavehScreen.AI)
                            },
                        )
                        MenuItem(
                            iconRes = R.drawable.ic_kv_share,
                            title = tr("اشتراک‌گذاری نشانی", "Share link"),
                            onClick = {
                                showMenu = false
                                shareCurrent()
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.PhotoCamera,
                            title = tr("اسکرین‌شات", "Screenshot"),
                            onClick = {
                                showMenu = false
                                screenshot()
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.Print,
                            title = tr("ذخیرهٔ صفحه به PDF", "Save page as PDF"),
                            subtitle = tr("در پنجرهٔ چاپ، «ذخیره به PDF» را انتخاب کنید", "In the print dialog, choose “Save as PDF”"),
                            onClick = {
                                showMenu = false
                                if (inPrivate) {
                                    toast(tr("در حالت ناشناس PDF ذخیره نمی‌شود.", "PDFs are not saved in private mode."))
                                } else if (!tabs.printActivePage()) {
                                    toast(
                                        tr(
                                            "این صفحه را نمی‌توان به PDF ذخیره کرد.",
                                            "This page cannot be saved as a PDF.",
                                        ),
                                    )
                                }
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.Download,
                            title = tr("دانلود ویدیو/صدا از این صفحه", "Download video/audio on this page"),
                            subtitle = tr(
                                "پیدا کردن رسانه‌های قابل دانلود، حتی بدون دکمهٔ دانلود",
                                "Find downloadable media even when the page has no download button",
                            ),
                            onClick = {
                                showMenu = false
                                tabs.findMedia()
                            },
                        )

                        Spacer(Modifier.height(4.dp))
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                            SwitchRow(
                                title = tr("حالت دسکتاپ", "Desktop mode"),
                                checked = store.desktopMode,
                                onCheckedChange = {
                                    store.updateDesktopMode(it)
                                    tabs.applySettingsToAll()
                                },
                            )
                            SwitchRow(
                                title = tr("کاهش مصرف داده", "Data saver"),
                                subtitle = tr(
                                    "تصاویر خودکار بارگذاری نمی‌شوند",
                                    "Images are not loaded automatically",
                                ),
                                checked = store.dataSaver,
                                onCheckedChange = {
                                    store.updateDataSaver(it)
                                    tabs.applySettingsToAll()
                                },
                            )
                        }

                        MenuItem(
                            icon = Icons.Outlined.Shield,
                            title = tr("آمار مسدودسازی تبلیغات", "Ad-blocking statistics"),
                            subtitle = tr(
                                "امروز ${abNum(store.blockedToday)} مورد مسدود شد",
                                "${abNum(store.blockedToday)} blocked today",
                            ),
                            onClick = {
                                showMenu = false
                                nav.go(KavehScreen.AD_BLOCK_STATS)
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.SupportAgent,
                            title = tr("پشتیبانی", "Support"),
                            subtitle = tr(
                                "برای دیدن نشانی ایمیل، این گزینه را بزنید",
                                "Tap to reveal the support email",
                            ),
                            onClick = {
                                showMenu = false
                                openSupport()
                            },
                        )
                        MenuItem(
                            icon = Icons.Outlined.Settings,
                            title = tr("تنظیمات", "Settings"),
                            onClick = {
                                showMenu = false
                                nav.go(KavehScreen.SETTINGS)
                            },
                        )
                    }
                }
            }
        }

        // ---------------------------------------------------------------- link action menu
        val linkTarget = tabs.linkMenuTarget
        if (linkTarget != null && !editing && !readerLoading && readerTitle == null) {
            LinkMenuSheet(
                activity = activity,
                nav = nav,
                tabs = tabs,
                target = linkTarget,
                onDismiss = { tabs.dismissLinkMenu() },
            )
        }

        // ---------------------------------------------------------------- group picker
        if (showGroupPicker) {
            val current = tabs.activeTab
            if (current != null) {
                GroupPickerDialog(
                    tabId = current.id,
                    tabs = tabs,
                    onDismiss = { showGroupPicker = false },
                )
            } else {
                showGroupPicker = false
            }
        }

        // ---------------------------------------------------------------- media downloader
        if (tabs.showMediaPicker) {
            MediaDownloadSheet(tabs = tabs)
        }

        // ---------------------------------------------------------------- reader overlay
        if (readerLoading || readerTitle != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bgBase)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .clickable(interactionSource = interaction, indication = null) {},
            ) {
                if (readerLoading) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = p.accent)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tr("در حال آماده‌سازی متن…", "Preparing text…"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChromeIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = tr("بستن حالت مطالعه", "Close reader mode"),
                                onClick = {
                                    readerTitle = null
                                    readerText = ""
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = readerTitle ?: tr("حالت مطالعه", "Reader mode"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tr("حالت مطالعه", "Reader mode"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.accent,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChromeIconButton(
                                icon = Icons.Outlined.Remove,
                                contentDescription = tr("کوچک‌تر", "Smaller"),
                                onClick = { readerFont = (readerFont - 1f).coerceIn(13f, 26f) },
                            )
                            Text(
                                text = "${readerFont.toInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.textMuted,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            ChromeIconButton(
                                icon = Icons.Outlined.Add,
                                contentDescription = tr("بزرگ‌تر", "Larger"),
                                onClick = { readerFont = (readerFont + 1f).coerceIn(13f, 26f) },
                            )
                            Spacer(Modifier.weight(1f))
                            ChromeIconButton(
                                icon = Icons.Outlined.ContentCopy,
                                contentDescription = tr("کپی متن", "Copy text"),
                                onClick = { copyReaderText() },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            radius = 22.dp,
                            strong = true,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 20.dp),
                            ) {
                                Text(
                                    text = readerText,
                                    style = TextStyle(
                                        color = p.text,
                                        fontSize = readerFont.sp,
                                        lineHeight = (readerFont * 1.9f).sp,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Chrome-style bottom strip shown while the active tab belongs to a tab group.
 * Left (start in LTR): a chevron that collapses the strip back to the regular toolbar and a
 * "+" that opens a new tab inside the same group. Then a horizontally scrollable row of round
 * favicon chips — one per tab of the group — where the active chip gets a coloured ring and a
 * small close "×" badge, just like Chrome's group strip.
 */
@Composable
private fun ChromeGroupStrip(
    tabs: TabManager,
    group: TabGroup,
    activeTabId: String?,
    bottomInset: Boolean = false,
    onNewTab: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val tone = groupColor(group.colorIndex)
    val groupTabs = tabs.tabs.filter { it.groupId == group.id }
    val listState = rememberLazyListState()

    LaunchedEffect(activeTabId, groupTabs.size, group.id) {
        val index = groupTabs.indexOfFirst { it.id == activeTabId }
        if (index >= 0) runCatching { listState.animateScrollToItem(index) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.bgBase)
            .then(if (bottomInset) Modifier.navigationBarsPadding() else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        Box(
            modifier = Modifier
                .padding(start = 6.dp, end = 4.dp)
                .size(width = 8.dp, height = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(tone),
        )
        Text(
            text = group.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tone,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = 90.dp)
                .padding(end = 4.dp),
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable { onNewTab() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = tr("تب جدید در گروه", "New tab in group"),
                tint = p.text,
                modifier = Modifier.size(22.dp),
            )
        }
        LazyRow(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(groupTabs, key = { it.id }) { item ->
                val active = item.id == activeTabId
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (!active) tabs.selectTab(item.id)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(p.glassStrong)
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) tone else p.border,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        TabFavicon(tab = item, fg = p.textMuted, size = 18.dp)
                    }
                    if (active) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(tone)
                                .clickable { tabs.closeTab(item.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = tr("بستن تب", "Close tab"),
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ChromeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = p.text,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RowScope.ChromeBottomSlot(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ChromeBottomIcon(painter: Painter, description: String, tint: Color) {
    Icon(
        painter = painter,
        contentDescription = description,
        tint = tint,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun ChromeBottomButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val tint = if (enabled) p.text else p.textMuted.copy(alpha = 0.35f)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) p.textMuted else tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MediaDownloadSheet(tabs: TabManager) {
    val p = LocalKavehPalette.current
    ChromeDialogCard(
        title = tr("دانلود رسانه از صفحه", "Download media from this page"),
        onDismiss = { tabs.closeMediaPicker() },
    ) {
        val running = tabs.mediaDownloadingLabel
        if (running != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.accent.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = p.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("در حال دانلود: $running", "Downloading: $running"),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tabs.mediaDownloadProgressText.isNotBlank()) {
                        Text(
                            text = tabs.mediaDownloadProgressText,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        when {
            tabs.mediaScanning -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = p.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tr("در حال جست‌وجوی ویدیو و صدا…", "Scanning for video and audio…"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted,
                )
            }
            tabs.mediaCandidates.isEmpty() -> Text(
                text = tr(
                    "رسانهٔ قابل دانلودی در این صفحه پیدا نشد. اگر ویدیو فقط از طریق پخش‌کنندهٔ رمزنگاری‌شده بارگذاری می‌شود، امکان دانلود آن نیست.",
                    "No downloadable media was found on this page. If the video loads only through an encrypted player, it cannot be downloaded.",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            else -> {
                Text(
                    text = tr(
                        "یکی از موارد زیر را انتخاب کنید. دانلود مستقیم به پوشهٔ دانلود کاوه ذخیره می‌شود.",
                        "Choose an item below. The download is saved to Kaveh's Downloads folder.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Column(modifier = Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState())) {
                    tabs.mediaCandidates.forEach { candidate ->
                        val isHls = candidate.kind == "hls" ||
                            candidate.url.substringBefore('?').substringBefore('#')
                                .lowercase().endsWith(".m3u8")
                        val kindLabel = when {
                            candidate.kind == "audio" -> tr("صدا", "Audio")
                            isHls -> tr("پخش جریانی HLS", "HLS stream")
                            else -> tr("ویدیو", "Video")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = running == null) {
                                    tabs.downloadCandidate(candidate)
                                    if (!isHls) tabs.closeMediaPicker()
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(p.accent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.label.ifBlank {
                                        UrlUtils.hostOf(candidate.url) ?: tr("رسانه", "Media")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$kindLabel · ${UrlUtils.hostOf(candidate.url).orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("دانلود", "Download"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.accent,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        "ویدیوهای پخش‌کننده‌های دارای DRM یا رمزنگاری AES قابل دانلود نیستند؛ کاوه در این حالت پیام شفاف نشان می‌دهد.",
                        "Videos protected by DRM or AES encryption cannot be downloaded; Kaveh shows a clear message in that case.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                )
            }
        }
    }
}

@Composable
private fun MenuItem(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = p.text)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
            }
        }
    }
}


@Composable
private fun AccountMenuButton(onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    val email = App.store.accountEmail
    val verified = App.store.accountVerified
    val initial = email.trim().take(1).uppercase()
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (verified) p.accent else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (verified && initial.isNotEmpty()) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = if (email.isNotBlank()) {
                    tr("حساب $email", "Account $email")
                } else {
                    tr("ورود با ایمیل", "Sign in with email")
                },
                tint = p.textMuted,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}
