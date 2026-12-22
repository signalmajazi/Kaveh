package ir.kaveh.browser.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.data.BackupCodec
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun SyncScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    val store = App.store
    val unlocked = App.entitlement.has(Feature.SYNC)

    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        message = null
        runCatching {
            val encrypted = BackupCodec.encrypt(store.backupJson(), password)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(encrypted) }
                ?: throw IllegalStateException("نوشتن فایل ممکن نشد.")
        }.onSuccess {
            message = "فایل پشتیبان رمزنگاری‌شده ذخیره شد."
        }.onFailure {
            error = it.message ?: "ذخیرهٔ فایل پشتیبان ممکن نشد."
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        message = null
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("خواندن فایل ممکن نشد.")
            val plain = BackupCodec.decrypt(raw.trim(), password)
            val count = store.restoreBackupJson(plain)
            count
        }.onSuccess { count ->
            message = "$count مورد از پشتیبان بازیابی شد."
        }.onFailure {
            error = "بازیابی ممکن نشد: گذرواژه یا فایل پشتیبان درست نیست."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "پشتیبان و همگام‌سازی",
                subtitle = "پشتیبان رمزنگاری‌شدهٔ محلی",
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                if (!unlocked) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                            Column {
                                Text(
                                    text = "ویژهٔ پلن کاوه پلاس و بالاتر",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                )
                                Text(
                                    text = "پلن فعلی: ${App.entitlement.effectivePlan.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "پشتیبان رمزنگاری‌شده از بوکمارک‌ها، تاریخچه و میان‌برها با " +
                                "گذرواژهٔ خودتان ساخته می‌شود. گذرواژه نه ذخیره می‌شود و نه ارسال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        PillButton(
                            text = "مشاهدهٔ پلن‌ها",
                            onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    return@Column
                }

                if (BuildConfig.BILLING_BASE_URL.isBlank()) {
                    InfoNote(
                        text = "سرور همگام‌سازی ابری هنوز پیکربندی نشده است؛ در این نسخه پشتیبان " +
                            "رمزنگاری‌شده به‌صورت فایل محلی ذخیره و بازیابی می‌شود.",
                        tint = p.warning,
                    )
                } else {
                    InfoNote(
                        text = "سرور اشتراک فعال است، اما همگام‌سازی ابری خودکار هنوز در سرور پیاده‌سازی " +
                            "نشده است؛ فعلاً از فایل پشتیبان رمزنگاری‌شده استفاده کنید.",
                        tint = p.warning,
                    )
                }
                Spacer(Modifier.height(12.dp))

                SectionTitle(text = "گذرواژهٔ پشتیبان")
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    KavehTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "حداقل ۶ نویسه",
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "این گذرواژه فقط روی دستگاه برای رمزنگاری استفاده می‌شود و قابل بازیابی نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                SectionTitle(text = "عملیات")
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    PillButton(
                        text = "ذخیرهٔ فایل پشتیبان",
                        icon = Icons.Outlined.FileDownload,
                        onClick = {
                            error = null
                            message = null
                            if (password.trim().length < 6) {
                                error = "گذرواژه باید حداقل ۶ نویسه باشد."
                            } else {
                                createLauncher.launch("kaveh-backup.kvb")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = "بازیابی از فایل",
                        icon = Icons.Outlined.FileUpload,
                        filled = false,
                        onClick = {
                            error = null
                            message = null
                            if (password.trim().length < 6) {
                                error = "گذرواژه باید حداقل ۶ نویسه باشد."
                            } else {
                                openLauncher.launch(arrayOf("*/*"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                message?.let {
                    Spacer(Modifier.height(12.dp))
                    InfoNote(text = it, tint = p.accent)
                }
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    InfoNote(text = it, tint = p.warning)
                }

                SectionTitle(text = "وضعیت ابری")
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = p.textMuted,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        Column {
                            Text(
                                text = "همگام‌سازی خودکار هنوز فعال نیست",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Text(
                                text = "برای فعال‌سازی به سرور همگام‌سازی و احراز هویت نیاز است و " +
                                    "تا آن زمان هیچ داده‌ای خودکار ارسال نمی‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
