package ir.kaveh.browser.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.QrCode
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.proxy.ServerProfile
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
internal fun ServerRow(
    server: ServerProfile,
    selected: Boolean,
    active: Boolean,
    pinging: Boolean = false,
    onSelect: () -> Unit,
    onQr: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalKavehPalette.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) p.glassStrong else p.glass)
            .border(1.dp, if (selected) p.accent else p.border, shape)
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(50))
                .background(if (active) p.success else if (selected) p.accent else Color.Transparent)
                .border(1.dp, if (selected || active) p.accent else p.border, RoundedCornerShape(50)),
        )
        Spacer(Modifier.padding(start = 10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = server.displayName(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(server.protocol.uppercase())
                    append(" • ")
                    append(server.address)
                    append(":")
                    append(server.port)
                    if (server.security != "none") {
                        append(" • ")
                        append(server.security.uppercase())
                    }
                    when {
                        pinging -> append(tr(" • در حال تست…", " • testing…"))
                        server.lastPingMs > 0 -> {
                            append(" • ")
                            append(server.lastPingMs)
                            append(tr(" میلی‌ثانیه", " ms"))
                        }
                        server.lastPingMs < 0 -> append(tr(" • ناموفق", " • failed"))
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RowIconButton(Icons.Outlined.QrCode, tr("کد QR سرور", "Server QR"), onQr)
        RowIconButton(Icons.Outlined.Edit, tr("ویرایش سرور", "Edit server"), onEdit)
        RowIconButton(Icons.Outlined.Delete, tr("حذف سرور", "Delete server"), onDelete, tint = p.danger)
    }
}

@Composable
private fun RowIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val p = LocalKavehPalette.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint ?: p.textMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Paste one or more share links, a base64 subscription or a full JSON config; or scan a QR code.
 * Returns the number of servers added so the dialog can stay open with a message when parsing fails.
 */
@Composable
internal fun AddServersDialog(
    onDismiss: () -> Unit,
    onScan: () -> Unit,
    onAdd: (String) -> Int,
) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ChromeDialogCard(title = tr("افزودن سرور", "Add server"), onDismiss = onDismiss) {
        Text(
            text = tr(
                "لینک VLESS، VMess، Trojan، Shadowsocks، SOCKS، HTTP، WireGuard، کد QR یا اشتراک (چند لینک در چند خط) را اینجا بگذارید.",
                "Paste VLESS, VMess, Trojan, Shadowsocks, SOCKS, HTTP or WireGuard links, a QR payload or a subscription (one link per line).",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        KavehTextField(
            value = text,
            onValueChange = {
                text = it
                error = null
            },
            placeholder = tr("لینک یا اشتراک…", "Link or subscription…"),
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            singleLine = false,
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            InfoNote(it)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = tr("افزودن", "Add"),
                enabled = text.isNotBlank(),
                modifier = Modifier.weight(1f),
                onClick = {
                    val added = onAdd(text)
                    if (added > 0) {
                        Toast.makeText(
                            context.applicationContext,
                            tr("$added سرور اضافه شد.", "$added server(s) added."),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        error = tr("سرور معتبری در این متن پیدا نشد.", "No valid server was found in this text.")
                    }
                },
            )
            PillButton(
                text = tr("اسکن QR", "Scan QR"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onScan,
            )
        }
        Spacer(Modifier.height(8.dp))
        PillButton(text = tr("انصراف", "Cancel"), filled = false, onClick = onDismiss)
    }
}

@Composable
internal fun ServerEditorDialog(
    initial: ServerProfile?,
    onDismiss: () -> Unit,
    onSave: (ServerProfile) -> Unit,
) {
    val p = LocalKavehPalette.current
    val start = initial ?: ServerProfile()
    var name by remember { mutableStateOf(start.name) }
    var protocol by remember { mutableStateOf(start.protocol) }
    var address by remember { mutableStateOf(start.address) }
    var port by remember { mutableStateOf(start.port.toString()) }
    var credential by remember { mutableStateOf(start.credential) }
    var network by remember { mutableStateOf(start.network) }
    var security by remember { mutableStateOf(start.security) }
    var sni by remember { mutableStateOf(start.sni) }
    var path by remember { mutableStateOf(start.path) }
    var host by remember { mutableStateOf(start.host) }
    var flow by remember { mutableStateOf(start.flow) }
    var publicKey by remember { mutableStateOf(start.publicKey) }
    var shortId by remember { mutableStateOf(start.shortId) }
    var fingerprint by remember { mutableStateOf(start.fingerprint) }
    var method by remember { mutableStateOf(start.method) }
    var allowInsecure by remember { mutableStateOf(start.allowInsecure) }
    var mux by remember { mutableStateOf(start.muxEnabled) }
    var error by remember { mutableStateOf<String?>(null) }
    ChromeDialogCard(title = if (initial == null) tr("سرور جدید", "New server") else tr("ویرایش سرور", "Edit server"), onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            FormField(tr("نام نمایشی", "Display name"), name, { name = it })
            FormField(tr("نشانی سرور", "Server address"), address, { address = it })
            FormField(
                tr("پورت", "Port"),
                port,
                { port = it.filter { ch -> ch.isDigit() }.take(5) },
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            FormField(
                tr("UUID یا رمز", "UUID or password"),
                credential,
                { credential = it },
            )
            ChipRow(
                title = tr("پروتکل", "Protocol"),
                options = listOf("vless", "vmess", "trojan", "ss", "socks", "http", "wireguard"),
                selected = protocol,
                onSelect = { protocol = it },
            )
            ChipRow(
                title = tr("انتقال", "Transport"),
                options = listOf("tcp", "ws", "grpc", "httpupgrade", "xhttp", "kcp", "h2", "quic"),
                selected = network,
                onSelect = { network = it },
            )
            ChipRow(
                title = tr("امنیت", "Security"),
                options = listOf("none", "tls", "reality"),
                selected = security,
                onSelect = { security = it },
            )
            if (security != "none") {
                FormField(tr("SNI", "SNI"), sni, { sni = it })
                FormField(tr("اثر انگشت TLS", "TLS fingerprint"), fingerprint, { fingerprint = it })
            }
            if (security == "reality") {
                FormField(tr("کلید عمومی REALITY", "REALITY public key"), publicKey, { publicKey = it })
                FormField(tr("Short ID", "Short ID"), shortId, { shortId = it })
            }
            if (network != "tcp") {
                FormField(tr("مسیر / نام سرویس", "Path or service name"), path, { path = it })
                FormField(tr("Host", "Host"), host, { host = it })
            }
            if (protocol == "vless" || protocol == "vmess") {
                FormField(tr("Flow", "Flow"), flow, { flow = it })
            }
            if (protocol == "vmess" || protocol == "ss") {
                FormField(tr("روش رمزنگاری", "Method"), method, { method = it })
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                InfoNote(it)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = tr("ذخیره", "Save"),
                modifier = Modifier.weight(1f),
                onClick = {
                    val portNumber = port.toIntOrNull() ?: 0
                    if (address.isBlank() || portNumber !in 1..65535) {
                        error = tr("نشانی و پورت معتبر لازم است.", "A valid address and port are required.")
                    } else {
                        onSave(
                            start.copy(
                                name = name.trim(),
                                protocol = protocol,
                                address = address.trim(),
                                port = portNumber,
                                credential = credential.trim(),
                                network = network,
                                security = security,
                                sni = sni.trim(),
                                path = path.trim(),
                                host = host.trim(),
                                flow = flow.trim(),
                                publicKey = publicKey.trim(),
                                shortId = shortId.trim(),
                                fingerprint = fingerprint.trim().ifBlank { "chrome" },
                                method = method.trim().ifBlank { "auto" },
                                allowInsecure = allowInsecure,
                                muxEnabled = mux,
                            ),
                        )
                    }
                },
            )
            PillButton(
                text = tr("انصراف", "Cancel"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = LocalKavehPalette.current.textMuted,
    )
    Spacer(Modifier.height(4.dp))
    KavehTextField(
        value = value,
        onValueChange = onValue,
        placeholder = label,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = keyboard,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ChipRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = LocalKavehPalette.current.textMuted,
    )
    Spacer(Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            OptionChip(
                text = option,
                selected = selected == option,
                onClick = { onSelect(option) },
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
internal fun ExportDialog(payload: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val p = LocalKavehPalette.current
    ChromeDialogCard(title = tr("خروجی رمزنگاری‌شده", "Encrypted export"), onDismiss = onDismiss) {
        Text(
            text = tr(
                "این متن رمزنگاری‌شده شامل سرورها و تنظیمات است. جای امن نگهش دارید و برای بازیابی در همین برنامه از «بازیابی از خروجی» استفاده کنید.",
                "This encrypted text holds your servers and settings. Keep it somewhere safe and use “Import backup” to restore it in this app.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        KavehTextField(
            value = payload,
            onValueChange = {},
            placeholder = tr("متن خروجی", "Export text"),
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            singleLine = false,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = tr("کپی", "Copy"),
                modifier = Modifier.weight(1f),
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("kaveh-backup", payload))
                    Toast.makeText(context, tr("کپی شد", "Copied"), Toast.LENGTH_SHORT).show()
                },
            )
            PillButton(
                text = tr("هم‌رسانی", "Share"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, payload)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, tr("هم‌رسانی پشتیبان", "Share backup"))) }
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        PillButton(text = tr("بستن", "Close"), filled = false, onClick = onDismiss)
    }
}

/** Restores an encrypted backup or adds plain share links; returns the number of servers imported. */
@Composable
internal fun ImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Int,
) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    ChromeDialogCard(title = tr("بازیابی از خروجی", "Import backup"), onDismiss = onDismiss) {
        Text(
            text = tr(
                "متن خروجی رمزنگاری‌شده یا چند لینک سرور را بچسبانید. خروجی رمزنگاری‌شده فقط روی همین دستگاه (با همین کلید) باز می‌شود.",
                "Paste an encrypted export or share links. An encrypted export opens only on this device with the same key.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        KavehTextField(
            value = text,
            onValueChange = {
                text = it
                error = null
            },
            placeholder = tr("متن پشتیبان یا لینک‌ها", "Backup text or links"),
            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            singleLine = false,
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            InfoNote(it)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = tr("بازیابی", "Import"),
                enabled = text.isNotBlank(),
                modifier = Modifier.weight(1f),
                onClick = {
                    val count = onImport(text)
                    if (count > 0) {
                        Toast.makeText(
                            context.applicationContext,
                            tr("$count سرور بازیابی شد.", "$count server(s) restored."),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        error = tr("متن معتبری برای بازیابی پیدا نشد.", "No valid data to restore was found.")
                    }
                },
            )
            PillButton(
                text = tr("انصراف", "Cancel"),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
        }
    }
}