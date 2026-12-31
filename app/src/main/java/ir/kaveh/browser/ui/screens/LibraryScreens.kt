package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.clickable
import android.app.DownloadManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import ir.kaveh.browser.data.DownloadItem
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.i18n.tr
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
                title = tr("بوکمارک‌ها", "Bookmarks"),
                subtitle = tr("${store.bookmarks.size} مورد", "${store.bookmarks.size} items"),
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
                        title = tr("هنوز بوکمارکی ندارید", "No bookmarks yet"),
                        subtitle = tr("از منوی مرورگر، صفحهٔ مورد علاقه را ذخیره کنید.", "From the browser menu, save the page you like."),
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
                title = tr("تاریخچه", "History"),
                subtitle = tr("${store.history.size} بازدید", "${store.history.size} visits"),
                onBack = { nav.back() },
                trailing = {
                    if (store.history.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = tr("پاک‌کردن تاریخچه", "Clear history"),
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
                        text = tr("ذخیرهٔ تاریخچه خاموش است؛ موارد جدید ثبت نمی‌شوند.", "History saving is off; new visits are not recorded."),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (store.history.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = tr("تاریخچه خالی است", "History is empty"),
                        subtitle = tr("صفحه‌هایی که باز می‌کنید اینجا نشان داده می‌شوند.", "Pages you open appear here."),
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
    val context = LocalContext.current

    var filter by remember { mutableStateOf("all") }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    val playerRef = remember { arrayOfNulls<MediaPlayer>(1) }
    val progress = remember { mutableStateMapOf<Long, Long>() }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun stopPlayer() {
        runCatching { playerRef[0]?.release() }
        playerRef[0] = null
        playingId = null
        isPlaying = false
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { playerRef[0]?.release() } }
    }

    fun togglePlay(item: DownloadItem) {
        val current = playerRef[0]
        if (current != null && playingId == item.id) {
            runCatching {
                if (current.isPlaying) current.pause() else current.start()
                isPlaying = current.isPlaying
            }
            return
        }
        stopPlayer()
        if (item.localPath.isBlank()) {
            toast(tr("فایل هنوز آمادهٔ پخش نیست", "The file is not ready to play yet"))
            return
        }
        runCatching {
            val created = MediaPlayer()
            created.setDataSource(item.localPath)
            created.prepare()
            created.setOnCompletionListener {
                runCatching { it.release() }
                if (playerRef[0] === it) {
                    playerRef[0] = null
                    playingId = null
                    isPlaying = false
                }
            }
            created.start()
            playerRef[0] = created
            playingId = item.id
            isPlaying = true
        }.onFailure {
            toast(tr("پخش این فایل ممکن نشد", "Could not play this file"))
        }
    }

    // Asks Android's DownloadManager for progress and the final on-device path so every
    // download row can show its size, state and action buttons without leaving the page.
    LaunchedEffect(store.downloads.size) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        while (true) {
            val pending = store.downloads.filter {
                it.localPath.isBlank() && it.status != DownloadItem.STATUS_FAILED
            }
            if (dm == null || pending.isEmpty()) break
            var runningAny = false
            for (item in pending) {
                val query = runCatching { dm.query(DownloadManager.Query().setFilterById(item.id)) }.getOrNull()
                val cursor = query ?: continue
                cursor.use { c ->
                    if (c.moveToFirst()) {
                        val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val soFar = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val percent = if (total > 0) (soFar * 100 / total).coerceIn(0, 100) else 0L
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                val localUri = c.getString(
                                    c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI),
                                ).orEmpty()
                                val mime = c.getString(
                                    c.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE),
                                ).orEmpty()
                                val path = runCatching { Uri.parse(localUri).path }.getOrNull().orEmpty()
                                store.completeDownload(
                                    item.id,
                                    path,
                                    if (total > 0) total else soFar,
                                    mime,
                                )
                                progress.remove(item.id)
                            }
                            DownloadManager.STATUS_FAILED -> {
                                store.failDownload(item.id)
                                progress.remove(item.id)
                            }
                            else -> {
                                progress[item.id] = percent
                                runningAny = true
                            }
                        }
                    }
                }
            }
            if (!runningAny) break
            delay(900)
        }
    }

    private fun localUri(item: DownloadItem): Uri? {
        if (item.localPath.isBlank()) return null
        return runCatching {
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                java.io.File(item.localPath),
            )
        }.getOrNull()
    }

    fun openFile(item: DownloadItem) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val uri = if (item.id < 0) localUri(item) else runCatching { dm?.getUriForDownloadedFile(item.id) }.getOrNull()
            ?: localUri(item)
        if (uri == null) {
            toast(tr("فایل روی دستگاه پیدا نشد", "The file was not found on this device"))
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            toast(tr("برنامه‌ای برای باز کردن این فایل پیدا نشد", "No app can open this file"))
        }
    }

    fun shareFile(item: DownloadItem) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val uri = if (item.id < 0) localUri(item) else runCatching { dm?.getUriForDownloadedFile(item.id) }.getOrNull()
            ?: localUri(item)
        if (uri == null) {
            toast(tr("فایل روی دستگاه پیدا نشد", "The file was not found on this device"))
            return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.fileName)
            clipData = ClipData.newUri(context.contentResolver, item.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, tr("اشتراک‌گذاری فایل", "Share file")))
        }.onFailure {
            toast(tr("اشتراک‌گذاری ممکن نشد", "Sharing failed"))
        }
    }

    val all = store.downloads.toList()
    val visible = if (filter == "all") all else all.filter { downloadCategory(it) == filter }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("دانلودها", "Downloads"),
                subtitle = tr("${all.size} فایل", "${all.size} files"),
                onBack = { nav.back() },
                trailing = {
                    if (all.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = tr("پاک‌کردن فهرست", "Clear list"),
                            onClick = {
                                stopPlayer()
                                store.clearDownloads()
                            },
                        )
                    }
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    "all" to tr("همه", "All"),
                    "audio" to tr("صدا", "Audio"),
                    "video" to tr("ویدیو", "Video"),
                    "image" to tr("تصویر", "Images"),
                    "doc" to tr("سند", "Docs"),
                    "archive" to tr("آرشیو", "Archives"),
                    "other" to tr("دیگر", "Other"),
                )
                filters.forEach { (key, label) ->
                    val count = if (key == "all") all.size else all.count { downloadCategory(it) == key }
                    OptionChip(
                        text = "$label $count",
                        selected = filter == key,
                        onClick = { filter = key },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(8.dp))
                if (visible.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Download,
                        title = tr("دانلودی ثبت نشده", "No downloads yet"),
                        subtitle = tr(
                            "هر فایلی که از مرورگر دانلود کنید همین‌جا با اندازه، وضعیت و دکمه‌های باز کردن، پخش و اشتراک نمایش داده می‌شود.",
                            "Every file you download appears here with its size, status and open, play and share buttons.",
                        ),
                    )
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        visible.forEach { item ->
                            val category = downloadCategory(item)
                            val sizeText = formatDownloadSize(item.sizeBytes)
                            val statusText = when {
                                item.status == DownloadItem.STATUS_FAILED -> tr("ناموفق", "Failed")
                                item.localPath.isBlank() -> {
                                    val pct = progress[item.id] ?: 0L
                                    if (pct > 0) tr("در حال دانلود… $pct٪", "Downloading… $pct%")
                                    else tr("در حال دانلود…", "Downloading…")
                                }
                                else -> tr("تکمیل‌شده", "Completed")
                            }
                            val meta = buildList {
                                UrlUtils.hostOf(item.url)?.let { add(it) }
                                if (sizeText.isNotBlank()) add(sizeText)
                                add(statusText)
                                add(JalaliDate.formatDateTime(item.startedAt))
                            }.joinToString(" • ")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(p.accent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = downloadIcon(category),
                                            contentDescription = null,
                                            tint = if (item.status == DownloadItem.STATUS_FAILED) p.danger else p.accent,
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.status == DownloadItem.STATUS_FAILED) p.danger else p.textMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (item.localPath.isBlank() && item.status != DownloadItem.STATUS_FAILED) {
                                    val pct = (progress[item.id] ?: 0L).toFloat() / 100f
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.border),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct.coerceIn(0f, 1f))
                                                .height(4.dp)
                                                .background(p.accent),
                                        )
                                    }
                                }
                                if (item.localPath.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (category == "audio" || category == "video") {
                                            DownloadAction(
                                                icon = if (playingId == item.id && isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                                label = if (playingId == item.id && isPlaying) tr("توقف", "Pause") else tr("پخش", "Play"),
                                                tint = p.accent,
                                                onClick = { togglePlay(item) },
                                            )
                                        }
                                        DownloadAction(
                                            icon = Icons.Outlined.OpenInNew,
                                            label = tr("باز کردن", "Open"),
                                            onClick = { openFile(item) },
                                        )
                                        DownloadAction(
                                            icon = Icons.Outlined.Share,
                                            label = tr("اشتراک", "Share"),
                                            onClick = { shareFile(item) },
                                        )
                                        DownloadAction(
                                            icon = Icons.Outlined.Delete,
                                            label = tr("حذف", "Delete"),
                                            tint = p.danger,
                                            onClick = {
                                                if (playingId == item.id) stopPlayer()
                                                runCatching {
                                                    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                                                    dm?.remove(item.id)
                                                }
                                                store.removeDownload(item.id)
                                            },
                                        )
                                    }
                                }
                            }
                            if (item !== visible.last()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(1.dp)
                                        .background(p.border),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (all.isNotEmpty()) {
                    InfoNote(
                        text = tr(
                            "دانلودها با مدیر دانلود اندروید ذخیره می‌شوند. آهنگ‌ها و ویدیوها را همین‌جا پخش کنید.",
                            "Downloads are saved by Android's download manager. Play songs and videos right here.",
                        ),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Category used by the download filters and the row icon. */
private fun downloadCategory(item: DownloadItem): String {
    val mime = item.mimeType.lowercase()
    val ext = item.fileName.lowercase().substringAfterLast('.', "")
    return when {
        mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "aac", "ogg", "wav", "flac", "opus") -> "audio"
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp") -> "video"
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") -> "image"
        ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "epub") -> "doc"
        ext in setOf("zip", "rar", "7z", "tar", "gz", "apk") -> "archive"
        else -> "other"
    }
}

private fun downloadIcon(category: String): ImageVector = when (category) {
    "audio" -> Icons.Outlined.MusicNote
    "video" -> Icons.Outlined.Movie
    "image" -> Icons.Outlined.Image
    "doc" -> Icons.Outlined.Description
    "archive" -> Icons.Outlined.FolderZip
    else -> Icons.Outlined.InsertDriveFile
}

private fun formatDownloadSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes / 1024.0
    return when {
        kb < 1024 -> String.format(java.util.Locale.US, "%.0f KB", kb)
        kb < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", kb / 1024)
        else -> String.format(java.util.Locale.US, "%.2f GB", kb / 1024 / 1024)
    }
}

