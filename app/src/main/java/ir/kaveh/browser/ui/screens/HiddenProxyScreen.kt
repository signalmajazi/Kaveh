package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette

/**
 * Hidden V2Ray/Xray server settings screen. It has no visible entry anywhere in the app:
 * the only way in is double-tapping "ساخته شده با ❤️ توسط سیگنال مجازی" (or triple-tapping
 * the heart) at the bottom of Settings. Values stay on this device and are not exported in
 * backups. The proxy core itself is NOT bundled yet; this page only stores the server config
 * until the user decides to make the feature public and wire up the core.
 */
@Composable
fun HiddenProxyScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current

    var address by remember { mutableStateOf(store.hiddenProxyAddress) }
    var port by remember { mutableStateOf(store.hiddenProxyPort) }
    var uuid by remember { mutableStateOf(store.hiddenProxyUuid) }
    var protocol by remember { mutableStateOf(store.hiddenProxyProtocol) }
    var transport by remember { mutableStateOf(store.hiddenProxyTransport) }
    var tls by remember { mutableStateOf(store.hiddenProxyTls) }
    var sni by remember { mutableStateOf(store.hiddenProxySni) }
    var path by remember { mutableStateOf(store.hiddenProxyPath) }

    val back = { if (!nav.back()) nav.home() }
    BackHandler(onBack = back)

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenTopBar(
            title = tr("تنظیمات سرور", "Server settings"),
            subtitle = tr("مخفی • فقط روی این دستگاه", "Hidden • on this device only"),
            onBack = back,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                strong = true,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = tr(
                        "مشخصات سرور V2Ray/Xray را وارد کنید. این صفحه در هیچ منو یا فهرستی دیده نمی‌شود و " +
                            "داده‌ها فقط در حافظهٔ همین دستگاه می‌مانند.",
                        "Enter the V2Ray/Xray server details. This screen is not listed in any menu and " +
                            "the data stays only on this device.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                )
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle(text = tr("نشانی سرور", "Server address"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                contentPadding = PaddingValues(14.dp),
            ) {
                KavehTextField(
                    value = address,
                    onValueChange = { address = it },
                    placeholder = tr("مثلاً example.com یا IP", "e.g. example.com or IP"),
                    label = tr("آدرس", "Address"),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                KavehTextField(
                    value = port,
                    onValueChange = { port = it.filter { ch -> ch.isDigit() } },
                    placeholder = "443",
                    label = tr("پورت", "Port"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                KavehTextField(
                    value = uuid,
                    onValueChange = { uuid = it },
                    placeholder = tr("UUID یا رمز عبور سرور", "Server UUID or password"),
                    label = tr("UUID / رمز", "UUID / password"),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle(text = tr("پروتکل", "Protocol"))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("vless" to "VLESS", "vmess" to "VMess", "trojan" to "Trojan").forEach { (id, label) ->
                    PillButton(
                        text = label,
                        filled = protocol == id,
                        modifier = Modifier.weight(1f),
                        onClick = { protocol = id },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle(text = tr("نوع اتصال (Transport)", "Transport"))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("ws" to "WebSocket", "tcp" to "TCP", "grpc" to "gRPC").forEach { (id, label) ->
                    PillButton(
                        text = label,
                        filled = transport == id,
                        modifier = Modifier.weight(1f),
                        onClick = { transport = id },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle(text = tr("امنیت و مسیر", "Security and path"))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TLS",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = p.text,
                        )
                        Text(
                            text = tr("رمزنگاری اتصال با گواهی TLS", "Encrypt the connection with TLS"),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                    }
                    Switch(checked = tls, onCheckedChange = { tls = it })
                }
                Spacer(Modifier.height(8.dp))
                KavehTextField(
                    value = sni,
                    onValueChange = { sni = it },
                    placeholder = tr("مثلاً example.com", "e.g. example.com"),
                    label = tr("SNI", "SNI"),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                KavehTextField(
                    value = path,
                    onValueChange = { path = it },
                    placeholder = tr("مثلاً /ws یا /graphql", "e.g. /ws or /graphql"),
                    label = tr("مسیر (Path)", "Path"),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    text = tr(
                        "هستهٔ اتصال (Xray) هنوز در برنامه نیست؛ این بخش فعلاً فقط مشخصات سرور را ذخیره " +
                            "می‌کند و ترافیک مرورگر از آن رد نمی‌شود. وقتی گفتید عمومی شود، هسته اضافه و فعال می‌شود.",
                        "The proxy core (Xray) is not bundled yet; for now this only stores the server " +
                            "profile and browser traffic does not go through it. The core will be added " +
                            "once you decide to make it public.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillButton(
                    text = tr("ذخیره", "Save"),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val cleanPort = port.trim().toIntOrNull()
                        if (address.isBlank() || cleanPort == null || cleanPort !in 1..65535) {
                            Toast.makeText(
                                context,
                                tr("آدرس و پورت معتبر (۱ تا ۶۵۵۳۵) وارد کنید.", "Enter a valid address and port (1 to 65535)."),
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@PillButton
                        }
                        store.saveHiddenProxy(address, port, uuid, protocol, transport, tls, sni, path)
                        Toast.makeText(
                            context,
                            tr("تنظیمات سرور ذخیره شد.", "Server settings saved."),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                PillButton(
                    text = tr("بازگشت", "Back"),
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = back,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}