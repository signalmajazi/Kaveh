package ir.kaveh.browser.ui.screens

import android.content.ClipData
import androidx.activity.compose.BackHandler
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.ClosedTab
import ir.kaveh.browser.browser.TabGroup
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.TabTree
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.Highlight
import ir.kaveh.browser.data.SavedGroup
import ir.kaveh.browser.data.SavedTab
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.KavehBrandColor
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground
import ir.kaveh.browser.ui.theme.kavehFontFamily
import ir.kaveh.browser.util.JalaliDate
import kotlinx.coroutines.delay

private val TabsBackground: Color @Composable get() = kavehScreenBackground(LocalKavehPalette.current.bgBase)
private val TabsCardBorder: Color @Composable get() = LocalKavehPalette.current.border
private val TabsChip: Color @Composable get() = LocalKavehPalette.current.glass
private val TabsInk: Color @Composable get() = LocalKavehPalette.current.text
private val TabsMuted: Color @Composable get() = LocalKavehPalette.current.textMuted

private const val KEY_TIPS_DISMISSED = "tabs_tip_dismissed"

/**
 * Chrome-style grid tab switcher: physical top row (menu circle, grid/count segmented control,
 * blue new-tab button), dismissible navy tooltip pointing at the count pill, an inactive-groups
 * card, and a two-column grid of rounded tab cards with live page previews. Coloured
 * collapsible groups, nested tabs, private tabs, long-press tab actions and undo-close are
 * preserved on top of the new Chrome look.
 */
@Composable
fun TabsScreen(nav: NavState, tabs: TabManager) {
    TabsScreenContent(nav = nav, tabs = tabs)
}

