package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.TabGroup
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.TabTree
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.EmptyState
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette

/**
 * Chrome-style tab switcher: a top bar with new-tab / incognito / close-all actions, coloured
 * collapsible tab groups, and nested tabs drawn with indentation and a connector. Groups and
 * nesting are stored in [TabManager]; ordering comes from the pure [TabTree] helper.
 */
@Composable
fun TabsScreen(nav: NavState, tabs: TabManager) {
    CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        TabsScreenContent(nav = nav, tabs = tabs)
    }
}

@Composable
private fun TabsScreenContent(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current

    var groupDialogFor by remember { mutableStateOf<String?>(null) }
    var groupOptionsFor by remember { mutableStateOf<String?>(null) }
    var parentDialogFor by remember { mutableStateOf<String?>(null) }
    var tabMenuFor by remember { mutableStateOf<String?>(null) }

    fun openBrowserOn(tab: BrowserTab) {
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ------------------------------------------------------------ Chrome tab top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircleButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "بازگشت",
                    size = 40.dp,
                    tint = p.text,
                    onClick = {
                        if (!nav.back()) nav.home()
                    },
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تب‌ها",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                    )
                    Text(
                        text = "${tabs.tabs.size} تب باز",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                    )
                }
                IconCircleButton(
                    icon = Icons.Outlined.Lock,
                    contentDescription = "تب ناشناس",
                    size = 40.dp,
                    tint = p.text,
                    onClick = {
                        tabs.newTab(null, isPrivate = true)
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
                Spacer(Modifier.width(6.dp))
                IconCircleButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "بستن همه",
                    size = 40.dp,
                    tint = if (tabs.tabs.isEmpty()) p.textMuted.copy(alpha = 0.4f) else p.text,
                    onClick = { if (tabs.tabs.isNotEmpty()) tabs.closeAll() },
                )
                Spacer(Modifier.width(6.dp))
                IconCircleButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "تب جدید",
                    filled = true,
                    size = 40.dp,
                    onClick = {
                        tabs.newTab()
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
            }

            // ------------------------------------------------------------ quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChromeActionChip(
                    icon = Icons.Outlined.Add,
                    text = "تب جدید",
                    onClick = {
                        tabs.newTab()
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
                ChromeActionChip(
                    icon = Icons.Outlined.Lock,
                    text = "تب ناشناس",
                    onClick = {
                        tabs.newTab(null, isPrivate = true)
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
                ChromeActionChip(
                    icon = Icons.Outlined.Folder,
                    text = "گروه جدید",
                    onClick = {
                        val group = tabs.createGroup(
                            name = "گروه ${tabs.groups.size + 1}",
                            colorIndex = tabs.groups.size % TabGroupColors.size,
                        )
                        groupOptionsFor = group.id
                    },
                )
            }

            if (tabs.tabs.isEmpty() && tabs.groups.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Tab,
                    title = "تبی باز نیست",
                    subtitle = "یک تب جدید یا ناشناس باز کنید.",
                    modifier = Modifier.padding(top = 60.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(top = 8.dp, bottom = 24.dp),
                ) {
                    val tabList = tabs.tabs.toList()
                    val ordered = TabTree.order(tabList, { it.id }, { it.parentId })
                    val orderedTabs = ordered.map { it.first }
                    val depthOf = ordered.associate { it.first.id to it.second }
                    val seenGroups = mutableSetOf<String>()

                    fun subtree(root: BrowserTab): List<Pair<BrowserTab, Int>> {
                        val start = orderedTabs.indexOfFirst { it.id == root.id }
                        if (start < 0) return emptyList()
                        val out = mutableListOf<Pair<BrowserTab, Int>>()
                        for (i in start + 1 until orderedTabs.size) {
                            val d = depthOf[orderedTabs[i].id] ?: 0
                            if (d <= 0) break
                            out.add(orderedTabs[i] to d)
                        }
                        return out
                    }

                    val roots = ordered.filter { it.second == 0 }.map { it.first }
                    roots.forEach rootLoop@{ root ->
                        val gid = root.groupId
                        if (gid == null) {
                            TabRowItem(
                                tab = root,
                                depth = 0,
                                active = root.id == tabs.activeTabId,
                                onOpen = { openBrowserOn(root) },
                                onClose = { tabs.closeTab(root.id) },
                                onMenu = { tabMenuFor = root.id },
                                nested = false,
                            )
                            subtree(root).forEach { (child, depth) ->
                                TabRowItem(
                                    tab = child,
                                    depth = depth,
                                    active = child.id == tabs.activeTabId,
                                    onOpen = { openBrowserOn(child) },
                                    onClose = { tabs.closeTab(child.id) },
                                    onMenu = { tabMenuFor = child.id },
                                    nested = true,
                                )
                            }
                        } else if (seenGroups.add(gid)) {
                            val group = tabs.groups.firstOrNull { it.id == gid } ?: return@rootLoop
                            GroupBlock(
                                group = group,
                                tabs = tabs,
                                onOpenTab = { openBrowserOn(it) },
                                onCloseTab = { tabs.closeTab(it.id) },
                                onTabMenu = { tabMenuFor = it.id },
                                onGroupMenu = { groupOptionsFor = group.id },
                            )
                        }
                    }

                    // Empty groups (just created, or all their tabs were closed) are still shown
                    // so the user can add tabs or remove the group.
                    tabs.groups.toList().forEach { group ->
                        if (group.id !in seenGroups) {
                            GroupBlock(
                                group = group,
                                tabs = tabs,
                                onOpenTab = { openBrowserOn(it) },
                                onCloseTab = { tabs.closeTab(it.id) },
                                onTabMenu = { tabMenuFor = it.id },
                                onGroupMenu = { groupOptionsFor = group.id },
                            )
                        }
                    }

                    InfoNote(
                        text = "گروه‌ها قابل باز و بسته شدن هستند و هر تب می‌تواند داخل تب دیگری " +
                            "قرار بگیرد. تب ناشناس در تاریخچه ذخیره نمی‌شود و با بستنش کوکی‌های " +
                            "نشست پاک می‌شوند.",
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------- dialogs
    tabMenuFor?.let { tabId ->
        TabMenuDialog(
            tabId = tabId,
            tabs = tabs,
            onOpen = {
                tabMenuFor = null
                val tab = tabs.tabs.firstOrNull { it.id == tabId }
                if (tab != null) {
                    tabs.selectTab(tab.id)
                    nav.replace(KavehScreen.BROWSER)
                }
            },
            onNewChild = {
                tabMenuFor = null
                val tab = tabs.tabs.firstOrNull { it.id == tabId }
                if (tab != null) {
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

@Composable
private fun ChromeActionChip(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Color(0xFFF1F3F4))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = p.text,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = p.text,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun GroupBlock(
    group: TabGroup,
    tabs: TabManager,
    onOpenTab: (BrowserTab) -> Unit,
    onCloseTab: (BrowserTab) -> Unit,
    onTabMenu: (BrowserTab) -> Unit,
    onGroupMenu: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val color = groupColor(group.colorIndex)
    val inGroup = tabs.tabsInGroup(group.id)
    val ordered = TabTree.order(
        inGroup,
        idOf = { it.id },
        parentOf = { tab ->
            tab.parentId?.takeIf { pid -> inGroup.any { it.id == pid } }
        },
    )
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { tabs.toggleGroupCollapsed(group.id) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (group.collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                    contentDescription = if (group.collapsed) "باز کردن گروه" else "بستن گروه",
                    tint = p.text,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${inGroup.size} تب",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onGroupMenu() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "گزینه‌های گروه",
                    tint = p.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (!group.collapsed) {
            Spacer(Modifier.height(6.dp))
            if (ordered.isEmpty()) {
                Text(
                    text = "این گروه هنوز تبی ندارد. از منوی گروه «تب جدید در گروه» را بزنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
            } else {
                ordered.forEach { (tab, depth) ->
                    TabRowItem(
                        tab = tab,
                        depth = depth,
                        active = tab.id == tabs.activeTabId,
                        onOpen = { onOpenTab(tab) },
                        onClose = { onCloseTab(tab) },
                        onMenu = { onTabMenu(tab) },
                        nested = depth > 0,
                        groupTint = color,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabRowItem(
    tab: BrowserTab,
    depth: Int,
    active: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onMenu: () -> Unit,
    nested: Boolean,
    groupTint: Color? = null,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        active -> p.accent.copy(alpha = 0.10f)
        else -> Color.White
    }
    val borderColor = when {
        active -> p.accent.copy(alpha = 0.45f)
        groupTint != null -> groupTint.copy(alpha = 0.30f)
        else -> Color(0xFFE8EAED)
    }
    val title = tab.title.ifBlank {
        if (tab.isNewTabPage || tab.url.isBlank()) "صفحهٔ جدید" else UrlUtils.hostOf(tab.url) ?: tab.url
    }
    val subtitle = when {
        tab.isNewTabPage || tab.url.isBlank() -> "صفحهٔ جست‌وجوی کاوه"
        else -> UrlUtils.hostOf(tab.url) ?: tab.url
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 14).dp, bottom = 8.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable { onOpen() }
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (nested) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.accent2.copy(alpha = 0.55f)),
            )
            Spacer(Modifier.width(6.dp))
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        tab.isPrivate -> Color(0xFF5F6368).copy(alpha = 0.14f)
                        tab.isTorSpace -> Color(0xFF9334E6).copy(alpha = 0.14f)
                        active -> p.accent.copy(alpha = 0.16f)
                        else -> Color(0xFFF1F3F4)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    tab.isPrivate -> Icons.Outlined.Lock
                    tab.isTorSpace -> Icons.Outlined.Shield
                    else -> Icons.Outlined.Language
                },
                contentDescription = null,
                tint = when {
                    tab.isPrivate -> Color(0xFF5F6368)
                    tab.isTorSpace -> Color(0xFF9334E6)
                    active -> p.accent
                    else -> p.textMuted
                },
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (nested) {
                    Icon(
                        imageVector = Icons.Outlined.SubdirectoryArrowLeft,
                        contentDescription = "تب تودرتو",
                        tint = p.accent2,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = if (nested) "تب داخلی • $subtitle" else subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (active) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(p.accent),
            )
            Spacer(Modifier.width(4.dp))
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "بستن تب",
                tint = p.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable { onMenu() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "گزینه‌های تب",
                tint = p.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TabMenuDialog(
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
    val tab = tabs.tabs.firstOrNull { it.id == tabId } ?: return
    ChromeDialogCard(
        title = tab.title.ifBlank { if (tab.isNewTabPage) "صفحهٔ جدید" else "تب" },
        onDismiss = onDismiss,
    ) {
        DialogActionRow(Icons.Outlined.OpenInNew, "باز کردن تب", onOpen)
        DialogActionRow(Icons.Outlined.SubdirectoryArrowLeft, "تب جدید داخل این تب", onNewChild)
        DialogActionRow(Icons.Outlined.Folder, "افزودن به گروه…", onGroup)
        DialogActionRow(Icons.Outlined.Tab, "تغییر تب والد…", onParent)
        DialogActionRow(
            icon = Icons.Outlined.Close,
            title = "بستن تب",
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
