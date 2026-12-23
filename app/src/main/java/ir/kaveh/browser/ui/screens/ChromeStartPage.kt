package ir.kaveh.browser.ui.screens

import android.content.Intent
import android.content.res.Configuration
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.App
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.R
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.browser.SearchSuggestions
import ir.kaveh.browser.browser.SuggestionKind
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.SearchEngine
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.AdSlot
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.KavehBrandColor
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.kavehFontFamily

/** Warm paper background of Kaveh's start page (follows the active theme palette). */
val NtpBackground: Color @Composable get() = LocalKavehPalette.current.bgBase
/** Card surface used on the start page. */
val NtpCard: Color @Composable get() = LocalKavehPalette.current.glassStrong
/** Soft accent-tinted surface for the search box and small chips. */
val NtpPill: Color @Composable get() = LocalKavehPalette.current.accent.copy(alpha = 0.14f)
/** Accent color used by the tab-switcher control and active tab header. */
val ChromeNavy: Color @Composable get() = LocalKavehPalette.current.accent
/** Main text colour on Kaveh's surfaces. */
val ChromeInk: Color @Composable get() = LocalKavehPalette.current.text

private const val UI_PREFS = "kaveh_ui_prefs"
private const val KEY_FEED_DISMISSED = "home_feed_dismissed"

/**
 * Kaveh's start/search page shared by the home screen and the built-in new-tab page of every
 * tab: a warm paper surface, teal Kaveh wordmark, compact search card with voice and image
 * search, a shortcuts card, a dismissible tip card, continue-browsing and local suggestions
 * while typing. The advertising slot is only shown when the user turns it on in Settings.
 */