@Composable
private fun TabsScreenContent(nav: NavState, tabs: TabManager) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("kaveh_ui_prefs", Context.MODE_PRIVATE)
    }

    var groupDialogFor by remember { mutableStateOf<String?>(null) }
    var groupOptionsFor by remember { mutableStateOf<String?>(null) }
    var parentDialogFor by remember { mutableStateOf<String?>(null) }
    var tabMenuFor by remember { mutableStateOf<String?>(null) }
    var showTopMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    // Top segmented control: grid glyph shows the groups overview, tab pill shows all tabs.
    var showGroupsOnly by remember { mutableStateOf(false) }
    var tipDismissed by remember { mutableStateOf(prefs.getBoolean(KEY_TIPS_DISMISSED, false)) }

    // Hardware back closes any open tab-switcher dialog/menu before navigating away.
    BackHandler(enabled = groupDialogFor != null || groupOptionsFor != null ||
        parentDialogFor != null || tabMenuFor != null || showTopMenu
    ) {
        if (showTopMenu) {
            showTopMenu = false
        } else if (tabMenuFor != null) {
            tabMenuFor = null
        } else if (parentDialogFor != null) {
            parentDialogFor = null
        } else if (groupOptionsFor != null) {
            groupOptionsFor = null
        } else {
            groupDialogFor = null
        }
    }

    fun dismissTip() {
        tipDismissed = true
        runCatching { prefs.edit().putBoolean(KEY_TIPS_DISMISSED, true).apply() }
    }

    fun isAddressable(tab: BrowserTab): Boolean =
        !tab.isNewTabPage && tab.url.isNotBlank() && !tab.url.startsWith("about:")

    fun openBrowserOn(tab: BrowserTab) {
        tabs.capturePreview()
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    fun openNewTab(isPrivate: Boolean) {
        tabs.capturePreview()
        // Like Chrome, a new tab opened from inside a group stays in that group.
        val groupId = if (isPrivate) null else tabs.activeTab?.groupId
        tabs.newTab(null, isPrivate = isPrivate, groupId = groupId)
        nav.replace(KavehScreen.BROWSER)
    }

    // Auto-hide the undo bar after a few seconds.
    val closed = tabs.lastClosed
    LaunchedEffect(closed) {
        if (closed != null) {
            delay(6000)
            if (tabs.lastClosed === closed) tabs.clearLastClosed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TabsBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabsTopRow(
                tabCount = tabs.tabs.size,
                groupsMode = showGroupsOnly,
                onMenu = { showTopMenu = true },
                onNewTab = { openNewTab(isPrivate = false) },
                onShowGroups = {
                    showGroupsOnly = true
                    searchQuery = ""
                },
                onShowTabs = {
                    showGroupsOnly = false
                    searchQuery = ""
                },
            )

            if (!tipDismissed) {
                TabsTooltip(onDismiss = { dismissTip() })
            }

            // Story-style highlight: the site the user pinned from the browser menu sits at the
            // top of the tab switcher as a round "story" ring. Tap opens it in a new tab.
            val highlights = App.store.highlights.toList()
            if (highlights.isNotEmpty()) {
                StoryHighlightRow(
                    highlights = highlights,
                    onOpen = { h ->
                        tabs.capturePreview()
                        tabs.newTab(h.url)
                        nav.replace(KavehScreen.BROWSER)
                    },
                    onRemove = { h -> App.store.removeHighlight(h.url) },
                )
            }

            val collapsedGroups = tabs.groups.filter { it.collapsed }
            val emptyGroups = tabs.groups.filter { g -> tabs.tabs.none { it.groupId == g.id } }
            val inactiveCount = collapsedGroups.size + emptyGroups.size
            if (inactiveCount > 0) {
                Spacer(Modifier.height(4.dp))
                GroupSuggestionCard(
                    count = inactiveCount,
                    onClick = {
                        if (collapsedGroups.isNotEmpty()) {
                            collapsedGroups.forEach { tabs.setGroupCollapsed(it.id, false) }
                        } else {
                            emptyGroups.firstOrNull()?.let { groupOptionsFor = it.id }
                        }
                    },
                )
            }

            if (tabs.tabs.isEmpty() && tabs.groups.isEmpty()) {
                EmptyTabsState(
                    onNewTab = { openNewTab(isPrivate = false) },
                    onPrivateTab = { openNewTab(isPrivate = true) },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp)
                        .padding(top = 6.dp, bottom = 92.dp),
                ) {
                    if (tabs.tabs.isNotEmpty()) {
                        KavehTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = tr("جست‌وجو در تب‌ها", "Search tabs"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    val tabList = tabs.tabs.toList()
                    val ungrouped = tabList.filter { it.groupId == null }
                    val ungroupedOrdered = TabTree.order(
                        ungrouped,
                        idOf = { it.id },
                        parentOf = { tab -> tab.parentId?.takeIf { pid -> ungrouped.any { it.id == pid } } },
                    )
                    val normal = ungroupedOrdered.filter { !it.first.isPrivate }
                    val privateTabs = ungroupedOrdered.filter { it.first.isPrivate }

                    val query = searchQuery.trim()
                    if (query.isNotEmpty()) {
                        val matches = tabList.filter {
                            it.title.contains(query, ignoreCase = true) ||
                                it.url.contains(query, ignoreCase = true)
                        }
                        if (matches.isEmpty()) {
                            Text(
                                text = tr("تبی با این عبارت پیدا نشد.", "No tab matches this search."),
                                fontSize = 13.sp,
                                color = TabsMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                            )
                        } else {
                            val orderedMatches = TabTree.order(
                                matches,
                                idOf = { it.id },
                                parentOf = { tab ->
                                    tab.parentId?.takeIf { pid -> matches.any { it.id == pid } }
                                },
                            )
                            TabGrid(
                                tabs = orderedMatches,
                                manager = tabs,
                                activeId = tabs.activeTabId,
                                onOpen = { openBrowserOn(it) },
                                onClose = { tabs.closeTab(it.id) },
                                onMenu = { tabMenuFor = it.id },
                            )
                        }
                    } else if (showGroupsOnly) {
                        val allGroups = tabs.groups.toList()
                        if (allGroups.isEmpty()) {
                            Text(
                                text = tr(
                                    "هنوز گروهی نساخته‌اید. روی کارت یک تب نگه دارید و «افزودن به گروه» را بزنید یا از منوی بالا «گروه جدید» بسازید.",
                                    "No tab groups yet. Long-press a tab card and pick \"Add to group\", or create one from the top menu.",
                                ),
                                fontSize = 13.sp,
                                color = TabsMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                            )
                        } else {
                            allGroups.forEach { group ->
                                val inGroup = tabs.tabsInGroup(group.id)
                                val ordered = TabTree.order(
                                    inGroup,
                                    idOf = { it.id },
                                    parentOf = { tab ->
                                        tab.parentId?.takeIf { pid -> inGroup.any { it.id == pid } }
                                    },
                                )
                                GroupSection(
                                    group = group,
                                    ordered = ordered,
                                    manager = tabs,
                                    activeId = tabs.activeTabId,
                                    onOpenGroup = {
                                        tabs.capturePreview()
                                        nav.openGroup(group.id)
                                    },
                                    onGroupMenu = { groupOptionsFor = group.id },
                                    onOpenTab = { openBrowserOn(it) },
                                    onCloseTab = { tabs.closeTab(it.id) },
                                    onMenuTab = { tabMenuFor = it.id },
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    } else {
                    if (normal.isNotEmpty()) {
                        TabGrid(
                            tabs = normal,
                            manager = tabs,
                            activeId = tabs.activeTabId,
                            onOpen = { openBrowserOn(it) },
                            onClose = { tabs.closeTab(it.id) },
                            onMenu = { tabMenuFor = it.id },
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    if (privateTabs.isNotEmpty()) {
                        SectionHeader(
                            icon = Icons.Outlined.Lock,
                            title = tr("تب‌های ناشناس", "Private tabs"),
                            count = privateTabs.size,
                        )
                        Spacer(Modifier.height(6.dp))
                        TabGrid(
                            tabs = privateTabs,
                            manager = tabs,
                            activeId = tabs.activeTabId,
                            onOpen = { openBrowserOn(it) },
                            onClose = { tabs.closeTab(it.id) },
                            onMenu = { tabMenuFor = it.id },
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    tabs.groups.toList().forEach { group ->
                        val inGroup = tabs.tabsInGroup(group.id)
                        val ordered = TabTree.order(
                            inGroup,
                            idOf = { it.id },
                            parentOf = { tab ->
                                tab.parentId?.takeIf { pid -> inGroup.any { it.id == pid } }
                            },
                        )
                        GroupSection(
                            group = group,
                            ordered = ordered,
                            manager = tabs,
                            activeId = tabs.activeTabId,
                            onOpenGroup = {
                                tabs.capturePreview()
                                nav.openGroup(group.id)
                            },
                            onGroupMenu = { groupOptionsFor = group.id },
                            onOpenTab = { openBrowserOn(it) },
                            onCloseTab = { tabs.closeTab(it.id) },
                            onMenuTab = { tabMenuFor = it.id },
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    val savedGroups = App.store.savedGroups.toList()
                    if (savedGroups.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SectionHeader(
                            icon = Icons.Outlined.BookmarkAdd,
                            title = tr("کارگاه تب‌ها — گروه‌های ذخیره‌شده", "Tab workshop — saved groups"),
                            count = savedGroups.size,
                        )
                        Spacer(Modifier.height(6.dp))
                        savedGroups.forEach { sg ->
                            SavedGroupCard(
                                group = sg,
                                onOpen = {
                                    val valid = sg.tabs.filter { it.url.isNotBlank() }
                                    if (valid.isEmpty()) {
                                        Toast.makeText(
                                            context,
                                            tr("این گروه تبی برای باز کردن ندارد.", "This group has no tabs to open."),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        val target = tabs.createGroup(name = sg.name, colorIndex = sg.colorIndex)
                                        var first: BrowserTab? = null
                                        valid.forEach { st ->
                                            val nt = tabs.newTab(
                                                url = st.url,
                                                groupId = target.id,
                                                select = first == null,
                                            )
                                            if (st.title.isNotBlank()) nt.title = st.title
                                            if (first == null) first = nt
                                        }
                                        first?.let { tabs.selectTab(it.id) }
                                        nav.replace(KavehScreen.BROWSER)
                                    }
                                },
                                onRemove = { App.store.removeSavedGroup(sg.id) },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    Text(
                        text = tr(
                            "برای گروه‌بندی یا تودرتو کردن تب‌ها، روی کارت آن نگه دارید.",
                            "Long-press a tab card to group it or nest it under another tab.",
                        ),
                        fontSize = 11.5.sp,
                        color = TabsMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 6.dp),
                    )
                    }
                }
            }
        }

        // ---------------------------------------------------------------- undo close bar
        val closedTab = tabs.lastClosed
        if (closedTab != null && !closedTab.isNewTabPage) {
            UndoCloseBar(
                closed = closedTab,
                onUndo = {
                    val restored = tabs.restoreLastClosed()
                    if (restored != null) {
                        tabs.selectTab(restored.id)
                        nav.replace(KavehScreen.BROWSER)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }

        // ---------------------------------------------------------------- group bar
        if (tabs.groups.isNotEmpty()) {
            GroupBar(
                groups = tabs.groups.toList(),
                counts = tabs.groups.associate { it.id to tabs.tabsInGroup(it.id).size },
                onToggle = { gid ->
                    tabs.capturePreview()
                    nav.openGroup(gid)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp)
                    .padding(bottom = if (closedTab != null && !closedTab.isNewTabPage) 74.dp else 14.dp),
            )
        }
    }

    // ---------------------------------------------------------------- dialogs
    if (showTopMenu) {
        ChromeDialogCard(title = tr("گزینه‌ها", "Options"), onDismiss = { showTopMenu = false }) {
            DialogActionRow(Icons.AutoMirrored.Outlined.ArrowBack, tr("بازگشت", "Back"), onClick = {
                showTopMenu = false
                if (!nav.back()) nav.home()
            })
            DialogActionRow(Icons.Outlined.Tab, tr("تب جدید", "New tab"), onClick = {
                showTopMenu = false
                openNewTab(isPrivate = false)
            })
            DialogActionRow(Icons.Outlined.Lock, tr("تب ناشناس", "Private tab"), onClick = {
                showTopMenu = false
                openNewTab(isPrivate = true)
            })
            DialogActionRow(Icons.Outlined.Folder, tr("گروه جدید", "New group"), onClick = {
                showTopMenu = false
                val group = tabs.createGroup(
                    name = tr(
                        "گروه ${JalaliDate.toPersianDigits((tabs.groups.size + 1).toString())}",
                        "Group ${tabs.groups.size + 1}",
                    ),
                    colorIndex = tabs.groups.size % TabGroupColors.size,
                )
                groupOptionsFor = group.id
            })
            if (tabs.tabs.isNotEmpty()) {
                DialogActionRow(
                    icon = Icons.Outlined.ContentCopy,
                    title = tr("کپی نشانی همهٔ تب‌ها", "Copy all tab links"),
                    onClick = {
                        showTopMenu = false
                        val urls = tabs.tabs.filter { isAddressable(it) }
                        if (urls.isEmpty()) {
                            Toast.makeText(context, tr("نشانی‌ای برای کپی وجود ندارد.", "There is no link to copy."), Toast.LENGTH_SHORT).show()
                        } else {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Kaveh tabs", urls.joinToString("\n") { it.url }),
                            )
                            Toast.makeText(
                                context,
                                tr(
                                    "نشانی ${JalaliDate.toPersianDigits(urls.size.toString())} تب کپی شد.",
                                    "Links of ${urls.size} tabs copied.",
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                DialogActionRow(
                    icon = Icons.Outlined.BookmarkAdd,
                    title = tr("بوکمارک‌کردن همهٔ تب‌ها", "Bookmark all tabs"),
                    onClick = {
                        showTopMenu = false
                        var added = 0
                        tabs.tabs.filter { isAddressable(it) }.forEach { tab ->
                            if (!App.store.isBookmarked(tab.url)) {
                                App.store.addBookmark(tab.title, tab.url)
                                added += 1
                            }
                        }
                        Toast.makeText(
                            context,
                            if (added > 0) {
                                tr(
                                    "${JalaliDate.toPersianDigits(added.toString())} تب به بوکمارک‌ها اضافه شد.",
                                    "$added tabs were added to bookmarks.",
                                )
                            } else {
                                tr("همهٔ تب‌ها از قبل بوکمارک هستند.", "All tabs are already bookmarked.")
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                DialogActionRow(
                    icon = Icons.Outlined.Pause,
                    title = tr("خواباندن تب‌های پس‌زمینه", "Put background tabs to sleep"),
                    onClick = {
                        showTopMenu = false
                        val slept = tabs.sleepBackgroundTabs()
                        Toast.makeText(
                            context,
                            if (slept > 0) {
                                tr(
                                    "${JalaliDate.toPersianDigits(slept.toString())} تب به خواب رفت.",
                                    "$slept tabs were put to sleep.",
                                )
                            } else {
                                tr(
                                    "همهٔ تب‌های پس‌زمینه از قبل خواب هستند.",
                                    "All background tabs are already asleep.",
                                )
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                DialogActionRow(
                    icon = Icons.Outlined.BookmarkAdd,
                    title = tr("ذخیرهٔ همهٔ تب‌ها در کارگاه", "Save all tabs to the workshop"),
                    onClick = {
                        showTopMenu = false
                        val savable = tabs.tabs.filter { isAddressable(it) }
                        if (savable.isEmpty()) {
                            Toast.makeText(
                                context,
                                tr("تبی برای ذخیره وجود ندارد.", "There are no tabs to save."),
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            val name = tr(
                                "گروه ${JalaliDate.toPersianDigits((App.store.savedGroups.size + 1).toString())}",
                                "Group ${App.store.savedGroups.size + 1}",
                            )
                            App.store.addSavedGroup(
                                name = name,
                                colorIndex = tabs.groups.size % TabGroupColors.size,
                                tabs = savable.map { SavedTab(it.title, it.url) },
                            )
                            Toast.makeText(
                                context,
                                tr("گروه تب‌ها ذخیره شد.", "Tab group saved."),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                DialogActionRow(
                    icon = Icons.Outlined.Close,
                    title = tr("بستن تب‌های تکراری", "Close duplicate tabs"),
                    onClick = {
                        showTopMenu = false
                        val closed = tabs.closeDuplicateTabs()
                        Toast.makeText(
                            context,
                            if (closed > 0) {
                                tr(
                                    "${JalaliDate.toPersianDigits(closed.toString())} تب تکراری بسته شد.",
                                    "$closed duplicate tabs were closed.",
                                )
                            } else {
                                tr("تب تکراری پیدا نشد.", "No duplicate tabs found.")
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                DialogActionRow(
                    icon = Icons.Outlined.Delete,
                    title = tr("بستن همهٔ تب‌ها", "Close all tabs"),
                    tint = LocalKavehPalette.current.danger,
                    onClick = {
                        showTopMenu = false
                        tabs.closeAll()
                    },
                )
            }
        }
    }

    tabMenuFor?.let { tabId ->
        TabMenuDialog(
            tabId = tabId,
            tabs = tabs,
            onOpen = {
                tabMenuFor = null
                val tab = tabs.tabs.firstOrNull { it.id == tabId }
                if (tab != null) openBrowserOn(tab)
            },
            onNewChild = {
                tabMenuFor = null
                val tab = tabs.tabs.firstOrNull { it.id == tabId }
                if (tab != null) {
                    tabs.capturePreview()
                    val child = tabs.openChildTab("", tab.id)
                    tabs.selectTab(child.id)
                    nav.replace(KavehScreen.BROWSER)
                }
            },
            onGroup = {
                tabMenuFor = null
                groupDialogFor = tabId
            },
            onParent = {
                tabMenuFor = null
                parentDialogFor = tabId
            },
            onClose = {
                tabMenuFor = null
                tabs.closeTab(tabId)
            },
            onDismiss = { tabMenuFor = null },
        )
    }

    groupDialogFor?.let { tabId ->
        GroupPickerDialog(
            tabId = tabId,
            tabs = tabs,
            onDismiss = { groupDialogFor = null },
        )
    }

    groupOptionsFor?.let { gid ->
        GroupOptionsDialog(
            groupId = gid,
            tabs = tabs,
            onOpenNewTabInGroup = {
                groupOptionsFor = null
                nav.replace(KavehScreen.BROWSER)
            },
            onDismiss = { groupOptionsFor = null },
        )
    }

    parentDialogFor?.let { tabId ->
        ParentPickerDialog(
            tabId = tabId,
            tabs = tabs,
            onDismiss = { parentDialogFor = null },
        )
    }
}

// -------------------------------------------------------------------- top chrome

@Composable
private fun TabsTopRow(
    tabCount: Int,
    groupsMode: Boolean,
    onMenu: () -> Unit,
    onNewTab: () -> Unit,
    onShowGroups: () -> Unit,
    onShowTabs: () -> Unit,
) {
    // Chrome keeps this row physical (menu on the left, blue + on the right) even in RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(TabsChip)
                        .clickable { onMenu() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_menu),
                        contentDescription = tr("گزینه‌ها", "Options"),
                        tint = TabsInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Segmented control: grid glyph (groups overview) + tab-count pill (all tabs).
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(TabsChip)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (groupsMode) Color.White else Color.Transparent)
                        .border(
                            if (groupsMode) 1.5.dp else 0.dp,
                            if (groupsMode) TabsInk else Color.Transparent,
                            RoundedCornerShape(13.dp),
                        )
                        .clickable { onShowGroups() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_grid),
                        contentDescription = tr("نمایش گروه‌ها", "Show groups"),
                        tint = TabsInk,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (groupsMode) Color.Transparent else Color.White)
                        .border(
                            if (groupsMode) 0.dp else 1.5.dp,
                            if (groupsMode) Color.Transparent else TabsInk,
                            RoundedCornerShape(13.dp),
                        )
                        .clickable { onShowTabs() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_kv_tab),
                            contentDescription = tr("شمار تب‌ها", "Tab count"),
                            tint = TabsInk,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = JalaliDate.toPersianDigits(tabCount.toString()),
                            color = TabsInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ChromeNavy)
                        .clickable { onNewTab() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_plus),
                        contentDescription = tr("تب جدید", "New tab"),
                        tint = Color.White,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabsTooltip(onDismiss: () -> Unit) {
    // The navy bubble hangs under the top row with a small upward pointer aligned with the
    // round menu button on the physical left.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clickable { onDismiss() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val navy = ChromeNavy
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .padding(start = 22.dp)
                    .size(width = 22.dp, height = 11.dp),
            ) {
                val path = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width, size.height)
                    lineTo(size.width / 2f, 0f)
                    close()
                }
                drawPath(path, navy)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(navy)
                .padding(horizontal = 18.dp, vertical = 15.dp),
        ) {
            Text(
                text = tr(
                    "اکنون می‌توانید به‌راحتی به گروه‌های اینجا برگه اضافه کنید",
                    "You can now easily add tabs to your groups here",
                ),
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = kavehFontFamily(),
            )
        }
    }
}

@Composable
private fun GroupSuggestionCard(count: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(shape)
            .background(Color(0xFFF5F7FB))
            .border(1.dp, Color(0xFFE3E7F0), shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InactiveGroupsIcon()
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("گروه‌ها و تب‌های استفاده‌نشده یا تکراری", "Unused or duplicate groups and tabs"),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = ChromeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr(
                    "(${JalaliDate.toPersianDigits(count.toString())}) مورد غیرفعال",
                    "($count) inactive items",
                ),
                fontSize = 12.5.sp,
                color = TabsMuted,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_kv_chevron_left),
            contentDescription = tr("باز کردن گروه‌ها", "Show groups"),
            tint = Color(0xFF3C4043),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun InactiveGroupsIcon() {
    val ink = ChromeNavy
    Canvas(modifier = Modifier.size(32.dp)) {
        val d = density
        val dashed = Stroke(
            width = 2.1f * d,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * d, 5f * d)),
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(2.5f * d, 2.5f * d),
            size = Size(27f * d, 27f * d),
            cornerRadius = CornerRadius(8.5f * d, 8.5f * d),
            style = dashed,
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(9.5f * d, 10f * d),
            size = Size(10f * d, 9f * d),
            cornerRadius = CornerRadius(2.5f * d, 2.5f * d),
            style = Stroke(width = 1.9f * d),
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(13.5f * d, 13.5f * d),
            size = Size(9f * d, 8f * d),
            cornerRadius = CornerRadius(2.5f * d, 2.5f * d),
            style = Stroke(width = 1.9f * d),
        )
    }
}

// -------------------------------------------------------------------- grid & cards

@Composable
private fun SectionHeader(icon: ImageVector, title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TabsMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = ChromeInk,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = tr(
                "${JalaliDate.toPersianDigits(count.toString())} تب",
                if (count == 1) "1 tab" else "$count tabs",
            ),
            fontSize = 11.5.sp,
            color = TabsMuted,
        )
    }
}

@Composable
internal fun TabGrid(
    tabs: List<Pair<BrowserTab, Int>>,
    manager: TabManager,
    activeId: String?,
    onOpen: (BrowserTab) -> Unit,
    onClose: (BrowserTab) -> Unit,
    onMenu: (BrowserTab) -> Unit,
    groupColor: Color? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tabs.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { (tab, depth) ->
                    TabCard(
                        tab = tab,
                        depth = depth,
                        active = tab.id == activeId,
                        preview = manager.previewOf(tab.id),
                        groupColor = groupColor,
                        onOpen = { onOpen(tab) },
                        onClose = { onClose(tab) },
                        onMenu = { onMenu(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabCard(
    tab: BrowserTab,
    depth: Int,
    active: Boolean,
    preview: Bitmap?,
    groupColor: Color?,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    val coloredHeader = active || groupColor != null
    val headerBg = when {
        active -> ChromeNavy
        groupColor != null -> groupColor
        else -> Color.White
    }
    val headerFg = if (coloredHeader) Color.White else ChromeInk
    val borderColor = when {
        active -> ChromeNavy
        groupColor != null -> groupColor
        else -> TabsCardBorder
    }
    val title = tab.title.ifBlank {
        if (tab.isNewTabPage || tab.url.isBlank()) tr("صفحهٔ جدید", "New page") else UrlUtils.hostOf(tab.url) ?: tab.url
    }
    val image = remember(preview) { preview?.asImageBitmap() }

    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(if (coloredHeader) 2.dp else 1.dp, borderColor, shape)
            .combinedClickable(onClick = onOpen, onLongClick = onMenu),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(headerBg)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabFavicon(tab = tab, fg = headerFg)
            Spacer(Modifier.width(6.dp))
            if (depth > 0) {
                Icon(
                    imageVector = Icons.Outlined.SubdirectoryArrowLeft,
                    contentDescription = tr("تب تودرتو", "Nested tab"),
                    tint = headerFg.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(2.dp))
            }
            Text(
                text = title,
                color = headerFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = kavehFontFamily(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (tab.pinned) {
                Icon(
                    imageVector = Icons.Outlined.Pin,
                    contentDescription = tr("تب سنجاق‌شده", "Pinned tab"),
                    tint = headerFg.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(3.dp))
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kv_close),
                    contentDescription = tr("بستن تب", "Close tab"),
                    tint = if (coloredHeader) Color.White else TabsMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NtpBackground)
                .aspectRatio(0.72f),
        ) {
            when {
                tab.isNewTabPage || tab.url.isBlank() -> MiniNtpPreview()
                image != null -> Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> PagePlaceholder(
                    host = UrlUtils.hostOf(tab.url) ?: tab.url,
                    private = tab.isPrivate,
                    tor = tab.isTorSpace,
                )
            }
            if (tab.isSleeping) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xB3FFFFFF)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Pause,
                        contentDescription = null,
                        tint = TabsInk,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tr("خوابیده", "Sleeping"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TabsMuted,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TabFavicon(tab: BrowserTab, fg: Color, size: Dp = 22.dp) {
    when {
        tab.isPrivate -> Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(size),
        )
        tab.isTorSpace -> Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(size),
        )
        tab.isNewTabPage || tab.url.isBlank() -> KavehLogo(size = size)
        else -> {
            val host = UrlUtils.hostOf(tab.url) ?: tab.url
            val toneList = listOf(
                Color(0xFF4285F4),
                Color(0xFF188038),
                Color(0xFFD93025),
                Color(0xFF9334E6),
                Color(0xFFE37400),
                Color(0xFF12A4AF),
            )
            val hash = host.hashCode().let { if (it < 0) -it else it }
            val tone = toneList[hash % toneList.size]
            val letter = host.removePrefix("www.").trim().take(1).uppercase().ifEmpty { "•" }
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(tone),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    color = Color.White,
                    fontSize = (size.value * 0.5f).sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun MiniNtpPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KavehLogo(size = 26.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr("کاوه", "Kaveh"),
            style = TextStyle(
                color = KavehBrandColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = kavehFontFamily(),
            ),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(50))
                .background(NtpPill),
        )
        Spacer(Modifier.height(9.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NtpCard)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE3E8F0)),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NtpCard)
                .padding(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFD5DCE8)),
            )
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFE1E6EF)),
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFE1E6EF)),
            )
        }
    }
}

@Composable
private fun PagePlaceholder(host: String, private: Boolean, tor: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = when {
                private -> Icons.Outlined.Lock
                tor -> Icons.Outlined.Shield
                else -> Icons.Outlined.Public
            },
            contentDescription = null,
            tint = Color(0xFF9AA0A6),
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = host,
            fontSize = 10.5.sp,
            color = TabsMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupSection(
    group: TabGroup,
    ordered: List<Pair<BrowserTab, Int>>,
    manager: TabManager,
    activeId: String?,
    onOpenGroup: () -> Unit,
    onGroupMenu: () -> Unit,
    onOpenTab: (BrowserTab) -> Unit,
    onCloseTab: (BrowserTab) -> Unit,
    onMenuTab: (BrowserTab) -> Unit,
) {
    val color = groupColor(group.colorIndex)
    val shape = RoundedCornerShape(22.dp)
    val ink = TabsInk
    val muted = TabsMuted
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.13f))
            .border(1.5.dp, color.copy(alpha = 0.5f), shape)
            .padding(10.dp),
    ) {
        // مثل کروم: سربرگ گروه (با نقطهٔ رنگی، نام و شمار تب‌ها) و زیر آن تب‌های گروه
        // در دو ستون کنار هم، نه یک ردیف افقی کوچک.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(onClick = onOpenGroup)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = group.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = tr(
                    "${JalaliDate.toPersianDigits(ordered.size.toString())} تب",
                    if (ordered.size == 1) "1 tab" else "${ordered.size} tabs",
                ),
                fontSize = 11.5.sp,
                color = muted,
            )
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = onGroupMenu),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kv_menu),
                    contentDescription = tr("گزینه‌های گروه", "Group options"),
                    tint = ink,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        if (ordered.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            TabGrid(
                tabs = ordered,
                manager = manager,
                activeId = activeId,
                onOpen = onOpenTab,
                onClose = onCloseTab,
                onMenu = onMenuTab,
            )
        }
    }
}

/** Small page preview shown inside a tab-group card in the tab switcher. */
@Composable
private fun GroupPreviewCard(tab: BrowserTab, preview: Bitmap?, color: Color) {
    val shape = RoundedCornerShape(12.dp)
    val title = tab.title.ifBlank {
        if (tab.isNewTabPage || tab.url.isBlank()) tr("صفحهٔ جدید", "New page")
        else UrlUtils.hostOf(tab.url) ?: tab.url
    }
    val image = remember(preview) { preview?.asImageBitmap() }
    Column(
        modifier = Modifier
            .size(width = 96.dp, height = 78.dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, color.copy(alpha = 0.45f), shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(color.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                KavehLogo(size = 22.dp)
            }
        }
        Text(
            text = title,
            fontSize = 9.5.sp,
            color = Color(0xFF1F2933),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
        )
    }
}


// -------------------------------------------------------------------- undo bar & empty

@Composable
private fun UndoCloseBar(
    closed: ClosedTab,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF2B2F36))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tr(
                "«${closed.title.ifBlank { UrlUtils.hostOf(closed.url) ?: tr("تب", "Tab") }}» بسته شد",
                "\"${closed.title.ifBlank { UrlUtils.hostOf(closed.url) ?: tr("Tab", "Tab") }}\" closed",
            ),
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = tr("واگرد", "Undo"),
            color = Color(0xFF8AB4F8),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onUndo() }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun EmptyTabsState(
    onNewTab: () -> Unit,
    onPrivateTab: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(TabsChip),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_kv_tab),
                contentDescription = null,
                tint = TabsInk,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("تبی باز نیست", "No tab is open"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ChromeInk,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr("برای شروع یک تب جدید یا ناشناس باز کنید.", "Open a new tab or a private tab to start."),
            style = MaterialTheme.typography.bodySmall,
            color = TabsMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(text = tr("تب جدید", "New tab"), onClick = onNewTab)
            PillButton(text = tr("تب ناشناس", "Private tab"), filled = false, onClick = onPrivateTab)
        }
    }
}

// -------------------------------------------------------------------- dialogs

@Composable
internal fun TabMenuDialog(
    tabId: String,
    tabs: TabManager,
    onOpen: () -> Unit,
    onNewChild: () -> Unit,
    onGroup: () -> Unit,
    onParent: () -> Unit,
    onClose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    val tab = tabs.tabs.firstOrNull { it.id == tabId } ?: return
    ChromeDialogCard(
        title = tab.title.ifBlank { if (tab.isNewTabPage) tr("صفحهٔ جدید", "New page") else tr("تب", "Tab") },
        onDismiss = onDismiss,
    ) {
        DialogActionRow(Icons.Outlined.OpenInNew, tr("باز کردن تب", "Open tab"), onOpen)
        DialogActionRow(
            icon = Icons.Outlined.Pin,
            title = if (tab.pinned) tr("برداشتن سنجاق", "Unpin tab") else tr("سنجاق کردن تب", "Pin tab"),
            onClick = {
                tabs.togglePinned(tabId)
                onDismiss()
            },
        )
        if (tab.id != tabs.activeTabId && !tab.pinned && !tab.isSleeping && !tab.isTorSpace) {
            DialogActionRow(
                icon = Icons.Outlined.Pause,
                title = tr("خواباندن تب", "Put tab to sleep"),
                onClick = {
                    tabs.sleepTab(tabId)
                    Toast.makeText(
                        context,
                        tr("تب خواباند.", "Tab put to sleep."),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onDismiss()
                },
            )
        }
        if (tab.groupId != null) {
            DialogActionRow(
                icon = Icons.Outlined.Folder,
                title = tr("حذف از گروه", "Remove from group"),
                onClick = {
                    tabs.removeTabFromGroup(tabId)
                    onDismiss()
                },
            )
        }
        if (!tab.isNewTabPage && tab.url.isNotBlank() && !tab.isPrivate && !tab.isTorSpace) {
            DialogActionRow(
                icon = Icons.Outlined.Star,
                title = tr("افزودن به هایلایت‌ها", "Add to highlights"),
                onClick = {
                    App.store.addHighlight(tab.url, tab.title)
                    Toast.makeText(
                        context,
                        tr("به هایلایت‌ها اضافه شد.", "Added to highlights."),
                        Toast.LENGTH_SHORT,
                    ).show()
                    onDismiss()
                },
            )
        }
        if (!tab.isNewTabPage && tab.url.isNotBlank()) {
            DialogActionRow(Icons.Outlined.ContentCopy, tr("کپی نشانی", "Copy link"), onClick = {
                runCatching {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(tr("نشانی", "Link"), tab.url))
                    Toast.makeText(context, tr("نشانی کپی شد.", "Link copied."), Toast.LENGTH_SHORT).show()
                }
                onDismiss()
            })
            DialogActionRow(Icons.Outlined.Share, tr("هم‌رسانی نشانی", "Share link"), onClick = {
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, tab.url)
                    }
                    context.startActivity(Intent.createChooser(send, tr("هم‌رسانی نشانی", "Share link")))
                }
                onDismiss()
            })
        }
        DialogActionRow(Icons.Outlined.SubdirectoryArrowLeft, tr("تب جدید داخل این تب", "New nested tab"), onNewChild)
        DialogActionRow(Icons.Outlined.Folder, tr("افزودن به گروه…", "Add to group…"), onGroup)
        DialogActionRow(Icons.Outlined.Tab, tr("تغییر تب والد…", "Change parent tab…"), onParent)
        DialogActionRow(
            icon = Icons.Outlined.Close,
            title = tr("بستن تب", "Close tab"),
            tint = p.danger,
            onClick = onClose,
        )
    }
}

@Composable
private fun DialogActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: p.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (tint != null) tint else p.text,
        )
    }
}


/**
 * Story-style highlight strip at the top of the tab switcher. The site the user pinned from
 * the page menu appears as a round ring (like an Instagram story); tapping opens it in a new
 * tab and the small × removes it.
 */
@Composable
private fun StoryHighlightRow(
    highlights: List<Highlight>,
    onOpen: (Highlight) -> Unit,
    onRemove: (Highlight) -> Unit,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        highlights.forEach { h ->
            val host = UrlUtils.hostOf(h.url) ?: h.url
            val initial = h.title.ifBlank { host }.trim().take(1).uppercase().ifEmpty { "K" }
            Column(
                modifier = Modifier.width(64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, p.accent, CircleShape)
                        .clickable { onOpen(h) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(p.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            color = p.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(19.dp)
                            .clip(CircleShape)
                            .background(p.glassStrong)
                            .clickable { onRemove(h) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr("حذف هایلایت", "Remove highlight"),
                            tint = p.textMuted,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = h.title.ifBlank { host },
                    fontSize = 10.5.sp,
                    color = ChromeInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SavedGroupCard(
    group: SavedGroup,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val color = groupColor(group.colorIndex)
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .clickable { onOpen() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 6.dp, height = 30.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ChromeInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tr(
                    "${JalaliDate.toPersianDigits(group.tabs.size.toString())} تب ذخیره‌شده",
                    if (group.tabs.size == 1) "1 saved tab" else "${group.tabs.size} saved tabs",
                ),
                fontSize = 11.5.sp,
                color = TabsMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = tr("حذف گروه ذخیره‌شده", "Delete saved group"),
                tint = TabsMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun GroupBar(
    groups: List<TabGroup>,
    counts: Map<String, Int>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.forEach { g ->
            val color = groupColor(g.colorIndex)
            val shape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(color.copy(alpha = 0.18f))
                    .border(1.dp, color.copy(alpha = 0.55f), shape)
                    .clickable { onToggle(g.id) }
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = g.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ChromeInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(5.dp))
                val count = counts[g.id] ?: 0
                Text(
                    text = if (App.store.language == "en") count.toString() else JalaliDate.toPersianDigits(count.toString()),
                    fontSize = 11.sp,
                    color = TabsMuted,
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = if (App.store.language == "en") {
                        Icons.AutoMirrored.Outlined.ArrowForward
                    } else {
                        Icons.AutoMirrored.Outlined.ArrowBack
                    },
                    contentDescription = tr("باز کردن صفحهٔ گروه", "Open group page"),
                    tint = color,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
