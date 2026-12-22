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
import androidx.compose.material.icons.outlined.Palette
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
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.theme.ChromeLightPalette
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.util.Support

/**
 * Chrome-like home screen: a clean light grey-blue start page with the rounded omnibox,
 * most-visited shortcuts, a Discover-like card, continue-browsing, and Chrome's bottom bar
 * (menu, tab-count pill, new tab, home). The overflow menu holds bookmarks, history,
 * downloads, appearance, settings and support so the page itself stays uncluttered.
 */
@Composable
fun HomeScreen(nav: NavState, tabs: TabManager) {
    val context = LocalContext.current
    val tor = App.tor
    val dateText = remember { JalaliDate.formatNow() }
    var showMenu by remember { mutableStateOf(false) }

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                "برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun openNewTab(isPrivate: Boolean) {
        tabs.capturePreview()
        tabs.newTab(null, isPrivate = isPrivate)
        nav.go(KavehScreen.BROWSER)
    }

    CompositionLocalProvider(LocalKavehPalette provides ChromeLightPalette) {
        val p = LocalKavehPalette.current
        BackHandler(enabled = showMenu) { showMenu = false }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NtpBackground),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                ChromeStartPage(
                    nav = nav,
                    onOpenUrl = { url ->
                        tabs.newTab(url)
                        nav.go(KavehScreen.BROWSER)
                    },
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
                                HeaderIcon(Icons.Outlined.Shield, "فضای تور") {
                                    nav.go(KavehScreen.TOR_SPACE)
                                }
                                Spacer(Modifier.width(2.dp))
                            }
                            HeaderIcon(Icons.Outlined.SupportAgent, "پشتیبانی") { openSupport() }
                            HeaderIcon(Icons.Outlined.Settings, "تنظیمات") {
                                nav.go(KavehScreen.SETTINGS)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF5F6368),
                            )
                            Spacer(Modifier.width(10.dp))
                            // Green avatar like Chrome's profile chip at the top-left.
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F6B50)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "ک",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    },
                )

                HomeBottomBar(
                    tabCount = tabs.tabs.size,
                    onMenu = { showMenu = true },
                    onTabs = {
                        tabs.capturePreview()
                        nav.go(KavehScreen.TABS)
                    },
                    onNewTab = { openNewTab(isPrivate = false) },
                    onHome = { },
                    modifier = Modifier.navigationBarsPadding(),
                )
            }

            if (showMenu) {
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF202124).copy(alpha = 0.32f))
                        .clickable(interactionSource = interaction, indication = null) { showMenu = false },
                ) {
                    GlassCard(
                        strong = true,
                        radius = 26.dp,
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
                            HomeMenuItem(Icons.Outlined.Add, "تب جدید") {
                                showMenu = false
                                openNewTab(isPrivate = false)
                            }
                            HomeMenuItem(Icons.Outlined.Lock, "تب ناشناس") {
                                showMenu = false
                                openNewTab(isPrivate = true)
                            }
                            HomeMenuItem(Icons.Outlined.Star, "بوکمارک‌ها") {
                                showMenu = false
                                nav.go(KavehScreen.BOOKMARKS)
                            }
                            HomeMenuItem(Icons.Outlined.History, "تاریخچه") {
                                showMenu = false
                                nav.go(KavehScreen.HISTORY)
                            }
                            HomeMenuItem(Icons.Outlined.Download, "دانلودها") {
                                showMenu = false
                                nav.go(KavehScreen.DOWNLOADS)
                            }
                            HomeMenuItem(Icons.Outlined.Palette, "تم و ظاهر") {
                                showMenu = false
                                nav.go(KavehScreen.APPEARANCE)
                            }
                            HomeMenuItem(Icons.Outlined.Settings, "تنظیمات") {
                                showMenu = false
                                nav.go(KavehScreen.SETTINGS)
                            }
                            HomeMenuItem(Icons.Outlined.SupportAgent, "پشتیبانی") {
                                showMenu = false
                                openSupport()
                            }
                            if (tor.unlocked) {
                                HomeMenuItem(Icons.Outlined.Shield, "فضای تور") {
                                    showMenu = false
                                    nav.go(KavehScreen.TOR_SPACE)
                                }
                            }
                            if (tabs.tabs.isNotEmpty()) {
                                HomeMenuItem(Icons.Outlined.Delete, "بستن همهٔ تب‌ها", tint = p.danger) {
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
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color(0xFF3C4043),
            modifier = Modifier.size(22.dp),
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
    val ink = Color(0xFF1F1F1F)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // RTL order mirrors Chrome's physical bar: home (right), +, tab pill, menu (left).
        BottomSlot(onClick = onHome) {
            BarIcon(painterResource(R.drawable.ic_kv_home), "خانه", ink)
        }
        BottomSlot(onClick = onNewTab) {
            BarIcon(painterResource(R.drawable.ic_kv_plus), "تب جدید", ink)
        }
        BottomSlot(onClick = onTabs) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(2.dp, ink, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = JalaliDate.toPersianDigits(tabCount.toString()),
                    color = ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        BottomSlot(onClick = onMenu) {
            BarIcon(painterResource(R.drawable.ic_kv_menu), "منو", ink)
        }
    }
}

@Composable
private fun RowScope.BottomSlot(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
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
        modifier = Modifier.size(26.dp),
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
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: p.accent,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tint ?: p.text,
        )
    }
}