@Composable
private fun DownloadAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint ?: p.textMuted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint ?: p.textMuted,
        )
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
                title = tr("فهرست خواندن", "Reading list"),
                subtitle = tr("${store.readingList.size} مورد برای خواندن بعدی", "${store.readingList.size} items to read later"),
                onBack = { nav.back() },
                trailing = {
                    if (store.readingList.isNotEmpty()) {
                        IconCircleButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = tr("پاک‌کردن فهرست خواندن", "Clear reading list"),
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
                    text = tr("پیوندهایی که برای خواندن بعدی نگه داشته‌اید اینجا می‌مانند؛ ", "Links you save for later reading stay here; ") +
                        tr("برای هر پیوند در صفحه نگه دارید و «افزودن به فهرست خواندن» را بزنید.", "Long-press any link on a page and tap “Add to reading list”."),
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                )
                if (store.readingList.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.MenuBook,
                        title = tr("فهرست خواندن خالی است", "Reading list is empty"),
                        subtitle = tr("روی هر پیوند در صفحه نگه دارید و «افزودن به فهرست خواندن» را بزنید.", "Long-press any link on a page and tap “Add to reading list”."),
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
            contentDescription = tr("حذف", "Delete"),
            size = 34.dp,
            tint = p.textMuted,
            onClick = onDelete,
        )
    }
}
