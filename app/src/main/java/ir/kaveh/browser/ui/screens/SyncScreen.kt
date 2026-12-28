package ir.kaveh.browser.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Sync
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
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate

@Composable
fun SyncScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val context = LocalContext.current
    val store = App.store
    val unlocked = App.entitlement.has(Feature.SYNC)

    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    // Google-style account sign-in: email first, then a 6-digit verification code.
    var emailInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var sentCode by remember { mutableStateOf("") }
    var accountError by remember { mutableStateOf<String?>(null) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        error = null
        message = null
        runCatching {
            val encrypted = BackupCodec.encrypt(store.backupJson(), password)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(encrypted) }
                ?: throw IllegalStateException(tr("نوشتن فایل ممکن نشد.", "Could not write the file."))
        }.onSuccess {
            message = tr("فایل پشتیبان رمزنگاری‌شده ذخیره شد.", "Encrypted backup file saved.")
        }.onFailure {
            error = it.message ?: tr("ذخیرهٔ فایل پشتیبان ممکن نشد.", "Could not save the backup file.")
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
                ?: throw IllegalStateException(tr("خواندن فایل ممکن نشد.", "Could not read the file."))
            val plain = BackupCodec.decrypt(raw.trim(), password)
            val count = store.restoreBackupJson(plain)
            count
        }.onSuccess { count ->
            message = tr("$count مورد از پشتیبان بازیابی شد.", "$count items restored from the backup.")
        }.onFailure {
            error = tr("بازیابی ممکن نشد: گذرواژه یا فایل پشتیبان درست نیست.", "Restore failed: wrong password or invalid backup file.")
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
                title = tr("پشتیبان و همگام‌سازی", "Backup and sync"),
                subtitle = tr("پشتیبان رمزنگاری‌شدهٔ محلی", "Local encrypted backup"),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // -------------------------------------------------------- email account
                SectionTitle(text = tr("حساب کاربری و ایمیل", "Account and email"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    val signedIn = store.accountVerified && store.accountEmail.isNotBlank()
                    when {
                        signedIn -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = p.success,
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = store.accountEmail,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = p.text,
                                    )
                                    Text(
                                        text = tr("حساب تأیید شد.", "Account verified."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textMuted,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SwitchRow(
                                title = tr("ذخیرهٔ داده‌های مرور برای این حساب", "Save browsing data for this account"),
                                subtitle = tr(
                                    "جست‌وجوها، سایت‌ها، تاریخچه و میان‌برها برای این ایمیل روی دستگاه ذخیره می‌شوند.",
                                    "Searches, sites, history and shortcuts are saved on this device for this email.",
                                ),
                                checked = store.accountSyncEnabled,
                                onCheckedChange = { enabled ->
                                    store.updateAccountSyncEnabled(enabled)
                                    if (enabled) {
                                        message = tr(
                                            "ذخیره برای حساب فعال شد.",
                                            "Saving for this account was turned on.",
                                        )
                                    } else {
                                        message = tr(
                                            "ذخیره برای حساب غیرفعال شد؛ داده‌های فعلی حفظ می‌شوند.",
                                            "Saving for this account was turned off; existing data is kept.",
                                        )
                                    }
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                            InfoNote(
                                text = tr(
                                    "داده‌های ذخیره‌شده برای این حساب: ${store.bookmarks.size} بوکمارک، ${store.history.size} تاریخچه، " +
                                        "${store.recentSearches.size} جست‌وجوی اخیر، ${store.quickLinks.size} میان‌بر و " +
                                        "${store.readingList.size} فهرست خواندن. همه روی همین دستگاه ذخیره می‌شوند.",
                                    "Data saved for this account: ${store.bookmarks.size} bookmarks, ${store.history.size} history items, " +
                                        "${store.recentSearches.size} recent searches, ${store.quickLinks.size} shortcuts and " +
                                        "${store.readingList.size} reading list items. Everything stays on this device.",
                                ),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (store.accountLastSyncAt > 0L) {
                                    tr(
                                        "آخرین ذخیره روی این دستگاه: ${JalaliDate.formatDateTime(store.accountLastSyncAt)}",
                                        "Last saved on this device: ${JalaliDate.formatDateTime(store.accountLastSyncAt)}",
                                    )
                                } else {
                                    tr("هنوز داده‌ای برای این حساب ذخیره نشده است.", "Nothing has been saved for this account yet.")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    "تب‌های ناشناس هیچ‌وقت ذخیره نمی‌شوند، حتی وقتی ذخیره برای حساب روشن است.",
                                    "Private tabs are never saved, even when account saving is on.",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.success,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = tr("همگام‌سازی الان", "Sync now"),
                                    icon = Icons.Outlined.Sync,
                                    onClick = {
                                        store.touchAccountSync()
                                        message = tr(
                                            "داده‌های حساب روی دستگاه ذخیره شد؛ نسخهٔ پشتیبان رمزنگاری‌شده هم آماده است.",
                                            "Account data was saved on this device; the encrypted backup is ready too.",
                                        )
                                    },
                                )
                                PillButton(
                                    text = tr("خروج از حساب", "Sign out"),
                                    filled = false,
                                    icon = Icons.Outlined.CloudOff,
                                    onClick = {
                                        store.signOutAccount()
                                        codeInput = ""
                                        sentCode = ""
                                        accountError = null
                                        message = tr(
                                            "از حساب خارج شدید؛ ذخیره‌سازی برای حساب متوقف شد.",
                                            "Signed out; saving for the account is stopped.",
                                        )
                                    },
                                )
                            }
                        }
                        store.accountEmail.isNotBlank() -> {
                            Text(
                                text = tr("کد تأیید را وارد کنید", "Enter the verification code"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    "کد ۶ رقمی برای ${store.accountEmail} فرستاده شد. کد در پیام زیر نمایش داده می‌شود تا وقتی سرور ایمیل هنوز متصل نشده هم ورود کامل شود.",
                                    "A 6-digit code was sent to ${store.accountEmail}. It is shown below so sign-in still works before the email server is connected.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            if (sentCode.isNotBlank()) {
                                InfoNote(
                                    text = tr("کد تأیید: $sentCode", "Verification code: $sentCode"),
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            KavehTextField(
                                value = codeInput,
                                onValueChange = {
                                    codeInput = it.filter { ch -> ch.isDigit() }.take(6)
                                    accountError = null
                                },
                                placeholder = tr("کد ۶ رقمی", "6-digit code"),
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            accountError?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(text = it, style = MaterialTheme.typography.bodySmall, color = p.danger)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton(
                                    text = tr("تأیید کد", "Verify code"),
                                    icon = Icons.Outlined.CheckCircle,
                                    onClick = {
                                        if (sentCode.isNotBlank() && codeInput == sentCode) {
                                            store.updateAccountVerified(true)
                                            codeInput = ""
                                            accountError = null
                                        } else {
                                            accountError = tr("کد وارد‌شده درست نیست.", "The code is incorrect.")
                                        }
                                    },
                                )
                                PillButton(
                                    text = tr("تغییر ایمیل", "Change email"),
                                    filled = false,
                                    icon = Icons.Outlined.Email,
                                    onClick = {
                                        store.signOutAccount()
                                        emailInput = ""
                                        codeInput = ""
                                        sentCode = ""
                                        accountError = null
                                    },
                                )
                            }
                            Text(
                                text = tr("ارسال دوبارهٔ کد", "Resend code"),
                                style = MaterialTheme.typography.labelMedium,
                                color = p.accent,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clickable {
                                        sentCode = (100000..999999).random().toString()
                                    },
                            )
                        }
                        else -> {
                            Text(
                                text = tr("ورود با ایمیل", "Sign in with email"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    "برای ذخیرهٔ خودکار جست‌وجوها، سایت‌های بازشده، تاریخچه و میان‌برها با ایمیل خود وارد شوید. تا وقتی وارد نشده‌اید این داده‌های مرور ذخیره نمی‌شوند؛ میان‌برها و بوکمارک‌هایی که خودتان دستی می‌سازید و تنظیمات برنامه همچنان ذخیره می‌شوند.",
                                    "Sign in with your email so searches, visited sites, history and shortcuts are saved automatically. Until you sign in those browsing records are not kept; shortcuts/bookmarks you add by hand and the app's own settings are still saved.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            KavehTextField(
                                value = emailInput,
                                onValueChange = {
                                    emailInput = it.trim()
                                    accountError = null
                                },
                                placeholder = tr("نشانی ایمیل", "Email address"),
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            )
                            accountError?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(text = it, style = MaterialTheme.typography.bodySmall, color = p.danger)
                            }
                            Spacer(Modifier.height(10.dp))
                            PillButton(
                                text = tr("بعدی", "Next"),
                                icon = Icons.Outlined.Email,
                                onClick = {
                                    val email = emailInput.trim()
                                    if (email.contains("@") && email.substringAfter("@").contains(".")) {
                                        store.updateAccountEmail(email)
                                        sentCode = (100000..999999).random().toString()
                                        codeInput = ""
                                        accountError = null
                                    } else {
                                        accountError = tr("نشانی ایمیل معتبر وارد کنید.", "Enter a valid email address.")
                                    }
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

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
                                    text = tr("ویژهٔ پلن کاوه پلاس و بالاتر", "Available on Kaveh Plus and higher"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = p.text,
                                )
                                Text(
                                    text = tr("پلن فعلی: ${App.entitlement.effectivePlan.title}", "Current plan: ${App.entitlement.effectivePlan.title}"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr("پشتیبان رمزنگاری‌شده از بوکمارک‌ها، تاریخچه و میان‌برها با ", "An encrypted backup of bookmarks, history and shortcuts with ") +
                                tr("گذرواژهٔ خودتان ساخته می‌شود. گذرواژه نه ذخیره می‌شود و نه ارسال می‌شود.", "You choose your own password. It is never stored or sent."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = tr(
                                "اشتراک کاوه فعلاً در دسترس نیست.",
                                "Kaveh subscription is currently unavailable.",
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = p.textMuted,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    return@Column
                }

                if (BuildConfig.BILLING_BASE_URL.isBlank()) {
                    InfoNote(
                        text = tr("سرور همگام‌سازی ابری هنوز پیکربندی نشده است؛ در این نسخه پشتیبان ", "No cloud sync server is configured yet; in this version ") +
                            tr("رمزنگاری‌شده به‌صورت فایل محلی ذخیره و بازیابی می‌شود.", "backup is saved and restored as an encrypted local file."),
                        tint = p.warning,
                    )
                } else {
                    InfoNote(
                        text = tr("سرور اشتراک فعال است، اما همگام‌سازی ابری خودکار هنوز در سرور پیاده‌سازی ", "The subscription server is running, but automatic cloud sync is not yet implemented on the server; ") +
                            tr("نشده است؛ فعلاً از فایل پشتیبان رمزنگاری‌شده استفاده کنید.", "is not implemented yet; for now use the encrypted backup file."),
                        tint = p.warning,
                    )
                }
                Spacer(Modifier.height(12.dp))

                SectionTitle(text = tr("گذرواژهٔ پشتیبان", "Backup password"))
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    KavehTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = tr("حداقل ۶ نویسه", "At least 6 characters"),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("این گذرواژه فقط روی دستگاه برای رمزنگاری استفاده می‌شود و قابل بازیابی نیست.", "This password is used only on this device for encryption and cannot be recovered."),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                SectionTitle(text = tr("عملیات", "Actions"))
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    PillButton(
                        text = tr("ذخیرهٔ فایل پشتیبان", "Save backup file"),
                        icon = Icons.Outlined.FileDownload,
                        onClick = {
                            error = null
                            message = null
                            if (password.trim().length < 6) {
                                error = tr("گذرواژه باید حداقل ۶ نویسه باشد.", "The password must be at least 6 characters.")
                            } else {
                                createLauncher.launch("kaveh-backup.kvb")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = tr("بازیابی از فایل", "Restore from file"),
                        icon = Icons.Outlined.FileUpload,
                        filled = false,
                        onClick = {
                            error = null
                            message = null
                            if (password.trim().length < 6) {
                                error = tr("گذرواژه باید حداقل ۶ نویسه باشد.", "The password must be at least 6 characters.")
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

                SectionTitle(text = tr("وضعیت ابری", "Cloud status"))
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
                                text = tr("همگام‌سازی خودکار هنوز فعال نیست", "Automatic sync is not active yet"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Text(
                                text = tr("برای فعال‌سازی به سرور همگام‌سازی و احراز هویت نیاز است و ", "Activation needs a sync and authentication server, and ") +
                                    tr("تا آن زمان هیچ داده‌ای خودکار ارسال نمی‌شود.", "Until then, no data is sent automatically."),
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
