package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.ui.theme.kavehScreenBackground
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.util.Support

/**
 * Kaveh home screen: a warm-paper start page with the compact search card,
 * most-visited shortcuts, a Discover-like card, continue-browsing, and Kaveh's bottom bar
 * (menu, tab-count pill, new tab, home). The overflow menu holds bookmarks, history,
 * downloads, appearance, settings and support so the page itself stays uncluttered.
 */
@Composable
fun HomeScreen(nav: NavState, tabs: TabManager) {
    val context = LocalContext.current
    val tor = App.tor
    var showMenu by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                tr("برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}", "No email app found; support address copied: ${Support.EMAIL}"),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun openNewTab(isPrivate: Boolean) {
        tabs.capturePreview()
        // New tabs stay inside the active tab's group (Chrome behaviour); private tabs never do.
        val groupId = if (isPrivate) null else tabs.activeTab?.groupId
        tabs.newTab(null, isPrivate = isPrivate, groupId = groupId)
        nav.go(KavehScreen.BROWSER)
    }

    fun openInGroup(url: String) {
        tabs.capturePreview()
        tabs.newTab(url, groupId = tabs.activeTab?.groupId)
        nav.go(KavehScreen.BROWSER)
    }

    run {
        val p = LocalKavehPalette.current
        BackHandler(enabled = showMenu || showCreateGroup) {
            showMenu = false
            showCreateGroup = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(kavehScreenBackground(NtpBackground)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ChromeStartPage(
                    nav = nav,
                    onOpenUrl = { url -> openInGroup(url) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .statusBarsPadding(),
                    header = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (tor.unlocked) {
                                HeaderIcon(Icons.Outlined.Shield, tr("فضای تور", "Tor space")) {
                                    nav.go(KavehScreen.TOR_SPACE)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            // Kaveh brand mark.
                            KavehLogo(size = 34.dp)
                        }
                    },
                )

                // Chrome-style group chips above the bottom bar: tap opens the group's own page,
                // "+" creates a group right here with the current tab inside it.
                if (tabs.groups.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.glassStrong),
                    ) {
                        GroupChipStrip(
                            groups = tabs.groups.toList(),
                            counts = tabs.groups.associate { g -> g.id to tabs.tabs.count { it.groupId == g.id } },
                            activeGroupId = tabs.activeTab?.groupId,
                            onOpenGroup = { gid ->
                                tabs.capturePreview()
                                nav.openGroup(gid)
                            },
                            onCreateGroup = { showCreateGroup = true },
                        )
                    }
                }

                HomeBottomBar(
                    tabCount = tabs.tabs.size,
                    onMenu = { showMenu = true },
                    onTabs = {
                        tabs.capturePreview()
                        nav.go(KavehScreen.TABS)
                    },
                    onNewTab = { openNewTab(isPrivate = false) },
                    onHome = { },
                )
            }

            if (showCreateGroup) {
                CreateGroupDialog(
                    onDismiss = { showCreateGroup = false },
                    onCreate = { name, colorIndex ->
                        val group = tabs.createGroup(name, colorIndex)
                        val current = tabs.activeTab
                        if (current != null && !current.isPrivate) tabs.addTabToGroup(current.id, group.id)
                        tabs.setGroupCollapsed(group.id, false)
                        showCreateGroup = false
                    },
                )
            }

            if (showMenu) {
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B1F1C).copy(alpha = 0.42f))
                        .clickable(interactionSource = interaction, indication = null) { showMenu = false },
                ) {
                    GlassCard(
                        strong = true,
                        radius = 20.dp,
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
                                .heightIn(max = 520.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            HomeMenuItem(Icons.Outlined.Add, tr("تب جدید", "New tab")) {
                                showMenu = false
                                openNewTab(isPrivate = false)
                            }
                            HomeMenuItem(Icons.Outlined.Lock, tr("تب ناشناس", "Private tab")) {
                                showMenu = false
                                openNewTab(isPrivate = true)
                            }
                            HomeMenuItem(Icons.Outlined.Star, tr("بوکمارک‌ها", "Bookmarks")) {
                                showMenu = false
                                nav.go(KavehScreen.BOOKMARKS)
                            }
                            HomeMenuItem(Icons.Outlined.Public, tr("وب‌سایت‌های پربازدید", "Popular websites")) {
                                showMenu = false
                                nav.go(KavehScreen.POPULAR_SITES)
                            }
                            HomeMenuItem(Icons.Outlined.History, tr("تاریخچه", "History")) {
                                showMenu = false
                                nav.go(KavehScreen.HISTORY)
                            }
                            HomeMenuItem(Icons.Outlined.Download, tr("دانلودها", "Downloads")) {
                                showMenu = false
                                nav.go(KavehScreen.DOWNLOADS)
                            }
                            HomeMenuItem(Icons.Outlined.MenuBook, tr("فهرست خواندن", "Reading list")) {
                                showMenu = false
                                nav.go(KavehScreen.READING_LIST)
                            }
                            HomeMenuItem(
                                Icons.Outlined.Shield,
                                tr("آمار مسدودسازی تبلیغات", "Ad-blocking statistics"),
                            ) {
                                showMenu = false
                                nav.go(KavehScreen.AD_BLOCK_STATS)
                            }
                            HomeMenuItem(Icons.Outlined.Palette, tr("تم و ظاهر", "Theme and appearance")) {
                                showMenu = false
                                nav.go(KavehScreen.APPEARANCE)
                            }
                            HomeMenuItem(Icons.Outlined.Settings, tr("تنظیمات", "Settings")) {
                                showMenu = false
                                nav.go(KavehScreen.SETTINGS)
                            }
                            HomeMenuItem(Icons.Outlined.SupportAgent, tr("پشتیبانی", "Support")) {
                                showMenu = false
                                openSupport()
                            }
                            if (tor.unlocked) {
                                HomeMenuItem(Icons.Outlined.Shield, tr("فضای تور", "Tor space")) {
                                    showMenu = false
                                    nav.go(KavehScreen.TOR_SPACE)
                                }
                            }
                            if (tabs.tabs.isNotEmpty()) {
                                HomeMenuItem(Icons.Outlined.Delete, tr("بستن همهٔ تب‌ها", "Close all tabs"), tint = p.danger) {
                                    showMenu = false
                                    tabs.closeAll()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(p.glassStrong)
            .border(1.dp, p.border, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = p.textMuted,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun HomeBottomBar(
    tabCount: Int,
    onMenu: () -> Unit,
    onTabs: () -> Unit,
    onNewTab: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val ink = p.text
    // Solid chrome bar so the home/menu icons stay readable over the photo or scene backdrop.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(p.glassStrong),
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
                .navigationBarsPadding()
                .height(46.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // RTL order mirrors Chrome's physical bar: home (right), +, tab pill, menu (left).
        BottomSlot(onClick = onHome) {
            BarIcon(painterResource(R.drawable.ic_kv_home), tr("خانه", "Home"), ink)
        }
        BottomSlot(onClick = onNewTab) {
            BarIcon(painterResource(R.drawable.ic_kv_plus), tr("تب جدید", "New tab"), ink)
        }
        BottomSlot(onClick = onTabs) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.6.dp, ink, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = JalaliDate.toPersianDigits(tabCount.toString()),
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        BottomSlot(onClick = onMenu) {
            BarIcon(painterResource(R.drawable.ic_kv_menu), tr("منو", "Menu"), ink)
        }
        }
    }
}

@Composable
private fun RowScope.BottomSlot(onClick: () -> Unit, content: @Composable () -> Unit) {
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
private fun BarIcon(painter: Painter, description: String, tint: Color) {
    Icon(
        painter = painter,
        contentDescription = description,
        tint = tint,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
private fun HomeMenuItem(
    icon: ImageVector,
    title: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: p.accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = tint ?: p.text,
        )
    }
}
