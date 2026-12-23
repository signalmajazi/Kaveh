package ir.kaveh.browser.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.TabTree
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.backdropTextShadow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground
import ir.kaveh.browser.util.JalaliDate

/**
 * Dedicated page for one tab group (like Chrome's tab-group view). It never replaces the
 * current tab: opening a tab here selects it and returns to the browser only when the user
 * taps a tab card. The group's tabs are shown as a grid, and the "+" action creates a new tab
 * that stays inside this group.
 */
@Composable
fun GroupScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val groupId = nav.groupId
    val group = tabs.groups.firstOrNull { it.id == groupId }

    var showOptions by remember { mutableStateOf(false) }
    var tabMenuFor by remember { mutableStateOf<String?>(null) }
    var groupDialogFor by remember { mutableStateOf<String?>(null) }
    var parentDialogFor by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = showOptions || tabMenuFor != null || groupDialogFor != null || parentDialogFor != null) {
        when {
            showOptions -> showOptions = false
            tabMenuFor != null -> tabMenuFor = null
            parentDialogFor != null -> parentDialogFor = null
            else -> groupDialogFor = null
        }
    }

    val shadow = backdropTextShadow()
    val titleColor = p.backdropText
    val mutedColor = p.backdropTextMuted

    fun openTab(tab: BrowserTab) {
        tabs.capturePreview()
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    fun newTabInGroup() {
        val gid = groupId ?: return
        tabs.capturePreview()
        val tab = tabs.newTab(null, groupId = gid)
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(kavehScreenBackground(p.bgBase)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(p.glass)
                        .border(1.dp, p.border, CircleShape)
                        .clickable { if (!nav.back()) nav.home() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_chevron_left),
                        contentDescription = tr("بازگشت", "Back"),
                        tint = titleColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group?.name ?: tr("گروه تب‌ها", "Tab group"),
                        style = MaterialTheme.typography.titleLarge.copy(shadow = shadow),
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val count = group?.let { tabs.tabsInGroup(it.id).size } ?: 0
                    Text(
                        text = tr(
                            "${JalaliDate.toPersianDigits(count.toString())} تب در این گروه",
                            if (count == 1) "1 tab in this group" else "$count tabs in this group",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
                        color = mutedColor,
                    )
                }
                if (group != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(p.glass)
                            .border(1.dp, p.border, CircleShape)
                            .clickable { showOptions = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_kv_menu),
                            contentDescription = tr("گزینه‌های گروه", "Group options"),
                            tint = titleColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            if (group == null) {
                Spacer(Modifier.height(22.dp))
                GlassCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                    Text(
                        text = tr(
                            "این گروه دیگر وجود ندارد.",
                            "This group no longer exists.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text,
                    )
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = tr("بازگشت", "Back"),
                        onClick = { if (!nav.back()) nav.home() },
                    )
                }
                Spacer(Modifier.height(24.dp))
                return@Column
            }

            val color = groupColor(group.colorIndex)
            Spacer(Modifier.height(12.dp))
            // Group colour strip + actions, like Chrome's pill row under the group title.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                        .clickable { newTabInGroup() }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_plus),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = tr("تب جدید در گروه", "New tab in group"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(p.glass)
                        .border(1.dp, p.border, CircleShape)
                        .clickable { showOptions = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_grid),
                        contentDescription = tr("گزینه‌های گروه", "Group options"),
                        tint = titleColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            val inGroup = tabs.tabsInGroup(group.id)
            val ordered = TabTree.order(
                inGroup,
                idOf = { it.id },
                parentOf = { tab -> tab.parentId?.takeIf { pid -> inGroup.any { it.id == pid } } },
            )
            if (ordered.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                    Text(
                        text = tr(
                            "این گروه هنوز تبی ندارد. با دکمهٔ «تب جدید در گروه» یک تب داخل همین گروه بسازید.",
                            "This group has no tabs yet. Use \"New tab in group\" to add one.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text,
                    )
                }
            } else {
                TabGrid(
                    tabs = ordered,
                    manager = tabs,
                    activeId = tabs.activeTabId,
                    onOpen = { openTab(it) },
                    onClose = { tabs.closeTab(it.id) },
                    onMenu = { tabMenuFor = it.id },
                    groupColor = color,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showOptions && groupId != null) {
        GroupOptionsDialog(
            groupId = groupId,
            tabs = tabs,
            onOpenNewTabInGroup = {
                tabs.capturePreview()
                nav.replace(KavehScreen.BROWSER)
            },
            onDismiss = { showOptions = false },
        )
    }

    tabMenuFor?.let { tabId ->
        TabMenuDialog(
            tabId = tabId,
            tabs = tabs,
            onOpen = {
                tabMenuFor = null
                tabs.tabs.firstOrNull { it.id == tabId }?.let { openTab(it) }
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

    parentDialogFor?.let { tabId ->
        ParentPickerDialog(tabId = tabId, tabs = tabs, onDismiss = { parentDialogFor = null })
    }
}
