package ir.kaveh.browser.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.LinkTarget
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

/** Page title/description shown inline when the user asks for a link preview. */
data class LinkPreview(
    val title: String,
    val description: String,
    val host: String,
)

/**
 * Fetches a small HTML preview (title + meta description) for a link without JavaScript.
 */
object LinkPreviewFetcher {

    fun fetch(url: String, onResult: (LinkPreview?, String?) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        fun deliver(preview: LinkPreview?, error: String?) {
            main.post { onResult(preview, error) }
        }
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            deliver(null, tr("پیش‌نمایش فقط برای نشانی‌های وب در دسترس است.", "Preview is available only for web addresses."))
            return
        }
        Thread {
            var connection: HttpURLConnection? = null
            try {
                val parsed = URL(url)
                val host = parsed.host.orEmpty()
                connection = (if (ir.kaveh.browser.browser.ProxyController.javaProxy() != null) parsed.openConnection(ir.kaveh.browser.browser.ProxyController.javaProxy()) else parsed.openConnection() as HttpURLConnection).let { it as HttpURLConnection }.apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("Accept", "text/html,application/xhtml+xml")
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                            "Kaveh/0.6 Mobile Safari/537.36",
                    )
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    deliver(null, tr("پیش‌نمایش در دسترس نیست (کد $code).", "Preview is not available (code $code)."))
                    return@Thread
                }
                val type = connection.contentType.orEmpty()
                if (type.isNotBlank() && !type.contains("html", ignoreCase = true)) {
                    deliver(LinkPreview(host, tr("این نشانی یک فایل یا صفحهٔ وب معمولی نیست.", "This address is not a regular file or web page."), host), null)
                    return@Thread
                }
                val html = connection.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(8192)
                    val out = StringBuilder()
                    var total = 0
                    while (total < 96_000) {
                        val n = reader.read(buffer)
                        if (n <= 0) break
                        out.append(buffer, 0, n)
                        total += n
                    }
                    out.toString()
                }
                val title = extractTitle(html).ifBlank { host }
                val description = extractDescription(html)
                deliver(LinkPreview(title, description, host), null)
            } catch (t: Throwable) {
                deliver(null, tr("پیش‌نمایش صفحه دریافت نشد.", "Could not load the page preview."))
            } finally {
                runCatching { connection?.disconnect() }
            }
        }.start()
    }

    private fun extractTitle(html: String): String {
        val m = Pattern.compile(
            "<title[^>]*>(.*?)</title>",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL,
        ).matcher(html)
        if (!m.find()) return ""
        return cleanHtml(m.group(1).orEmpty())
    }

    private fun extractDescription(html: String): String {
        val patterns = listOf(
            "<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']*)[\"']",
            "<meta[^>]+content=[\"']([^\"']*)[\"'][^>]+name=[\"']description[\"']",
            "<meta[^>]+property=[\"']og:description[\"'][^>]+content=[\"']([^\"']*)[\"']",
            "<meta[^>]+content=[\"']([^\"']*)[\"'][^>]+property=[\"']og:description[\"']",
        )
        for (p in patterns) {
            val m = Pattern.compile(p, Pattern.CASE_INSENSITIVE or Pattern.DOTALL).matcher(html)
            if (m.find()) {
                val text = cleanHtml(m.group(1).orEmpty())
                if (text.isNotBlank()) return text
            }
        }
        return ""
    }

    private val tagRegex = Regex("<[^>]+>")
    private val spaceRegex = Regex("\\s+")

    private fun cleanHtml(raw: String): String = raw
        .replace(tagRegex, " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(spaceRegex, " ")
        .trim()
        .take(240)
}

private data class LinkAction(
    val icon: Int,
    val label: String,
    val tint: Color? = null,
    val onClick: () -> Unit,
)

/**
 * Kaveh's own link action menu. It replaces Chrome's long list with a compact, colorful grid of
 * tiles that is faster to scan: browser tabs and groups, privacy, clipboard, download, reading
 * list, bookmark, share, page preview and image actions.
 */
