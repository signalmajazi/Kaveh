package ir.kaveh.browser.ui.screens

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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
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
import ir.kaveh.browser.util.JalaliDate

@Composable
fun BookmarksScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "بوکمارک‌ها",
                subtitle = "${store.bookmarks.size} مورد",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                if (store.bookmarks.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Star,
                        title = "هنوز بوکمارکی ندارید",
                        subtitle = "از منوی مرورگر، صفحهٔ مورد علاقه را ذخیره کنید.",
                    )
                } else {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        store.bookmarks.toList().forEach { item ->
                            LibraryRow(
                                icon = Icons.Outlined.Star,
                                title = item.title.ifBlank { item.url },
                                subtitle = UrlUtils.hostOf(item.url) ?: item.url,
                                onClick = {
                                    tabs.newTab(item.url)
                                    nav.go(KavehScreen.BROWSER)
                                },
                                onDelete = { store.removeBookmark(item.url) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun HistoryScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "تاریخچه",
                subtitle = "${store.history.size} بازدید",
                onBack = { nav.back() },
                trailing = {
                    if (store.history.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = "پاک‌کردن تاریخچه",
                            onClick = { store.clearHistory() },
                        )
                    }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                if (!store.saveHistory) {
                    InfoNote(
                        text = "ذخیرهٔ تاریخچه خاموش است؛ موارد جدید ثبت نمی‌شوند.",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (store.history.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = "تاریخچه خالی است",
                        subtitle = "صفحه‌هایی که باز می‌کنید اینجا نشان داده می‌شوند.",
                    )
                } else {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        store.history.take(200).toList().forEach { item ->
                            LibraryRow(
                                icon = Icons.Outlined.History,
                                title = item.title.ifBlank { item.url },
                                subtitle = "${UrlUtils.hostOf(item.url) ?: item.url} — ${JalaliDate.formatDateTime(item.visitedAt)}",
                                onClick = {
                                    tabs.newTab(item.url)
                                    nav.go(KavehScreen.BROWSER)
                                },
                                onDelete = { store.removeHistory(item.url) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun DownloadsScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val store = App.store

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "دانلودها",
                subtitle = "${store.downloads.size} فایل",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                InfoNote(
                    text = "دانلودها با مدیر دانلود اندروید انجام می‌شوند و در پوشهٔ دانلودِ فضای اختصاصی " +
                        "کاوه ذخیره می‌شوند. در فضای تور، دانلود غیرفعال است.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                if (store.downloads.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Download,
                        title = "دانلودی ثبت نشده",
                        subtitle = "فایل‌های دانلودشده از مرورگر اینجا فهرست می‌شوند.",
                    )
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        store.downloads.toList().forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = null,
                                        tint = p.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = p.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${UrlUtils.hostOf(item.url) ?: ""} — ${JalaliDate.formatDateTime(item.startedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "پاک‌کردن فهرست",
                        filled = false,
                        icon = Icons.Outlined.Delete,
                        onClick = { store.clearDownloads() },
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun ReadingListScreen(nav: NavState, tabs: TabManager) {
    val store = App.store

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "فهرست خواندن",
                subtitle = "${store.readingList.size} مورد برای خواندن بعدی",
                onBack = { nav.back() },
                trailing = {
                    if (store.readingList.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = "پاک‌کردن فهرست خواندن",
                            onClick = { store.clearReadingList() },
                        )
                    }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                InfoNote(
                    text = "پیوندهایی که برای خواندن بعدی نگه داشته‌اید اینجا می‌مانند؛ " +
                        "برای هر پیوند در صفحه نگه دارید و «افزودن به فهرست خواندن» را بزنید.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                if (store.readingList.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.MenuBook,
                        title = "فهرست خواندن خالی است",
                        subtitle = "روی هر پیوند در صفحه نگه دارید و «افزودن به فهرست خواندن» را بزنید.",
                    )
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        store.readingList.toList().forEach { item ->
                            LibraryRow(
                                icon = Icons.Outlined.MenuBook,
                                title = item.title.ifBlank { item.url },
                                subtitle = "${UrlUtils.hostOf(item.url) ?: item.url} — ${JalaliDate.formatDateTime(item.addedAt)}",
                                onClick = {
                                    tabs.newTab(item.url)
                                    nav.go(KavehScreen.BROWSER)
                                },
                                onDelete = { store.removeReadingItem(item.url) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LibraryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = p.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        IconCircleButton(
            icon = Icons.Outlined.Delete,
            contentDescription = "حذف",
            size = 34.dp,
            tint = p.textMuted,
            onClick = onDelete,
        )
    }
}
