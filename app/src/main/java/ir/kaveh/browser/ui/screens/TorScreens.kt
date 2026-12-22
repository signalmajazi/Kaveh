package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.tor.TorController
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.tor.TorSecurityLevel
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun TorGateScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val tor = App.tor
    var agreed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("فضای تور", "Tor space"),
                subtitle = "فعال‌سازی اختیاری و جدا از مرور عادی",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), strong = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.accent, p.accent2))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = p.onAccent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "فضای تور چیست؟",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = p.text,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val points = listOf(
                        "یک فضای کاملاً جدا از مرور عادی برای باز کردن نشانی‌های .onion و مرور با ناشناس‌ماندن.",
                        "کاوه تور را داخل برنامه ندارد و هیچ فایل اجرایی تور در برنامه قرار نمی‌دهد؛ به همین دلیل به ماژول جداگانه‌ای که خودتان روی دستگاه نصب می‌کنید (مثل Orbot) وصل می‌شود.",
                        "وقتی این فضا روشن است، همهٔ ترافیک کاوه از پروکسی محلی آن ماژول رد می‌شود و اگر ماژول در دسترس نباشد، کاوه به‌جای اتصال مستقیم بارگذاری را متوقف می‌کند.",
                        "در این فضا تاریخچه ذخیره نمی‌شود و دانلود غیرفعال است؛ با روشن یا خاموش کردن آن، همهٔ تب‌ها بسته و داده‌های مرور پاک می‌شوند تا دو فضا هیچ داده‌ای به اشتراک نگذارند.",
                        "استفاده از این فضا اختیاری است و مسئولیت استفادهٔ درست و قانونی آن با خود شماست.",
                    )
                    points.forEach { point ->
                        Row(
                            modifier = Modifier.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(p.accent),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.text,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { agreed = !agreed },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (agreed) p.accent else p.glass)
                                .border(1.dp, p.accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (agreed) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = p.onAccent,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "می‌دانم و مسئولیت استفاده را می‌پذیرم.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                PillButton(
                    text = "فعال‌سازی فضای تور",
                    icon = Icons.Outlined.Shield,
                    enabled = agreed,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        tor.unlock()
                        nav.replace(KavehScreen.TOR_SPACE)
                    },
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun TorSpaceScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val tor = App.tor
    val context = LocalContext.current

    var editAddress by remember { mutableStateOf(false) }
    var hostText by remember(tor.host) { mutableStateOf(tor.host) }
    var portText by remember(tor.port) { mutableStateOf(tor.port.toString()) }
    val moduleInstalled = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(TorController.TOR_MODULE_PACKAGE, 0)
        }.isSuccess
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("فضای تور", "Tor space"),
                subtitle = "جدا از مرور عادی",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(10.dp))

                // ------------------------------------------------------------ power button
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(contentAlignment = Alignment.Center) {
                        if (tor.power == TorPower.CONNECTED || tor.power == TorPower.CONNECTING) {
                            Box(
                                modifier = Modifier
                                    .size(214.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                p.accent.copy(alpha = 0.38f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(172.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(p.accent, p.accent2)))
                                .clickable {
                                    when (tor.power) {
                                        TorPower.OFF, TorPower.ERROR -> tor.turnOn()
                                        TorPower.CONNECTING -> toast("در حال اتصال به ماژول تور…")
                                        TorPower.CONNECTED -> tor.turnOff()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (tor.power == TorPower.OFF || tor.power == TorPower.ERROR) {
                                        Icons.Outlined.PowerSettingsNew
                                    } else {
                                        Icons.Outlined.Lock
                                    },
                                    contentDescription = null,
                                    tint = p.onAccent,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = when (tor.power) {
                                        TorPower.OFF -> "روشن کردن"
                                        TorPower.CONNECTING -> tr("در حال اتصال…", "Connecting…")
                                        TorPower.CONNECTED -> "متصل — خاموش کردن"
                                        TorPower.ERROR -> tr("تلاش دوباره", "Try again")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = p.onAccent,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ------------------------------------------------------------ status card
                GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                    StatusLine(label = "وضعیت", value = torStatusLabel(tor.power))
                    StatusLine(
                        label = "ماژول تور",
                        value = if (moduleInstalled) "Orbot نصب است" else "Orbot نصب نیست",
                    )
                    StatusLine(label = "پروکسی محلی", value = "${tor.host}:${tor.port}")
                    val err = tor.lastError
                    if (err != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.danger,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "باز کردن Orbot",
                            filled = false,
                            onClick = {
                                if (!TorController.openModuleApp(context)) {
                                    toast("Orbot روی این دستگاه نصب نیست؛ آن را از فروشگاه معتبر نصب کنید و اتصال را روشن کنید.")
                                }
                            },
                        )
                        if (tor.power == TorPower.CONNECTED) {
                            PillButton(
                                text = "ورود به مرور تور",
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                onClick = { nav.go(KavehScreen.BROWSER) },
                            )
                        }
                    }
                }

                SectionTitle(text = "سطح امنیت")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TorSecurityLevel.entries.forEach { level ->
                        OptionChip(
                            text = level.title,
                            selected = tor.securityLevel == level,
                            onClick = {
                                tor.updateSecurityLevel(level)
                                toast("سطح امنیت برای صفحه‌های بعدی اعمال می‌شود.")
                            },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tor.securityLevel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                SectionTitle(text = "پروکسی ماژول (پیشرفته)")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                ) {
                    if (editAddress) {
                        Text(
                            text = "نشانی و درگاه SOCKS5 ماژول محلی (پیش‌فرض Orbot: ‎127.0.0.1:9050‎)",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = hostText,
                            onValueChange = { hostText = it },
                            placeholder = "نشانی، مثلاً 127.0.0.1",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = portText,
                            onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                            placeholder = "درگاه، مثلاً 9050",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillButton(
                                text = tr("ذخیره", "Save"),
                                onClick = {
                                    val port = portText.toIntOrNull() ?: 0
                                    if (tor.setProxyAddress(hostText, port)) {
                                        editAddress = false
                                        if (tor.power != TorPower.OFF) {
                                            toast("نشانی ذخیره شد؛ برای اعمال، فضا را خاموش و دوباره روشن کنید.")
                                        }
                                    } else {
                                        toast("نشانی یا درگاه معتبر نیست.")
                                    }
                                },
                            )
                            PillButton(
                                text = tr("انصراف", "Cancel"),
                                filled = false,
                                onClick = {
                                    hostText = tor.host
                                    portText = tor.port.toString()
                                    editAddress = false
                                },
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${tor.host}:${tor.port}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.text,
                                modifier = Modifier.weight(1f),
                            )
                            OptionChip(
                                text = tr("ویرایش", "Edit"),
                                selected = false,
                                onClick = { editAddress = true },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                InfoNote(
                    text = "کاوه فایل اجرایی تور را همراه ندارد. برای کار کردن این فضا باید Orbot (یا " +
                        "ماژول سازگار با SOCKS5) نصب باشد و پروکسی محلی آن روشن باشد. اگر اتصال " +
                        "برقرار نشود، کاوه هیچ ترافیکی را مستقیم ارسال نمی‌کند و بارگذاری متوقف می‌شود. " +
                        "دانلود و تاریخچه در این فضا غیرفعال است.",
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = p.text,
        )
    }
}
