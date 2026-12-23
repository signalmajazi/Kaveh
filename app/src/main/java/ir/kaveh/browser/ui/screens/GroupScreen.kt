package ir.kaveh.browser.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kaveh.browser.R
import ir.kaveh.browser.browser.BrowserTab
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.TabTree
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate

/**
 * صفحهٔ مخصوص هر گروه تب، دقیقاً مثل صفحهٔ گروه در گوگل کروم:
 * یک برگهٔ شناور با گوشه‌های گرد که بالای آن دکمه‌های منو، تب جدید و رفتن به گروه است،
 * زیر آن نام گروه با نقطهٔ رنگی و سپس تب‌های گروه در دو ستون کنار هم دیده می‌شوند.
 * هر تب یک کارت با دکمهٔ بستن، نشانک، عنوان و پیش‌نمایش صفحه است.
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

    fun leaveGroup() {
        if (!nav.back()) nav.home()
    }

    fun openTab(tab: BrowserTab) {
        tabs.capturePreview()
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    // صفحهٔ جدید داخل همین گروه ساخته می‌شود و مثل کروم بلافاصله در نمای مرورگر باز می‌شود.
    fun newTabInGroup() {
        val gid = groupId ?: return
        tabs.capturePreview()
        val tab = tabs.newTab(null, groupId = gid)
        tabs.selectTab(tab.id)
        nav.replace(KavehScreen.BROWSER)
    }

    // دکمهٔ فلش بالای صفحهٔ گروه: رفتن به تب فعال همین گروه (یا اولین تب گروه).
    fun openGroupActive() {
        val gid = groupId ?: return
        val current = tabs.activeTab?.takeIf { it.groupId == gid }
            ?: tabs.tabsInGroup(gid).firstOrNull()
        if (current != null) openTab(current) else newTabInGroup()
    }

    val sheetShape = RoundedCornerShape(28.dp)
    val sheetBg = p.bgBase
    val cardBg = p.glassStrong

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .clip(sheetShape)
                .background(sheetBg)
                .border(1.dp, p.border, sheetShape),
        ) {
            if (group == null) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = tr("این گروه دیگر وجود ندارد.", "این گروه دیگر وجود ندارد."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text,
                    )
                    Spacer(Modifier.height(12.dp))
                    PillButton(text = tr("بازگشت", "بازگشت"), onClick = { leaveGroup() })
                }
                return@Column
            }

            val color = groupColor(group.colorIndex)

            // ------------------------------------------------------------ نوار بالای صفحهٔ گروه
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // فلش سمت راست: رفتن به تب فعال گروه
                GroupSheetButton(
                    contentDescription = tr("رفتن به تب گروه", "رفتن به تب گروه"),
                    onClick = { openGroupActive() },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = p.text,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                // دکمهٔ + : ساخت صفحهٔ جدید در همین گروه
                GroupSheetButton(
                    contentDescription = tr("تب جدید در گروه", "تب جدید در گروه"),
                    onClick = { newTabInGroup() },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_plus),
                        contentDescription = null,
                        tint = p.text,
                        modifier = Modifier.size(23.dp),
                    )
                }
                // منوی سه‌نقطهٔ گروه
                GroupSheetButton(
                    contentDescription = tr("گزینه‌های گروه", "گزینه‌های گروه"),
                    onClick = { showOptions = true },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_kv_menu),
                        contentDescription = null,
                        tint = p.text,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            // ------------------------------------------------------------ عنوان گروه با نقطهٔ رنگی
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val count = tabs.tabsInGroup(group.id).size
                Text(
                    text = tr(
                        "${JalaliDate.toPersianDigits(count.toString())} تب",
                        "${JalaliDate.toPersianDigits(count.toString())} تب",
                    ),
                    fontSize = 12.sp,
                    color = p.textMuted,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(1.dp)
                    .background(p.border),
            )

            // ------------------------------------------------------------ تب‌های گروه، دو ستون کنار هم
            val inGroup = tabs.tabsInGroup(group.id)
            val ordered = TabTree.order(
                inGroup,
                idOf = { it.id },
                parentOf = { tab -> tab.parentId?.takeIf { pid -> inGroup.any { it.id == pid } } },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                if (ordered.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                        Text(
                            text = tr(
                                "این گروه هنوز تبی ندارد. با دکمهٔ + یک صفحهٔ جدید داخل همین گروه بسازید.",
                                "این گروه هنوز تبی ندارد. با دکمهٔ + یک صفحهٔ جدید داخل همین گروه بسازید.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ordered.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEach { (tab, _) ->
                                    GroupTabCard(
                                        tab = tab,
                                        preview = tabs.previewOf(tab.id),
                                        cardBg = cardBg,
                                        onOpen = { openTab(tab) },
                                        onClose = {
                                            tabs.closeTab(tab.id)
                                            // اگر آخرین تب گروه بسته شد، گروه هم حذف شده است؛ به صفحهٔ قبل برگرد.
                                            if (groupId != null && tabs.groups.none { it.id == groupId }) {
                                                leaveGroup()
                                            }
                                        },
                                        onMenu = { tabMenuFor = tab.id },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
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
            onDismiss = {
                showOptions = false
                // اگر گروه با «حذف گروه‌بندی» یا «بستن گروه» پاک شد، از این صفحه خارج شو.
                if (groupId != null && tabs.groups.none { it.id == groupId }) leaveGroup()
            },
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
                if (groupId != null && tabs.groups.none { it.id == groupId }) leaveGroup()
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

/** دکمهٔ گرد و سادهٔ نوار بالای صفحهٔ گروه، مثل کروم. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupSheetButton(
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** کارت هر تب در صفحهٔ گروه: نشانک، عنوان، دکمهٔ بستن و پیش‌نمایش صفحه. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupTabCard(
    tab: BrowserTab,
    preview: Bitmap?,
    cardBg: Color,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(22.dp)
    val image = remember(preview) { preview?.asImageBitmap() }
    val title = tab.title.ifBlank {
        if (tab.isNewTabPage || tab.url.isBlank()) {
            tr("صفحهٔ جدید", "صفحهٔ جدید")
        } else {
            UrlUtils.hostOf(tab.url) ?: tab.url
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(cardBg)
            .border(1.dp, p.border, shape)
            .combinedClickable(onClick = onOpen, onLongClick = onMenu),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabFavicon(tab = tab, fg = p.textMuted, size = 24.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = p.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_kv_close),
                    contentDescription = tr("بستن تب", "بستن تب"),
                    tint = p.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (p.dark) p.glass else Color(0xFFF1F3F4))
                .aspectRatio(0.8f),
        ) {
            when {
                image != null -> Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
                tab.isNewTabPage || tab.url.isBlank() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    KavehLogo(size = 30.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("صفحهٔ جدید", "صفحهٔ جدید"),
                        fontSize = 11.sp,
                        color = p.textMuted,
                    )
                }
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = UrlUtils.hostOf(tab.url) ?: tab.url,
                        fontSize = 11.sp,
                        color = p.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