@Composable
fun ChromeStartPage(
    nav: NavState,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val p = LocalKavehPalette.current
    val store = App.store
    val tor = App.tor
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val prefs = remember(context) { context.getSharedPreferences(UI_PREFS, android.content.Context.MODE_PRIVATE) }

    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var addingQuick by remember { mutableStateOf(false) }
    var quickEdit by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var feedDismissed by remember { mutableStateOf(prefs.getBoolean(KEY_FEED_DISMISSED, false)) }

    fun openUrl(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        if (tor.isBlocking) {
            message = tr(
                "فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد.",
                "Tor space is not connected; loading stopped to prevent leaks.",
            )
            return
        }
        val url = UrlUtils.normalize(text, store.searchEngine().searchUrl)
        if (url.isBlank()) return
        if (UrlUtils.isOnion(url) && tor.power != TorPower.CONNECTED) {
            message = tr(
                "برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید.",
                "Turn on the Tor space before opening .onion addresses.",
            )
            return
        }
        message = null
        focus.clearFocus()
        query = ""
        onOpenUrl(url)
    }

    fun submitQuery() {
        val q = query.trim()
        if (q.isEmpty()) return
        openUrl(q)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            query = spoken
            message = null
            // Voice search goes straight to the results page, exactly like a typed query.
            openUrl(spoken)
        }
    }

    fun startVoiceSearch() {
        val english = store.language == "en"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (english) "en-US" else "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, tr("عبارت مورد نظر را بگویید", "Say what you want to search"))
        }
        val launched = runCatching { voiceLauncher.launch(intent) }.isSuccess
        if (!launched) {
            message = tr(
                "برنامهٔ تشخیص گفتار روی این دستگاه در دسترس نیست.",
                "Speech recognition is not available on this device.",
            )
        }
    }

    fun dismissFeed() {
        feedDismissed = true
        runCatching { prefs.edit().putBoolean(KEY_FEED_DISMISSED, true).apply() }
    }

    val engine = store.searchEngine()
    val historySnapshot = store.history.toList()
    val bookmarkSnapshot = store.bookmarks.toList()
    val quickSnapshot = store.quickLinks.toList()
    val suggestions = remember(query, engine, historySnapshot, bookmarkSnapshot, quickSnapshot) {
        SearchSuggestions.build(
            query = query,
            engine = engine,
            history = historySnapshot,
            bookmarks = bookmarkSnapshot,
            quickLinks = quickSnapshot,
        )
    }
    val searching = query.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(kavehScreenBackground(NtpBackground))
            .verticalScroll(scrollState),
    ) {
        if (header != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                header()
            }
            Spacer(Modifier.height(10.dp))
        } else {
            Spacer(Modifier.height(18.dp))
        }

        if (!searching) {
            // ------------------------------------------------------------ brand
            KavehWordmark()
            Spacer(Modifier.height(20.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }

        // ------------------------------------------------------------ compact search card
        val barShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(50.dp)
                .clip(barShape)
                .background(NtpCard)
                .border(1.dp, p.border, barShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Coloured engine badge on the leading (start) side, like Chrome's "G".
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                EngineBadge(engine = engine, size = 24.dp)
            }
            BasicTextField(
                value = query,
                onValueChange = {
                    query = it
                    message = null
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                textStyle = TextStyle(
                    color = ChromeInk,
                    fontSize = 16.sp,
                    fontFamily = kavehFontFamily(),
                ),
                cursorBrush = SolidColor(p.accent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitQuery() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = tr(
                                    "جست‌وجو در ${engine.name} یا تایپ…",
                                    "Search ${engine.name} or type…",
                                ),
                                color = Color(0xFF566862),
                                fontSize = 15.sp,
                                fontFamily = kavehFontFamily(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_close),
                        contentDescription = tr("پاک‌کردن", "Clear"),
                        tint = Color(0xFF566862),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { startVoiceSearch() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = tr("جست‌وجوی صوتی", "Voice search"),
                    tint = p.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                modifier = Modifier
                    .padding(end = 5.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        // Google Lens is blocked on some networks, so visual search uses Bing
                        // (or Yandex when it is the active engine) which both accept an image upload.
                        val visual = if (engine.id == "yandex") {
                            "https://yandex.com/images/"
                        } else {
                            "https://www.bing.com/visualsearch"
                        }
                        openUrl(visual)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kv_lens),
                    contentDescription = tr("جست‌وجوی تصویری", "Visual search"),
                    tint = p.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        val note = message
        if (note != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = p.warning,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
        }

        if (searching) {
            // -------------------------------------------------------- suggestions
            if (BuildConfig.AD_SLOT_ID.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.padding(horizontal = 16.dp)) {
                    AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
                }
            }
            Spacer(Modifier.height(12.dp))
            val cardShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(NtpCard)
                    .border(1.dp, Color(0xFFE5E9F0), cardShape),
            ) {
                suggestions.forEachIndexed { index, item ->
                    val icon = when (item.kind) {
                        SuggestionKind.SEARCH -> Icons.Outlined.Search
                        SuggestionKind.HISTORY -> Icons.Outlined.History
                        SuggestionKind.BOOKMARK -> Icons.Outlined.Star
                        SuggestionKind.QUICK_LINK -> Icons.Outlined.Public
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openUrl(item.url) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (item.kind == SuggestionKind.SEARCH) p.accent else Color(0xFF566862),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChromeInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF566862),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (item.kind != SuggestionKind.SEARCH) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = null,
                                tint = Color(0xFF566862),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (index < suggestions.lastIndex ||
                        (App.entitlement.has(Feature.AI_SEARCH) && query.isNotBlank())
                    ) {
                        HorizontalDivider(
                            color = Color(0xFFDCE6E1),
                            thickness = 1.dp,
                            modifier = Modifier.padding(start = 50.dp),
                        )
                    }
                }
                if (App.entitlement.has(Feature.AI_SEARCH) && query.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                nav.aiQuery = query.trim()
                                query = ""
                                focus.clearFocus()
                                nav.go(KavehScreen.AI)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("پرسش هوشمند از کاوه", "Smart question for Kaveh"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChromeInk,
                            )
                            Text(
                                text = tr("پاسخ با هوش مصنوعی کاوه", "Answer with Kaveh AI"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF566862),
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        } else {
            Spacer(Modifier.height(14.dp))

            if (quickEdit) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("روی میان‌بر بزنید تا حذف شود", "Tap a shortcut to remove it"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF566862),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = tr("تمام", "Done"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { quickEdit = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // -------------------------------------------------------- add form
            if (addingQuick) {
                val formShape = RoundedCornerShape(26.dp)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(formShape)
                        .background(NtpCard)
                        .border(1.dp, Color(0xFFE5E9F0), formShape)
                        .padding(14.dp),
                ) {
                    KavehTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = tr("عنوان (مثلاً دیجی‌کالا)", "Title (e.g. Digikala)"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        placeholder = tr("نشانی وب", "Web address"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillButton(
                            text = tr("ذخیرهٔ میان‌بر", "Save shortcut"),
                            onClick = {
                                if (newUrl.isNotBlank()) {
                                    store.addQuickLink(newTitle, newUrl)
                                    newTitle = ""
                                    newUrl = ""
                                    addingQuick = false
                                }
                            },
                        )
                        PillButton(
                            text = tr("انصراف", "Cancel"),
                            filled = false,
                            onClick = {
                                newTitle = ""
                                newUrl = ""
                                addingQuick = false
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // -------------------------------------------------------- shortcuts card
            ShortcutsCard(
                quickLinks = quickSnapshot,
                editing = quickEdit,
                collapsed = store.shortcutsCollapsed,
                onToggleCollapsed = {
                    store.updateShortcutsCollapsed(!store.shortcutsCollapsed)
                },
                onOpen = { openUrl(it.url) },
                onDelete = { store.removeQuickLink(it.id) },
                onLongPress = { quickEdit = true },
                onAdd = {
                    quickEdit = false
                    addingQuick = !addingQuick
                },
                onEdit = { quickEdit = !quickEdit; addingQuick = false },
            )

            Spacer(Modifier.height(14.dp))

            // -------------------------------------------------------- Discover-like feed card
            if (!feedDismissed) {
                DiscoverCard(
                    onLearnMore = { nav.go(KavehScreen.SETTINGS) },
                    onDismiss = { dismissFeed() },
                )
                Spacer(Modifier.height(14.dp))
            }

            // The advertising slot is only shown when a slot id is compiled in.
            if (BuildConfig.AD_SLOT_ID.isNotBlank()) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
                }
                Spacer(Modifier.height(14.dp))
            }

            // -------------------------------------------------------- continue browsing
            val recent = historySnapshot.firstOrNull { !it.url.startsWith("about:") && it.url.isNotBlank() }
            if (recent != null) {
                ContinueCard(
                    title = recent.title.ifBlank { UrlUtils.hostOf(recent.url) ?: recent.url },
                    host = UrlUtils.hostOf(recent.url) ?: recent.url,
                    onClick = { openUrl(recent.url) },
                )
                Spacer(Modifier.height(14.dp))
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun KavehWordmark() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KavehLogo(size = 62.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("کاوه", "Kaveh"),
            style = TextStyle(
                // One flat brand color only (no gradient) as requested for the Kaveh wordmark.
                color = KavehBrandColor,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = kavehFontFamily(),
            ),
        )
    }
}

@Composable
private fun PopularSitesEntry(onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(NtpCard)
            .border(1.dp, Color(0xFFE5E9F0), shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
            val preview = listOf(
                0xFFE0244A, 0xFF1A8FE3, 0xFF2BB24C, 0xFFE0A21B,
            )
            preview.forEach { tone ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(tone).copy(alpha = 0.16f))
                        .border(2.dp, NtpCard, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("وب‌سایت‌های پربازدید", "Popular websites"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = ChromeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tr(
                    "دیجی‌کالا، ترب، اسنپ و سایت‌های پرمصرف ایرانی",
                    "Digikala, Torob, Snapp and other popular Iranian sites",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF566862),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronLeft,
            contentDescription = tr("وب‌سایت‌های پربازدید", "Popular websites"),
            tint = p.accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Small home-screen button at the top-right showing today's blocked ad/tracker count; tapping it
 * opens the full ad-blocking statistics screen.
 */
@Composable
internal fun AdBlockMiniButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalKavehPalette.current
    val store = App.store
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(p.glassStrong)
            .border(1.dp, p.border, shape)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = tr("تبلیغات و ردیاب", "Ads and trackers"),
            tint = p.accent,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = abNum(store.blockedToday),
            color = p.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Brave-style home-screen button: a compact shield card showing today's blocked count (and the
 * lifetime total) that opens the full ad-blocking dashboard.
 */
@Composable
private fun AdBlockPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalKavehPalette.current
    val store = App.store
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NtpCard)
            .border(1.dp, p.accent.copy(alpha = 0.22f), shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(p.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = p.onAccent,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr(
                    "${abNum(store.blockedToday)} تبلیغ و ردیاب امروز مسدود شد",
                    "${abNum(store.blockedToday)} ads and trackers blocked today",
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = ChromeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tr(
                    "کل ${abNum(store.blockedTotal)} مورد • مشاهدهٔ گزارش",
                    "${abNum(store.blockedTotal)} total • View report",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF566862),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronLeft,
            contentDescription = tr("گزارش مسدودسازی", "Blocking report"),
            tint = p.accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun EngineBadge(engine: SearchEngine, size: Dp) {
    data class Badge(val bg: Color, val fg: Color, val letter: String, val outline: Boolean)
    val badge = when (engine.id) {
        "google" -> Badge(Color.White, Color(0xFF4285F4), "G", true)
        "duckduckgo" -> Badge(Color(0xFFDE5833), Color.White, "D", false)
        "bing" -> Badge(Color(0xFF008373), Color.White, "B", false)
        "yandex" -> Badge(Color(0xFFFC3F1D), Color.White, "Y", false)
        else -> {
            val palette = listOf(
                Color(0xFF4285F4),
                Color(0xFF188038),
                Color(0xFF9334E6),
                Color(0xFFE37400),
                Color(0xFFD93025),
            )
            val tone = palette[((engine.id.hashCode() % palette.size) + palette.size) % palette.size]
            Badge(tone, Color.White, engine.name.trim().take(1).ifEmpty { tr("ک", "K") }, false)
        }
    }
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(badge.bg)
            .then(if (badge.outline) Modifier.border(1.dp, Color(0xFFD2E0DA), shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = badge.letter,
            color = badge.fg,
            fontSize = (size.value * 0.56f).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ShortcutsCard(
    quickLinks: List<QuickLink>,
    editing: Boolean,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpen: (QuickLink) -> Unit,
    onDelete: (QuickLink) -> Unit,
    onLongPress: () -> Unit,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(NtpCard),
    ) {
        // Header stays visible so the shortcuts can be folded/unfolded like a drawer.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleCollapsed() }
                .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("میان‌برها", "Shortcuts"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = ChromeInk,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                contentDescription = tr(
                    if (collapsed) tr("باز کردن میان‌برها", "Show shortcuts") else tr("جمع کردن میان‌برها", "Hide shortcuts"),
                    if (collapsed) "Show shortcuts" else "Hide shortcuts",
                ),
                tint = ChromeInk,
                modifier = Modifier.size(20.dp),
            )
        }
        if (!collapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                quickLinks.forEach { link ->
                    QuickLinkTile(
                        link = link,
                        editable = editing,
                        onOpen = { onOpen(link) },
                        onDelete = { onDelete(link) },
                        onLongPress = onLongPress,
                    )
                }
                AddQuickTile(onClick = onAdd)
                if (!editing) {
                    IconQuickTile(
                        title = tr("ویرایش", "Edit"),
                        painter = painterResource(R.drawable.ic_kv_edit),
                        tint = Color(0xFF566862),
                        onClick = onEdit,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverCard(
    onLearnMore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(NtpCard)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("جست‌وجوی تمیزتر در کاوه", "Cleaner search in Kaveh"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = ChromeInk,
                    fontFamily = kavehFontFamily(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        "موتور جست‌وجوی دلخواهت را از تنظیمات انتخاب کن؛ بوکمارک‌ها، تاریخچه و " +
                            tr("میان‌برهایت روی همین دستگاه می‌مانند و چیزی به سرور فرستاده نمی‌شود.", "your shortcuts stay on this device and nothing is sent to a server."),
                        "Pick your favorite search engine in Settings; your bookmarks, history and " +
                            "shortcuts stay on this device and nothing is sent to a server.",
                    ),
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFF3C4043),
                    fontFamily = kavehFontFamily(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color(0xFFEEF2F8)),
                contentAlignment = Alignment.Center,
            ) {
                KavehLogo(34.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FeedChip(text = tr("بیشتر بدانید", "Learn more"), onClick = onLearnMore)
            FeedChip(text = tr("متوجه شدم", "Got it"), onClick = onDismiss)
        }
    }
}

@Composable
private fun FeedChip(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = ChromeInk,
        fontFamily = kavehFontFamily(),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NtpPill)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun ContinueCard(
    title: String,
    host: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(NtpCard)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("ادامهٔ مرور", "Continue browsing"),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF566862),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = ChromeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = host,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF566862),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFFE8EEF8)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = Color(0xFF0B4F49),
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickLinkTile(
    link: QuickLink,
    editable: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
) {
    val colors = ThemeCatalog.quickLinkColors
    val color = Color(colors[link.colorIndex.mod(colors.size)])
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = { if (editable) onDelete() else onOpen() },
                onLongClick = onLongPress,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEEF2F8)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = link.title.trim().take(1).ifEmpty { "•" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = color,
                    )
                }
            }
            if (editable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD93025)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_close),
                        contentDescription = tr("حذف", "Delete"),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = link.title,
            style = MaterialTheme.typography.labelSmall,
            color = ChromeInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AddQuickTile(onClick: () -> Unit) {
    IconQuickTile(
        title = tr("افزودن", "Add"),
        icon = Icons.Outlined.Add,
        tint = Color(0xFF0B4F49),
        onClick = onClick,
    )
}

@Composable
private fun IconQuickTile(
    title: String,
    icon: ImageVector? = null,
    painter: androidx.compose.ui.graphics.painter.Painter? = null,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE2EFEA)),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
            } else if (painter != null) {
                Icon(
                    painter = painter,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF566862),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
