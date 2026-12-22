package ir.kaveh.browser.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.App
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.browser.SearchSuggestions
import ir.kaveh.browser.browser.SuggestionKind
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.SEARCH_ENGINES
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
import ir.kaveh.browser.ui.components.AdSlot
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.kavehFontFamily
import ir.kaveh.browser.util.JalaliDate

private data class HomeTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val screen: KavehScreen,
)

@Composable
fun HomeScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val tor = App.tor
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var quickEdit by remember { mutableStateOf(false) }
    var addingQuick by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    val dateText = remember { JalaliDate.formatNow() }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            query = spoken
            message = null
        }
    }

    fun openUrl(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        if (tor.isBlocking) {
            message = "فضای تور متصل نیست؛ برای جلوگیری از نشت، بارگذاری متوقف شد."
            return
        }
        val url = UrlUtils.normalize(text, store.searchEngine().searchUrl)
        if (url.isBlank()) return
        if (UrlUtils.isOnion(url) && tor.power != TorPower.CONNECTED) {
            message = "برای باز کردن نشانی‌های .onion ابتدا فضای تور را روشن کنید."
            return
        }
        message = null
        focus.clearFocus()
        tabs.newTab(url)
        nav.go(KavehScreen.BROWSER)
    }

    fun submitQuery() {
        val q = query.trim()
        if (q.isEmpty()) return
        openUrl(q)
        query = ""
    }

    fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "عبارت مورد نظر را بگویید")
        }
        val launched = runCatching { voiceLauncher.launch(intent) }.isSuccess
        if (!launched) {
            message = "برنامهٔ تشخیص گفتار روی این دستگاه در دسترس نیست."
        }
    }

    val historySnapshot = store.history.toList()
    val bookmarkSnapshot = store.bookmarks.toList()
    val quickSnapshot = store.quickLinks.toList()
    val suggestions = remember(query, store.searchEngineId, historySnapshot, bookmarkSnapshot, quickSnapshot) {
        SearchSuggestions.build(
            query = query,
            engine = store.searchEngine(),
            history = historySnapshot,
            bookmarks = bookmarkSnapshot,
            quickLinks = quickSnapshot,
        )
    }

    val tiles = listOf(
        HomeTile("هوش کاوه", "خلاصه و پرسش هوشمند", Icons.Outlined.AutoAwesome, KavehScreen.AI),
        HomeTile("کنترل والدین", "فیلتر سایت و قفل", Icons.Outlined.Shield, KavehScreen.PARENTAL),
        HomeTile("پشتیبان و همگام‌سازی", "پشتیبان رمزنگاری‌شده", Icons.Outlined.Sync, KavehScreen.SYNC),
        HomeTile("پروفایل‌ها", "دادهٔ جدا برای هر کاربرد", Icons.Outlined.Person, KavehScreen.PROFILES),
        HomeTile("اشتراک کاوه", "پلن: ${App.entitlement.effectivePlan.title}", Icons.Outlined.CreditCard, KavehScreen.SUBSCRIPTION),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // ---------------------------------------------------------------- header
            Row(verticalAlignment = Alignment.CenterVertically) {
                KavehLogo(42.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "کاوه",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                    )
                }
                if (tor.unlocked) {
                    IconCircleButton(
                        icon = Icons.Outlined.Shield,
                        contentDescription = "فضای تور",
                        size = 40.dp,
                        onClick = { nav.go(KavehScreen.TOR_SPACE) },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                IconCircleButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "تنظیمات",
                    size = 40.dp,
                    onClick = { nav.go(KavehScreen.SETTINGS) },
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "امروز کجا برویم؟",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "جست‌وجو کن، نشانی وارد کن یا از میان‌برها برو.",
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted,
            )
            Spacer(Modifier.height(14.dp))

            // ---------------------------------------------------------------- search bar
            GlassCard(
                radius = 30.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = p.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            message = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 13.dp),
                        textStyle = TextStyle(
                            color = p.text,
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
                                        text = "جست‌وجو یا نشانی وب",
                                        color = p.textMuted,
                                        fontSize = 15.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "پاک‌کردن",
                            size = 36.dp,
                            tint = p.textMuted,
                            onClick = { query = "" },
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    IconCircleButton(
                        icon = Icons.Outlined.Mic,
                        contentDescription = "جست‌وجوی صوتی",
                        size = 38.dp,
                        onClick = { startVoiceSearch() },
                    )
                    Spacer(Modifier.width(4.dp))
                    IconCircleButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "جست‌وجو",
                        filled = true,
                        size = 40.dp,
                        onClick = { submitQuery() },
                    )
                    Spacer(Modifier.width(2.dp))
                }
            }

            val note = message
            if (note != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.warning,
                )
            }

            // Reserved advertising space, placed above the first search row.
            Spacer(Modifier.height(10.dp))
            AdSlot(
                modifier = Modifier.fillMaxWidth(),
                compact = true,
            )

            if (suggestions.isNotEmpty()) {
                // ------------------------------------------------------------ suggestions
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    suggestions.forEach { item ->
                        val icon = when (item.kind) {
                            SuggestionKind.SEARCH -> Icons.Outlined.Search
                            SuggestionKind.HISTORY -> Icons.Outlined.History
                            SuggestionKind.BOOKMARK -> Icons.Outlined.Star
                            SuggestionKind.QUICK_LINK -> Icons.Outlined.Public
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    openUrl(item.url)
                                    query = ""
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (item.kind == SuggestionKind.SEARCH) p.accent else p.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (item.kind != SuggestionKind.SEARCH) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronLeft,
                                    contentDescription = null,
                                    tint = p.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    if (App.entitlement.has(Feature.AI_SEARCH) && query.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    nav.aiQuery = query.trim()
                                    query = ""
                                    focus.clearFocus()
                                    nav.go(KavehScreen.AI)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "پرسش هوشمند از کاوه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                )
                                Text(
                                    text = "پاسخ با هوش مصنوعی کاوه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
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
                Spacer(Modifier.height(20.dp))
            } else {
                // ------------------------------------------------------------ search engines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SEARCH_ENGINES.forEach { engine ->
                        OptionChip(
                            text = engine.name,
                            selected = store.searchEngineId == engine.id,
                            onClick = { store.setSearchEngine(engine.id) },
                        )
                    }
                }

                // ------------------------------------------------------------ quick links
                SectionTitle(
                    text = "دسترسی سریع",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionChip(
                                text = "افزودن",
                                selected = addingQuick,
                                onClick = {
                                    addingQuick = !addingQuick
                                    quickEdit = false
                                },
                            )
                            OptionChip(
                                text = if (quickEdit) "تمام" else "ویرایش",
                                selected = quickEdit,
                                onClick = {
                                    quickEdit = !quickEdit
                                    addingQuick = false
                                },
                            )
                        }
                    },
                )

                if (addingQuick) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        KavehTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            placeholder = "عنوان (مثلاً دیجی‌کالا)",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            placeholder = "نشانی وب",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = "ذخیرهٔ میان‌بر",
                            onClick = {
                                if (newUrl.isNotBlank()) {
                                    store.addQuickLink(newTitle, newUrl)
                                    newTitle = ""
                                    newUrl = ""
                                    addingQuick = false
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (quickEdit) {
                    Text(
                        text = "برای حذف، روی میان‌بر بزنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                        modifier = Modifier.padding(bottom = 6.dp, start = 4.dp),
                    )
                }

                store.quickLinks.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { link ->
                            QuickTile(
                                link = link,
                                modifier = Modifier.weight(1f),
                                editable = quickEdit,
                                onOpen = { openUrl(link.url) },
                                onDelete = { store.removeQuickLink(link.id) },
                            )
                        }
                        repeat(4 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // ------------------------------------------------------------ tools
                SectionTitle(text = "ابزارها")
                Row(modifier = Modifier.fillMaxWidth()) {
                    HomeShortcut("بوکمارک‌ها", Icons.Outlined.Star, Modifier.weight(1f)) {
                        nav.go(KavehScreen.BOOKMARKS)
                    }
                    HomeShortcut("تاریخچه", Icons.Outlined.History, Modifier.weight(1f)) {
                        nav.go(KavehScreen.HISTORY)
                    }
                    HomeShortcut("دانلودها", Icons.Outlined.Download, Modifier.weight(1f)) {
                        nav.go(KavehScreen.DOWNLOADS)
                    }
                    HomeShortcut("تم و ظاهر", Icons.Outlined.Palette, Modifier.weight(1f)) {
                        nav.go(KavehScreen.APPEARANCE)
                    }
                }

                // ------------------------------------------------------------ feature tiles
                SectionTitle(text = "کاوه")
                tiles.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { tile ->
                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 10.dp),
                                radius = 22.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = { nav.go(tile.screen) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(p.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = p.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // ------------------------------------------------------------ recent history
                if (store.history.isNotEmpty()) {
                    SectionTitle(text = "اخیراً")
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        store.history.take(4).forEach { entry ->
                            ActionRow(
                                icon = Icons.Outlined.History,
                                title = entry.title.ifBlank { entry.url },
                                subtitle = UrlUtils.hostOf(entry.url) ?: entry.url,
                                onClick = { openUrl(entry.url) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HomeShortcut(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .background(p.glass)
                .border(1.dp, p.border, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = p.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickTile(
    link: QuickLink,
    modifier: Modifier,
    editable: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val colors = ThemeCatalog.quickLinkColors
    val color = Color(colors[link.colorIndex.mod(colors.size)])
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { if (editable) onDelete() else onOpen() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(shape)
                .background(color.copy(alpha = 0.20f))
                .border(1.dp, color.copy(alpha = 0.50f), shape),
            contentAlignment = Alignment.Center,
        ) {
            if (editable) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "حذف",
                    tint = p.danger,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Text(
                    text = link.title.trim().take(1).ifEmpty { "•" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = link.title,
            style = MaterialTheme.typography.labelSmall,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
