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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.data.UserSite
import ir.kaveh.browser.data.UserSites
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.backdropTextShadow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground

/**
 * «سایت‌های من» — the only place built-in site lists are replaced: the user saves their own
 * sites, puts each in a category they choose (پیام‌رسان‌ها، دولتی، آموزشی، …), edits or deletes
 * any of them (the three starter sites included). Tapping a tile opens it in a new tab.
 */
@Composable
fun UserSitesScreen(nav: NavState, tabs: TabManager) {
    val store = App.store
    val p = LocalKavehPalette.current
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    var editorSite by remember { mutableStateOf<UserSite?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val categories = store.userSiteCategories().toList()
    // A filter whose category no longer exists (its last site was deleted) falls back to «همه».
    val activeCategory = if (selectedCategory.isNotBlank() && selectedCategory !in categories) "" else selectedCategory
    val shown = if (activeCategory.isBlank()) {
        store.userSites.toList()
    } else {
        store.userSites.filter { it.category == activeCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(kavehScreenBackground(Color(0xFFFAF8F2)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("سایت‌های من", "My sites"),
                subtitle = tr(
                    "سایت‌های دلخواهت را دسته‌بندی کن و یک‌ضربه‌ای بازشان کن",
                    "Save your favourite sites, group them, and open them with one tap",
                ),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                // ------------------------------------------------ category chips (scrollable)
                if (categories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OptionChip(
                            text = tr("همه", "All"),
                            selected = activeCategory.isBlank(),
                            onClick = { selectedCategory = "" },
                        )
                        categories.forEach { category ->
                            OptionChip(
                                text = category,
                                selected = activeCategory == category,
                                onClick = { selectedCategory = category },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // ------------------------------------------------ add button
                PillButton(
                    text = tr("افزودن سایت", "Add site"),
                    onClick = {
                        editorSite = null
                        showEditor = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))

                if (shown.isEmpty()) {
                    EmptySitesCard(hasAny = store.userSites.isNotEmpty())
                    Spacer(Modifier.height(18.dp))
                    return@Column
                }

                shown.chunked(3).forEach { rowSites ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowSites.forEach { site ->
                            UserSiteTile(
                                site = site,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    tabs.newTab(site.url)
                                    nav.go(KavehScreen.BROWSER)
                                },
                                onEdit = {
                                    editorSite = site
                                    showEditor = true
                                },
                            )
                        }
                        repeat(3 - rowSites.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Text(
                    text = tr(
                        "برای ویرایش یا حذف، دکمهٔ مدادِ روی کارت را بزن.",
                        "Tap the pencil on a card to edit or delete it.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showEditor) {
        SiteEditorDialog(
            site = editorSite,
            knownCategories = categories,
            onDismiss = { showEditor = false },
            onSave = { title, url, category ->
                val editing = editorSite
                val ok = if (editing == null) {
                    store.addUserSite(title, url, category) != null
                } else {
                    store.updateUserSite(editing.id, title, url, category)
                }
                if (ok) showEditor = false
                ok
            },
            onDelete = editorSite?.let { editing ->
                {
                    store.removeUserSite(editing.id)
                    showEditor = false
                }
            },
        )
    }
}

@Composable
private fun EmptySitesCard(hasAny: Boolean) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.glass)
            .border(1.dp, p.border, shape)
            .padding(horizontal = 18.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (hasAny) {
                tr("در این دسته هنوز سایتی نیست.", "No sites in this category yet.")
            } else {
                tr("هنوز سایتی اضافه نکرده‌ای.", "You haven't added any sites yet.")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = p.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                "از دکمهٔ «افزودن سایت» استفاده کن؛ لینک و دسته را خودت انتخاب می‌کنی.",
                "Use «Add site» above; you pick the link and its category.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}
private val SiteTileColors: List<Pair<Color, Color>> = listOf(
    Color(0xFFE3F1FF) to Color(0xFF1B6FD8),
    Color(0xFFE6F8EF) to Color(0xFF0F8A5F),
    Color(0xFFFDEEE2) to Color(0xFFC2621A),
    Color(0xFFFDE7EE) to Color(0xFFB8336A),
    Color(0xFFEDE9FF) to Color(0xFF5B49C9),
    Color(0xFFE7F6F7) to Color(0xFF0E8391),
    Color(0xFFF4EFE2) to Color(0xFF8A6A1E),
    Color(0xFFECEEF3) to Color(0xFF44506B),
)

@Composable
private fun UserSiteTile(
    site: UserSite,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val pair = SiteTileColors[((site.colorIndex % SiteTileColors.size) + SiteTileColors.size) % SiteTileColors.size]
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(pair.first)
                .border(1.dp, pair.second.copy(alpha = 0.16f), shape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = site.title.take(1).ifBlank { "?" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = pair.second,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.82f))
                    .clickable { onEdit() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = tr("ویرایش یا حذف", "Edit or delete"),
                    tint = pair.second,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = site.title,
            style = MaterialTheme.typography.labelMedium,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (site.category.isNotBlank()) {
            Text(
                text = site.category,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SiteEditorDialog(
    site: UserSite?,
    knownCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, category: String) -> Boolean,
    onDelete: (() -> Unit)?,
) {
    var title by remember(site?.id) { mutableStateOf(site?.title.orEmpty()) }
    var url by remember(site?.id) { mutableStateOf(site?.url.orEmpty()) }
    var category by remember(site?.id) { mutableStateOf(site?.category.orEmpty()) }
    var error by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    ChromeDialogCard(
        title = if (site == null) tr("افزودن سایت", "Add a site") else tr("ویرایش سایت", "Edit site"),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KavehTextField(
                value = title,
                onValueChange = {
                    title = it
                    error = ""
                },
                placeholder = tr("نام سایت (اختیاری)", "Site name (optional)"),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            KavehTextField(
                value = url,
                onValueChange = {
                    url = it
                    error = ""
                },
                placeholder = tr("نشانی سایت — مثل bale.ai", "Site address — e.g. bale.ai"),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            KavehTextField(
                value = category,
                onValueChange = {
                    category = it
                    error = ""
                },
                placeholder = tr("دسته (اختیاری) — مثل پیام‌رسان‌ها", "Category (optional) — e.g. Messaging"),
                modifier = Modifier.fillMaxWidth(),
            )
            if (knownCategories.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    knownCategories.forEach { item ->
                        OptionChip(
                            text = item,
                            selected = category.trim() == item,
                            onClick = { category = if (category.trim() == item) "" else item },
                        )
                    }
                }
            }
            if (error.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFC0392B),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onDelete != null) {
                    PillButton(
                        text = if (confirmDelete) tr("مطمئنی؟ حذف کن", "Sure? Delete") else tr("حذف", "Delete"),
                        filled = false,
                        accentOverride = Color(0xFFC0392B),
                        onClick = {
                            if (confirmDelete) onDelete() else confirmDelete = true
                        },
                    )
                }
                Spacer(Modifier.weight(1f))
                PillButton(
                    text = tr("ذخیره", "Save"),
                    onClick = {
                        val clean = UserSites.normalizeUrl(url)
                        if (clean == null) {
                            error = tr(
                                "نشانی درست نیست؛ مثل «example.com» یا «https://example.com» وارد کن.",
                                "That address isn't valid; try something like «example.com» or «https://example.com».",
                            )
                        ) else if (onSave(title, clean, category)) {
                            onDismiss()
                        }
                    },
                )
            }
        }
    }
}
