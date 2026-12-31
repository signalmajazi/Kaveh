package ir.kaveh.browser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ir.kaveh.browser.browser.ProxyController
import ir.kaveh.browser.proxy.ProxyOptions
import ir.kaveh.browser.proxy.ProxyStore
import ir.kaveh.browser.proxy.ServerProfile
import ir.kaveh.browser.proxy.XrayController
import ir.kaveh.browser.security.BiometricAuth
import ir.kaveh.browser.security.PinHasher
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette

/**
 * Hidden Xray manager. No visible entry exists: it opens by double-tapping
 * "ساخته شده با ❤️ توسط سیگنال مجازی" (or triple-tapping the heart) in Settings.
 * Servers are encrypted on-device and never included in backups; every browser request goes
 * through the local core and fails closed when protection is on but the core is down.
 */
@Composable
fun HiddenProxyScreen(nav: NavState) {
    val context = LocalContext.current
    val back = { if (!nav.back()) nav.home() }
    BackHandler(onBack = back)

    LaunchedEffect(Unit) { XrayController.init(context) }

    var unlocked by remember { mutableStateOf(!HiddenLock.isEnabled(context)) }
    if (!unlocked) {
        HiddenLockGate(
            onBack = back,
            onUnlocked = { unlocked = true },
        )
        return
    }

    HiddenProxyContent(nav = nav, back = back)
}

