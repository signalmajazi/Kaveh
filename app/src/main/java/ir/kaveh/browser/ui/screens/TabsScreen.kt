package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.EmptyState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.IconCircleButton
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun TabsScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "تب‌ها",
                subtitle = "${tabs.tabs.size} تب باز",
                onBack = { nav.back() },
                trailing = {
                    IconCircleButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "تب جدید",
                        filled = true,
                        onClick = {
                            tabs.newTab()
                            nav.replace(KavehScreen.BROWSER)
                        },
                    )
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillButton(
                    text = "تب جدید",
                    icon = Icons.Outlined.Add,
                    onClick = {
                        tabs.newTab()
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
                PillButton(
                    text = "تب ناشناس",
                    icon = Icons.Outlined.Lock,
                    filled = false,
                    onClick = {
                        tabs.newTab(null, isPrivate = true)
                        nav.replace(KavehScreen.BROWSER)
                    },
                )
                PillButton(
                    text = "بستن همه",
                    icon = Icons.Outlined.Delete,
                    filled = false,
                    enabled = tabs.tabs.isNotEmpty(),
                    onClick = { tabs.closeAll() },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                InfoNote(
                    text = "حالت ناشناس: صفحه در فهرست تب‌های عادی نشان داده نمی‌شود و " +
                        "تاریخچه‌اش ذخیره نمی‌شود. در WebView اندروید، کوکی‌ها بین همهٔ تب‌ها " +
                        "مشترک‌اند؛ با بستن تب ناشناس، کوکی‌های نشست پاک می‌شوند.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                )

                if (tabs.tabs.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Tab,
                        title = "تبی باز نیست",
                        subtitle = "یک تب جدید یا ناشناس باز کنید.",
                    )
                } else {
                    tabs.tabs.toList().chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { tab ->
                                TabCard(
                                    tab = tab,
                                    active = tab.id == tabs.activeTabId,
                                    modifier = Modifier.weight(1f),
                                    onOpen = {
                                        tabs.selectTab(tab.id)
                                        nav.replace(KavehScreen.BROWSER)
                                    },
                                    onClose = { tabs.closeTab(tab.id) },
                                )
                            }
                            repeat(2 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun TabCard(
    tab: BrowserTab,
    active: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(20.dp)
    Box(modifier = modifier.clip(shape)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            radius = 20.dp,
            contentPadding = PaddingValues(12.dp),
            onClick = onOpen,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        tab.isPrivate -> Icons.Outlined.Lock
                        tab.isTorSpace -> Icons.Outlined.Shield
                        else -> Icons.Outlined.Language
                    },
                    contentDescription = null,
                    tint = if (active) p.accent else p.textMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        tab.isTorSpace && tab.isPrivate -> "تور • ناشناس"
                        tab.isTorSpace -> "تور"
                        tab.isPrivate -> "ناشناس"
                        active -> "فعال"
                        else -> "تب"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.glass)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "بستن تب",
                        tint = p.textMuted,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = tab.title.ifBlank { UrlUtils.hostOf(tab.url) ?: "صفحهٔ جدید" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = UrlUtils.hostOf(tab.url) ?: tab.url.ifBlank { "—" },
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}
