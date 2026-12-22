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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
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
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.AdSlot
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.ThemeCatalog
import ir.kaveh.browser.ui.theme.kavehFontFamily

/**
 * Chrome-like start/search page shared by the home screen and the built-in new-tab page of
 * every tab: rounded omnibox with microphone, local suggestions while typing, most-visited
 * shortcuts grid with add/edit, and a compact row of browser tools. The advertising slot is
 * only shown when the user turns it on in Settings.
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

    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var addingQuick by remember { mutableStateOf(false) }
    var quickEdit by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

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
        query = ""
        onOpenUrl(url)
    }

    fun submitQuery() {
        val q = query.trim()
        if (q.isEmpty()) return
        openUrl(q)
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
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
    ) {
        if (header != null) {
            header()
        }

        Spacer(Modifier.height(if (header == null) 26.dp else 18.dp))

        // ------------------------------------------------------------ brand
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KavehLogo(68.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "کاوه",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = p.text,
                fontFamily = kavehFontFamily(),
            )
        }

        Spacer(Modifier.height(20.dp))

        // ------------------------------------------------------------ Chrome omnibox
        val barShape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(5.dp, barShape, clip = false)
                .clip(barShape)
                .background(Color.White)
                .border(1.dp, Color(0xFFDADCE0), barShape)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(8.dp))
            // Small search-engine badge, like Chrome's coloured "G".
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF34A853)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = engine.name.trim().take(1).ifEmpty { "ک" },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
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
                                text = "جست‌وجو یا تایپ نشانی اینترنتی",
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "پاک‌کردن",
                        tint = p.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { startVoiceSearch() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "جست‌وجوی صوتی",
                    tint = p.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
        }

        val note = message
        if (note != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = p.warning,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        if (searching) {
            // -------------------------------------------------------- suggestions
            if (store.adsEnabled) {
                Spacer(Modifier.height(12.dp))
                AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
            }
            Spacer(Modifier.height(12.dp))
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, cardShape, clip = false)
                    .clip(cardShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE8EAED), cardShape),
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
                            tint = if (item.kind == SuggestionKind.SEARCH) p.accent else p.textMuted,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                    if (index < suggestions.lastIndex ||
                        (App.entitlement.has(Feature.AI_SEARCH) && query.isNotBlank())
                    ) {
                        HorizontalDivider(
                            color = Color(0xFFE8EAED),
                            thickness = 1.dp,
                            modifier = Modifier.padding(start = 52.dp),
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
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(14.dp))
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
            // The advertising slot is only shown here when the user enabled ads in Settings.
            if (store.adsEnabled) {
                Spacer(Modifier.height(12.dp))
                AdSlot(modifier = Modifier.fillMaxWidth(), compact = true)
            }

            // -------------------------------------------------------- shortcuts
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "میان‌برها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (quickEdit) "تمام" else "ویرایش",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = p.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            quickEdit = !quickEdit
                            addingQuick = false
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))

            if (addingQuick) {
                val formShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(3.dp, formShape, clip = false)
                        .clip(formShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE8EAED), formShape)
                        .padding(14.dp),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                        PillButton(
                            text = "انصراف",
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

            if (quickEdit) {
                Text(
                    text = "برای حذف، روی میان‌بر بزنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
            }

            val cells: List<QuickLink?> = quickSnapshot + listOf<QuickLink?>(null)
            cells.chunked(4).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    row.forEach { link ->
                        if (link == null) {
                            AddQuickTile(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    quickEdit = false
                                    addingQuick = !addingQuick
                                },
                            )
                        } else {
                            QuickLinkTile(
                                link = link,
                                modifier = Modifier.weight(1f),
                                editable = quickEdit,
                                onOpen = { openUrl(link.url) },
                                onDelete = { store.removeQuickLink(link.id) },
                            )
                        }
                    }
                    repeat(4 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // -------------------------------------------------------- tools
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF8F9FA))
                    .padding(vertical = 10.dp),
            ) {
                ChromeTool("بوکمارک‌ها", Icons.Outlined.Star, Modifier.weight(1f)) {
                    nav.go(KavehScreen.BOOKMARKS)
                }
                ChromeTool("تاریخچه", Icons.Outlined.History, Modifier.weight(1f)) {
                    nav.go(KavehScreen.HISTORY)
                }
                ChromeTool("دانلودها", Icons.Outlined.Download, Modifier.weight(1f)) {
                    nav.go(KavehScreen.DOWNLOADS)
                }
                ChromeTool("تم و ظاهر", Icons.Outlined.Palette, Modifier.weight(1f)) {
                    nav.go(KavehScreen.APPEARANCE)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun QuickLinkTile(
    link: QuickLink,
    modifier: Modifier,
    editable: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val colors = ThemeCatalog.quickLinkColors
    val color = Color(colors[link.colorIndex.mod(colors.size)])
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { if (editable) onDelete() else onOpen() }
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = link.title.trim().take(1).ifEmpty { "•" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color,
                )
            }
            if (editable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(p.danger),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "حذف",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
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

@Composable
private fun AddQuickTile(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F3F4)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "افزودن میان‌بر",
                tint = p.accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "افزودن",
            style = MaterialTheme.typography.labelSmall,
            color = p.textMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun ChromeTool(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color(0xFFE8EAED), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = p.accent,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