@Composable
fun LinkMenuSheet(
    activity: Activity,
    nav: NavState,
    tabs: TabManager,
    target: LinkTarget,
    onDismiss: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val url = target.url.trim()
    val host = remember(url) {
        UrlUtils.hostOf(url).orEmpty().ifBlank {
            runCatching { java.net.URI(url).host }.getOrNull().orEmpty()
        }
    }
    val imageUrl = target.imageUrl?.takeIf { it.isNotBlank() }
    val title = target.text.trim().ifBlank { host.ifBlank { url } }

    var preview by remember(target) { mutableStateOf<LinkPreview?>(null) }
    var previewLoading by remember(target) { mutableStateOf(false) }
    var previewError by remember(target) { mutableStateOf<String?>(null) }
    var qrUrl by remember(target) { mutableStateOf<String?>(null) }

    BackHandler { onDismiss() }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun copy(label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val ok = runCatching {
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        }.isSuccess && clipboard != null
        toast(if (ok) tr("$label کپی شد.", "$label copied.") else tr("کپی ممکن نشد.", "Copy failed."))
    }

    fun share(value: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, value)
        }
        runCatching { activity.startActivity(Intent.createChooser(send, tr("اشتراک‌گذاری پیوند", "Share link"))) }
    }

    fun openExternally() {
        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
            .onFailure { toast(tr("برنامه‌ای برای باز کردن این نشانی پیدا نشد.", "No app found to open this address.")) }
    }

    fun goBrowser() {
        if (nav.current != KavehScreen.BROWSER) nav.go(KavehScreen.BROWSER)
    }

    val inPrivate = tabs.activeTab?.isPrivate == true
    val bookmarked = !inPrivate && url.isNotBlank() && store.isBookmarked(url)
    val inReadingList = !inPrivate && url.isNotBlank() && store.isInReadingList(url)

    fun openPreview() {
        if (previewLoading) return
        if (imageUrl != null && url == imageUrl) {
            previewError = tr("این نشانی به یک تصویر اشاره می‌کند؛ برای دیدنش آن را باز کنید.", "This address points to an image; open it to view it.")
            return
        }
        previewLoading = true
        previewError = null
        preview = null
        LinkPreviewFetcher.fetch(url) { result, error ->
            previewLoading = false
            if (result != null) {
                preview = result
            } else {
                previewError = error ?: tr("پیش‌نمایش صفحه دریافت نشد.", "Could not load the page preview.")
            }
        }
    }

    val actions = mutableListOf<LinkAction>()

    actions += LinkAction(R.drawable.ic_kv_open_new, tr("باز کردن در زبانهٔ جدید", "Open in new tab")) {
        onDismiss()
        tabs.dismissLinkMenu()
        // مثل کروم، باز کردن پیوند در زبانهٔ جدید از داخل گروه، تب را در همان گروه می‌سازد.
        val owner = tabs.activeTab
        if (owner?.isPrivate == true) {
            tabs.newTab(url, isPrivate = true)
        } else {
            tabs.newTab(url, groupId = owner?.groupId)
        }
        goBrowser()
    }
    actions += LinkAction(R.drawable.ic_kv_incognito, tr("باز کردن در زبانهٔ ناشناس", "Open in private tab")) {
        onDismiss()
        tabs.dismissLinkMenu()
        tabs.newTab(url, isPrivate = true)
        goBrowser()
    }
    actions += LinkAction(R.drawable.ic_kv_group, tr("باز کردن در گروه جدید", "Open in new group")) {
        onDismiss()
        tabs.dismissLinkMenu()
        tabs.openLinkInNewGroup(url)
        goBrowser()
    }
    actions += LinkAction(R.drawable.ic_kv_child, tr("باز کردن در زبانهٔ تودرتو", "Open in nested tab")) {
        onDismiss()
        tabs.dismissLinkMenu()
        tabs.openChildTab(url, tabs.activeTabId)
        goBrowser()
    }
    if (store.linkMenuOpenInBackground) {
        actions += LinkAction(R.drawable.ic_kv_window, tr("باز کردن در پس‌زمینه", "Open in background")) {
            onDismiss()
            tabs.dismissLinkMenu()
            tabs.openLinkInBackground(url)
            toast(tr("در پس‌زمینه باز شد.", "Opened in background."))
        }
    }
    if (store.linkMenuPreview && !inPrivate) {
        actions += LinkAction(R.drawable.ic_kv_eye, tr("پیش‌نمایش صفحه", "Page preview")) { openPreview() }
    }
    actions += LinkAction(R.drawable.ic_kv_copy, tr("کپی نشانی پیوند", "Copy link address")) {
        onDismiss()
        tabs.dismissLinkMenu()
        copy(tr("نشانی پیوند", "Link address"), url)
    }
    if (target.text.isNotBlank()) {
        actions += LinkAction(R.drawable.ic_kv_copy_text, tr("کپی نوشتار پیوند", "Copy link text")) {
            onDismiss()
            tabs.dismissLinkMenu()
            copy(tr("نوشتار پیوند", "Link text"), target.text)
        }
    }
    if (!inPrivate) {
        actions += LinkAction(R.drawable.ic_kv_download, tr("دانلود پیوند", "Download link")) {
            onDismiss()
            tabs.dismissLinkMenu()
            tabs.downloadUrl(url)
        }
        actions += LinkAction(
            icon = R.drawable.ic_kv_reading,
            label = if (inReadingList) tr("حذف از فهرست خواندن", "Remove from reading list") else tr("افزودن به فهرست خواندن", "Add to reading list"),
        ) {
            onDismiss()
            tabs.dismissLinkMenu()
            if (inReadingList) {
                store.removeReadingItem(url)
                toast(tr("از فهرست خواندن حذف شد.", "Removed from reading list."))
            } else {
                store.addReadingItem(title, url)
                toast(tr("به فهرست خواندن اضافه شد.", "Added to reading list."))
            }
        }
        actions += LinkAction(
            icon = R.drawable.ic_kv_bookmark,
            label = if (bookmarked) tr("حذف از بوکمارک‌ها", "Remove bookmark") else tr("افزودن به بوکمارک‌ها", "Add bookmark"),
        ) {
            onDismiss()
            tabs.dismissLinkMenu()
            if (bookmarked) {
                store.removeBookmark(url)
                toast(tr("از بوکمارک‌ها حذف شد.", "Removed from bookmarks."))
            } else {
                store.addBookmark(title, url)
                toast(tr("به بوکمارک‌ها اضافه شد.", "Added to bookmarks."))
            }
        }
    }
    actions += LinkAction(R.drawable.ic_kv_share, tr("اشتراک‌گذاری پیوند", "Share link")) {
        onDismiss()
        tabs.dismissLinkMenu()
        share(url)
    }
    actions += LinkAction(R.drawable.ic_kv_grid, tr("ساخت QR", "QR code")) {
        qrUrl = url
    }
    actions += LinkAction(R.drawable.ic_kv_external, tr("باز کردن با برنامهٔ دیگر", "Open with another app")) {
        onDismiss()
        tabs.dismissLinkMenu()
        openExternally()
    }

    val imageActions = mutableListOf<LinkAction>()
    if (store.linkMenuImageActions && imageUrl != null && imageUrl != url) {
        if (!inPrivate) {
            imageActions += LinkAction(R.drawable.ic_kv_download, tr("ذخیرهٔ تصویر", "Save image")) {
                onDismiss()
                tabs.dismissLinkMenu()
                tabs.downloadUrl(imageUrl, mimetype = null)
            }
        }
        imageActions += LinkAction(R.drawable.ic_kv_copy, tr("کپی نشانی تصویر", "Copy image address")) {
            onDismiss()
            tabs.dismissLinkMenu()
            copy(tr("نشانی تصویر", "Image address"), imageUrl)
        }
        imageActions += LinkAction(R.drawable.ic_kv_open_new, tr("باز کردن تصویر", "Open image")) {
            onDismiss()
            tabs.dismissLinkMenu()
            if (inPrivate) tabs.newTab(imageUrl, isPrivate = true) else tabs.newTab(imageUrl)
            goBrowser()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1F1C).copy(alpha = 0.42f))
            .clickable(interactionSource = interaction, indication = null) { onDismiss() },
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(p.glassStrong)
                .border(1.dp, p.border, RoundedCornerShape(26.dp))
                .clickable(interactionSource = interaction, indication = null) {}
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .size(width = 34.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.border),
            )

            // -------------------------------------------------------- link header card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.glass)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (host.ifBlank { "ک" }).firstOrNull()?.uppercase() ?: "ک",
                        color = p.accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preview?.title?.takeIf { it.isNotBlank() } ?: title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = host.ifBlank { url },
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // -------------------------------------------------------- inline preview
            if (previewLoading || preview != null || previewError != null) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(p.accent.copy(alpha = 0.08f))
                        .border(1.dp, p.accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    when {
                        previewLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = p.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("در حال گرفتن پیش‌نمایش صفحه…", "Fetching page preview…"),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                            )
                        }
                        preview != null -> {
                            val pv = preview!!
                            Text(
                                text = pv.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (pv.description.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = pv.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallActionButton(text = tr("باز کردن", "Open")) {
                                    onDismiss()
                                    tabs.dismissLinkMenu()
                                    // مثل کروم، باز کردن پیوند از داخل گروه، تب را در همان گروه می‌سازد.
                                    val owner = tabs.activeTab
                                    if (owner?.isPrivate == true) {
                                        tabs.newTab(url, isPrivate = true)
                                    } else {
                                        tabs.newTab(url, groupId = owner?.groupId)
                                    }
                                    goBrowser()
                                }
                                SmallActionButton(text = tr("از نو", "Retry")) { openPreview() }
                            }
                        }
                        else -> Text(
                            text = previewError ?: tr("پیش‌نمایش در دسترس نیست.", "Preview is not available."),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.warning,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                ActionGrid(actions = actions)
                if (imageActions.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("تصویر پیوند", "Link image"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    ActionGrid(actions = imageActions)
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }

    qrUrl?.let { payload ->
        QrShareDialog(
            title = tr("کد QR پیوند", "Link QR code"),
            payload = payload,
            onDismiss = { qrUrl = null },
            subtitle = host.ifBlank { payload },
        )
    }
}

@Composable
private fun ActionGrid(actions: List<LinkAction>) {
    val p = LocalKavehPalette.current
    val rows = actions.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { action ->
                    ActionTile(
                        action = action,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActionTile(action: LinkAction, modifier: Modifier = Modifier) {
    val p = LocalKavehPalette.current
    val tint = action.tint ?: p.accent
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.glass)
            .clickable { action.onClick() }
            .padding(horizontal = 4.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(action.icon),
                contentDescription = action.label,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = p.text,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SmallActionButton(text: String, onClick: () -> Unit) {
    val p = LocalKavehPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(p.accent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = p.onAccent,
        )
    }
}
