package ir.kaveh.browser.ui.screens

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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.App
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.SEARCH_ENGINES
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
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
    val focus = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var quickEdit by remember { mutableStateOf(false) }
    var addingQuick by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    val dateText = remember { JalaliDate.formatNow() }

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

    val tiles = listOf(
        HomeTile("بوکمارک‌ها", "${store.bookmarks.size} مورد", Icons.Outlined.Star, KavehScreen.BOOKMARKS),
        HomeTile("تاریخچه", "${store.history.size} بازدید", Icons.Outlined.History, KavehScreen.HISTORY),
        HomeTile("دانلودها", "${store.downloads.size} فایل", Icons.Outlined.Download, KavehScreen.DOWNLOADS),
        HomeTile("ظاهر و تم", "شخصی‌سازی کامل", Icons.Outlined.Palette, KavehScreen.APPEARANCE),
        HomeTile("اشتراک کاوه", "پلن: ${App.entitlement.effectivePlan.title}", Icons.Outlined.AutoAwesome, KavehScreen.SUBSCRIPTION),
        HomeTile("تنظیمات", "همهٔ گزینه‌ها", Icons.Outlined.Settings, KavehScreen.SETTINGS),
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
                KavehLogo(44.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "کاوه",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                    )
                    Text(
                        text = "وبِ آزاد",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                    )
                }
                if (tor.unlocked) {
                    IconCircleButton(
                        icon = Icons.Outlined.Shield,
                        contentDescription = "فضای تور",
                        onClick = { nav.go(KavehScreen.TOR_SPACE) },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                IconCircleButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "تنظیمات",
                    onClick = { nav.go(KavehScreen.SETTINGS) },
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelMedium,
                color = p.textMuted,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "امروز کجا برویم؟",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
            Spacer(Modifier.height(14.dp))

            // ---------------------------------------------------------------- search bar
            GlassCard(
                radius = 30.dp,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = p.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        textStyle = TextStyle(
                            color = p.text,
                            fontSize = 16.sp,
                            fontFamily = kavehFontFamily(),
                        ),
                        cursorBrush = SolidColor(p.accent),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                openUrl(query)
                                query = ""
                            },
                        ),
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
                    IconCircleButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "جست‌وجو",
                        filled = true,
                        onClick = {
                            openUrl(query)
                            query = ""
                        },
                    )
                    Spacer(Modifier.width(4.dp))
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

            Spacer(Modifier.height(10.dp))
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

            // ---------------------------------------------------------------- quick links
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

            // ---------------------------------------------------------------- feature tiles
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
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                    }
                }
            }

            // ---------------------------------------------------------------- recent history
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

            Spacer(Modifier.height(28.dp))
        }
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
            .clip(RoundedCornerShape(20.dp))
            .clickable { if (editable) onDelete() else onOpen() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(shape)
                .background(color.copy(alpha = 0.22f))
                .border(1.dp, color.copy(alpha = 0.55f), shape),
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
