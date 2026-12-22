package ir.kaveh.browser.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.AdSlot
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.kavehFontFamily
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.util.Support

/**
 * Clean, Chrome-like start page. Search engines are chosen in Settings (not listed here), the
 * advertising slot stays hidden unless the user turns it on in Settings, and only the essentials
 * (search, quick links, tools) are shown to keep the page calm and uncluttered.
 */
@Composable
fun HomeScreen(nav: NavState, tabs: TabManager) {
    val p = ChromeLightPalette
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

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                "برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val historySnapshot = store.history.toList()
    val bookmarkSnapshot = store.bookmarks.toList()
    val quickSnapshot = store.quickLinks.toList()
    val engine = store.searchEngine()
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

    CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(p.bgTop, p.bgMid, p.bgBottom))),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(8.dp))

                // ------------------------------------------------------------ header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KavehLogo(38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "کاوه",
                            style = MaterialTheme.typography.titleMedium,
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
                            tint = p.text,
                            onClick = { nav.go(KavehScreen.TOR_SPACE) },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    IconCircleButton(
                        icon = Icons.Outlined.SupportAgent,
                        contentDescription = "پشتیبانی",
                        size = 40.dp,
                        tint = p.text,
                        onClick = { openSupport() },
                    )
                    Spacer(Modifier.width(8.dp))
                    IconCircleButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "تنظیمات",
                        size = 40.dp,
                        tint = p.text,
                        onClick = { nav.go(KavehScreen.SETTINGS) },
                    )
                }

                Spacer(Modifier.height(22.dp))

                // ------------------------------------------------------------ search bar
                val barShape = RoundedCornerShape(28.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(3.dp, barShape, clip = false)
                        .clip(barShape)
                        .background(Color.White)
                        .border(1.dp, p.border, barShape)
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = p.textMuted,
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
                                        text = "جست‌وجو در وب یا وارد کردن نشانی",
                                        color = p.textMuted,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                            size = 34.dp,
                            tint = p.textMuted,
                            onClick = { query = "" },
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    IconCircleButton(
                        icon = Icons.Outlined.Mic,
                        contentDescription = "جست‌وجوی صوتی",
                        size = 38.dp,
                        tint = p.text,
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

                val note = message
                if (note != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.warning,
                    )
                }

                if (searching) {
                    // -------------------------------------------------------- suggestions
                    if (store.adsEnabled) {
                        // Reserved advertising slot inside search results/suggestions.
                        Spacer(Modifier.height(12.dp))
                        AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
                    }
                    Spacer(Modifier.height(12.dp))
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
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (item.kind == SuggestionKind.SEARCH) p.accent else p.textMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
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
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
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
                } else {
                    // The advertising slot is only shown here when the user enabled ads in Settings.
                    if (store.adsEnabled) {
                        Spacer(Modifier.height(12.dp))
                        AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
                    }

                    // -------------------------------------------------------- quick links
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "دسترسی سریع",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = p.text,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "افزودن",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    addingQuick = !addingQuick
                                    quickEdit = false
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (quickEdit) "تمام" else "ویرایش",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    quickEdit = !quickEdit
                                    addingQuick = false
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    if (addingQuick) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            radius = 22.dp,
                            strong = true,
                            contentPadding = PaddingValues(14.dp),
                        ) {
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
                        Spacer(Modifier.height(12.dp))
                    }

                    if (quickEdit) {
                        Text(
                            text = "برای حذف، روی میان‌بر بزنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                        )
                    }

                    if (store.quickLinks.isEmpty()) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            radius = 22.dp,
                            strong = true,
                            onClick = { addingQuick = true },
                            contentPadding = PaddingValues(18.dp),
                        ) {
                            Text(
                                text = "هنوز میان‌بری ندارید",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "سایت‌های پرکاربردتان را اضافه کنید تا با یک ضربه باز شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                    } else {
                        store.quickLinks.chunked(4).forEachIndexed { index, row ->
                            if (index > 0) Spacer(Modifier.height(10.dp))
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
                    }

                    // -------------------------------------------------------- tools
                    Spacer(Modifier.height(22.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                    ) {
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
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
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
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(p.glass),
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
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { if (editable) onDelete() else onOpen() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(shape)
                .background(color.copy(alpha = 0.14f))
                .border(1.dp, color.copy(alpha = 0.24f), shape),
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