@Composable
private fun HiddenProxyContent(nav: NavState, back: () -> Unit) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    val controller = XrayController

    var addOpen by remember { mutableStateOf(false) }
    var editorFor by remember { mutableStateOf<ServerProfile?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var qrPayload by remember { mutableStateOf<String?>(null) }
    var qrTitle by remember { mutableStateOf("") }
    var exportPayload by remember { mutableStateOf<String?>(null) }
    var importOpen by remember { mutableStateOf(false) }
    var lockDialog by remember { mutableStateOf(false) }
    var wipeConfirm by remember { mutableStateOf(false) }
    var leakText by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(controller.status) {
        while (controller.status == XrayController.Status.CONNECTED) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val scanQr = rememberQrScanner { text ->
        val added = controller.addServers(ir.kaveh.browser.proxy.LinkParser.parse(text))
        Toast.makeText(
            context,
            if (added > 0) tr("$added سرور اضافه شد.", "$added server(s) added.")
            else tr("سرور معتبری پیدا نشد.", "No valid server found."),
            Toast.LENGTH_SHORT,
        ).show()
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenTopBar(
            title = tr("هستهٔ اتصال (Xray)", "Xray connection core"),
            subtitle = tr("مخفی • فقط روی این دستگاه", "Hidden • on this device only"),
            onBack = back,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            StatusCard(
                now = now,
                onConnect = { controller.connect(context) },
                onDisconnect = { controller.disconnect() },
                onSpeed = { controller.runSpeedTest() },
                onLeak = {
                    controller.leakCheck { r ->
                        leakText = if (r.proxied && r.coreAnswers && r.loopbackOnly) {
                            tr("ترافیک مرورگر از هسته عبور می‌کند و از پورت محلی است. نشت مستقیم پیدا نشد.",
                                "Browser traffic goes through the core on a loopback port. No direct leak found.")
                        } else {
                            tr("بررسی کامل نشد؛ مطمئن شوید اتصال برقرار است و دوباره آزمایش کنید.",
                                "Check incomplete; make sure you are connected and try again.")
                        }
                    }
                },
            )
            leakText?.let { text ->
                Spacer(Modifier.height(8.dp))
                InfoNote(text)
            }

            SectionTitle(
                text = tr("سرورها", "Servers"),
                trailing = {
                    Text(
                        text = tr("${controller.servers.size} سرور", "${controller.servers.size} servers"),
                        style = MaterialTheme.typography.labelMedium,
                        color = p.textMuted,
                    )
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillButton(
                    text = tr("افزودن سرور", "Add server"),
                    modifier = Modifier.weight(1f),
                    onClick = { addOpen = true },
                )
                PillButton(
                    text = tr("اسکن QR", "Scan QR"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = { scanQr() },
                )
            }
            Spacer(Modifier.height(8.dp))

            if (controller.servers.isEmpty()) {
                InfoNote(
                    tr(
                        "هنوز سروری اضافه نشده. لینک VLESS، VMess، Trojan، Shadowsocks، SOCKS، WireGuard یا اشتراک را اضافه یا QR آن را اسکن کنید.",
                        "No server added yet. Add a VLESS, VMess, Trojan, Shadowsocks, SOCKS or WireGuard link or subscription, or scan its QR code.",
                    ),
                )
            } else {
                controller.servers.forEachIndexed { index, server ->
                    ServerRow(
                        server = server,
                        selected = controller.selectedId == server.id || (controller.selectedId.isBlank() && index == 0),
                        active = controller.status == XrayController.Status.CONNECTED && controller.activeId == server.id,
                        pinging = controller.pingingIds.contains(server.id),
                        onSelect = { controller.select(server.id) },
                        onQr = {
                            qrTitle = server.displayName()
                            qrPayload = server.toShareLink()
                        },
                        onEdit = {
                            editorFor = server
                            editorOpen = true
                        },
                        onDelete = { controller.remove(server.id) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            PillButton(
                text = if (controller.pinging) tr("در حال تست پینگ…", "Testing ping…") else tr("تست پینگ همه", "Ping all"),
                filled = false,
                enabled = controller.servers.isNotEmpty() && !controller.pinging,
                onClick = { controller.pingAll() },
            )

            SectionTitle(text = tr("مسیر و امنیت", "Routing and security"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = tr("نوع مسیر", "Routing mode"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.text,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OptionChip(
                        text = tr("همه از پروکسی", "All via proxy"),
                        selected = controller.options.routing == "all",
                        onClick = { controller.applyOptions(controller.options.copy(routing = "all")) },
                    )
                    OptionChip(
                        text = tr("عبور شبکهٔ محلی", "Bypass local"),
                        selected = controller.options.routing == "bypass-local",
                        onClick = { controller.applyOptions(controller.options.copy(routing = "bypass-local")) },
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("اثر انگشت uTLS", "uTLS fingerprint"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.text,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("chrome", "firefox", "safari", "android", "ios", "randomized").forEach { fp ->
                        OptionChip(
                            text = fp,
                            selected = controller.options.uTlsFingerprint == fp,
                            onClick = { controller.applyOptions(controller.options.copy(uTlsFingerprint = fp)) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = tr("DNS داخل تونل", "DNS inside tunnel"),
                    subtitle = tr("نام‌ها از مسیر پروکسی حل شوند.", "Resolve names through the proxy."),
                    checked = controller.options.remoteDns,
                    onCheckedChange = { controller.applyOptions(controller.options.copy(remoteDns = it)) },
                )
                SwitchRow(
                    title = tr("کلید قطع (Kill switch)", "Kill switch"),
                    subtitle = tr(
                        "اگر هسته متوقف شد، مرورگر مستقیم به اینترنت وصل نشود.",
                        "If the core stops, the browser never falls back to a direct connection.",
                    ),
                    checked = controller.options.killSwitch,
                    onCheckedChange = { controller.applyOptions(controller.options.copy(killSwitch = it)) },
                )
                SwitchRow(
                    title = tr("بستن QUIC", "Block QUIC"),
                    subtitle = tr(
                        "جلوی دورزدن پروکسی با HTTP/3 گرفته شود.",
                        "Prevent bypassing the proxy with HTTP/3.",
                    ),
                    checked = controller.options.blockQuic,
                    onCheckedChange = { controller.applyOptions(controller.options.copy(blockQuic = it)) },
                )
            }

            SectionTitle(text = tr("امنیت صفحه", "Screen security"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                contentPadding = PaddingValues(8.dp),
            ) {
                ActionRow(
                    icon = Icons.Outlined.Lock,
                    title = if (HiddenLock.isEnabled(context)) tr("قفل این صفحه فعال است", "This screen is locked")
                    else tr("قفل این صفحه", "Lock this screen"),
                    subtitle = tr("با رمز یا اثر انگشت قفل شود.", "Protect it with a password or fingerprint."),
                    onClick = { lockDialog = true },
                )
                ActionRow(
                    icon = Icons.Outlined.Download,
                    title = tr("خروجی رمزنگاری‌شده", "Encrypted export"),
                    subtitle = tr("فهرست سرورها برای پشتیبان‌گیری.", "Server list for backup."),
                    onClick = {
                        exportPayload = ProxyStore.encode(
                            controller.servers.toList(),
                            controller.selectedId,
                            controller.options,
                        )
                    },
                )
                ActionRow(
                    icon = Icons.Outlined.Upload,
                    title = tr("بازیابی از خروجی", "Import backup"),
                    subtitle = tr("چسباندن متن پشتیبان یا لینک‌ها.", "Paste backup text or share links."),
                    onClick = { importOpen = true },
                )
                ActionRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = tr("پاک‌کردن همه", "Wipe everything"),
                    subtitle = tr("همهٔ سرورها و تنظیمات حذف شوند.", "Remove every server and setting."),
                    tint = p.danger,
                    onClick = { wipeConfirm = true },
                )
            }

            Spacer(Modifier.height(14.dp))
            InfoNote(
                tr(
                    "همهٔ داده‌ها روی همین دستگاه و رمزنگاری‌شده می‌مانند، در پشتیبان برنامه نیستند و در هیچ منویی دیده نمی‌شوند. پاک‌کردن برنامه آن‌ها را هم پاک می‌کند.",
                    "Everything stays encrypted on this device, is excluded from app backups and is not shown in any menu. Uninstalling the app removes it too.",
                ),
            )
            Spacer(Modifier.height(10.dp))
            PillButton(
                text = tr("بازگشت", "Back"),
                filled = false,
                onClick = back,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    // ---------------------------------------------------------------- dialogs
    if (addOpen) {
        AddServersDialog(
            onDismiss = { addOpen = false },
            onScan = {
                addOpen = false
                scanQr()
            },
            onAdd = { text ->
                val added = controller.addServers(ir.kaveh.browser.proxy.LinkParser.parse(text))
                if (added > 0) {
                    addOpen = false
                }
                added
            },
        )
    }
    if (editorOpen) {
        ServerEditorDialog(
            initial = editorFor,
            onDismiss = {
                editorOpen = false
                editorFor = null
            },
            onSave = { profile ->
                val existing = editorFor
                if (existing == null) controller.addServers(listOf(profile))
                else controller.update(profile.copy(id = existing.id))
                editorOpen = false
                editorFor = null
            },
        )
    }
    qrPayload?.let { payload ->
        QrShareDialog(
            title = tr("کد QR سرور", "Server QR code"),
            payload = payload,
            onDismiss = { qrPayload = null },
            subtitle = qrTitle,
        )
    }
    exportPayload?.let { payload ->
        ExportDialog(payload = payload, onDismiss = { exportPayload = null })
    }
    if (importOpen) {
        ImportDialog(
            onDismiss = { importOpen = false },
            onImport = { text ->
                val stored = ProxyStore.decode(text)
                if (stored != null) {
                    controller.setServers(stored.servers)
                    controller.applyOptions(stored.options)
                    if (stored.selectedId.isNotBlank()) controller.select(stored.selectedId)
                    importOpen = false
                    stored.servers.size
                } else {
                    val added = controller.addServers(ir.kaveh.browser.proxy.LinkParser.parse(text))
                    if (added > 0) importOpen = false
                    added
                }
            },
        )
    }
    if (lockDialog) {
        HiddenLockDialog(
            context = context,
            onDismiss = { lockDialog = false },
        )
    }
    if (wipeConfirm) {
        // A destructive action needs explicit confirmation; it also turns protection off.
        ChromeDialogCard(
            title = tr("پاک‌کردن همه", "Wipe everything"),
            onDismiss = { wipeConfirm = false },
        ) {
            Text(
                text = tr(
                    "همهٔ سرورها، تنظیمات و قفل این صفحه پاک می‌شوند. مطمئن هستید؟",
                    "All servers, settings and this screen's lock will be removed. Are you sure?",
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillButton(
                    text = tr("بله، پاک کن", "Yes, wipe"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        controller.clearAll()
                        HiddenLock.disable(context)
                        wipeConfirm = false
                    },
                )
                PillButton(
                    text = tr("انصراف", "Cancel"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = { wipeConfirm = false },
                )
            }
        }
    }
}
