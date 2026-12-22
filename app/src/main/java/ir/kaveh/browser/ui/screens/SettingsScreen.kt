package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.kaveh.browser.App
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.SearchEngine
import ir.kaveh.browser.security.AppLockState
import ir.kaveh.browser.security.BiometricAuth
import ir.kaveh.browser.security.PinHasher
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.util.Support

@Composable
fun SettingsScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val tor = App.tor
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var addingEngine by remember { mutableStateOf(false) }
    var engineName by remember { mutableStateOf("") }
    var engineTemplate by remember { mutableStateOf("") }
    var engineError by remember { mutableStateOf<String?>(null) }

    // Lock & security dialog state: null = closed, "set" | "change" | "disable"
    var pinMode by remember { mutableStateOf<String?>(null) }
    var pinCurrent by remember { mutableStateOf("") }
    var pinNew by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val canBiometric = remember { BiometricAuth.canAuthenticate(context) }
    // The support email stays hidden until the user taps the support button.
    var supportRevealed by remember { mutableStateOf(false) }

    fun openPinDialog(mode: String) {
        pinCurrent = ""
        pinNew = ""
        pinConfirm = ""
        pinError = null
        pinMode = mode
    }

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                tr("برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}", "No email app found; support address copied: ${Support.EMAIL}"),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(title = tr("تنظیمات", "Settings"), onBack = { nav.back() })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp),
            ) {
                // ------------------------------------------------------------ language
                SectionTitle(text = tr("زبان برنامه", "App language"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OptionChip(
                            text = tr("فارسی", "Persian"),
                            selected = store.language != "en",
                            onClick = { store.updateLanguage("fa") },
                        )
                        OptionChip(
                            text = "English",
                            selected = store.language == "en",
                            onClick = { store.updateLanguage("en") },
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = tr("راست‌به‌چپ", "RTL"),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(
                            "با انتخاب English همهٔ برچسب‌ها انگلیسی و چیدمان چپ‌به‌راست می‌شود.",
                            "Choosing فارسی switches every label back to Persian and flips the layout to RTL.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                // ------------------------------------------------------------ search engine
                SectionTitle(text = tr("موتور جست‌وجو", "Search engine"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    store.allEngines().forEach { engine ->
                        EngineRow(
                            engine = engine,
                            selected = store.searchEngineId == engine.id,
                            custom = engine.id.startsWith("custom-"),
                            onSelect = { store.setSearchEngine(engine.id) },
                            onDelete = if (engine.id.startsWith("custom-")) {
                                { store.removeCustomSearchEngine(engine.id) }
                            } else {
                                null
                            },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                addingEngine = !addingEngine
                                engineError = null
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (addingEngine) Icons.Outlined.Close else Icons.Outlined.Add,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (addingEngine) "بستن فرم" else tr("افزودن موتور جست‌وجو", "Add search engine"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = p.accent,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    if (addingEngine) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = 10.dp),
                        ) {
                            KavehTextField(
                                value = engineName,
                                onValueChange = {
                                    engineName = it
                                    engineError = null
                                },
                                placeholder = "نام موتور (مثلاً جست‌وجوی من)",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            KavehTextField(
                                value = engineTemplate,
                                onValueChange = {
                                    engineTemplate = it
                                    engineError = null
                                },
                                placeholder = "https://example.com/search?q=%s",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "نشانی جست‌وجوی سایت را وارد کنید و به‌جای عبارت جست‌وجو %s بگذارید. " +
                                    "اگر %s نگذارید، به انتهای نشانی اضافه می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                            val error = engineError
                            if (error != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.danger,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PillButton(
                                    text = "افزودن و انتخاب",
                                    onClick = {
                                        val added = store.addCustomSearchEngine(engineName, engineTemplate)
                                        if (added == null) {
                                            engineError = "نشانی واردشده معتبر نیست. نمونه: https://example.com/search?q=%s"
                                        } else {
                                            engineName = ""
                                            engineTemplate = ""
                                            engineError = null
                                            addingEngine = false
                                            Toast.makeText(
                                                context,
                                                "موتور «${added.name}» اضافه و انتخاب شد.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "موتور فعال: ${store.searchEngine().name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )

                // ------------------------------------------------------------ ads
                SectionTitle(text = tr("تبلیغات", "Ads"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    SwitchRow(
                        title = "نمایش جایگاه تبلیغات",
                        subtitle = "به‌صورت پیش‌فرض پنهان است. با روشن‌کردن، جایگاه تبلیغات در صفحهٔ اصلی " +
                            "و بالای نتایج جست‌وجو نمایش داده می‌شود.",
                        checked = store.adsEnabled,
                        onCheckedChange = { store.updateAdsEnabled(it) },
                    )
                }

                // ------------------------------------------------------------ privacy
                SectionTitle(text = tr("حریم خصوصی و مرور", "Privacy and browsing"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    SwitchRow(
                        title = "مسدودسازی تبلیغات و ردیاب‌ها",
                        subtitle = "بیش از ۳۰ هزار دامنهٔ تبلیغاتی مسدود می‌شود",
                        checked = store.adBlockEnabled,
                        onCheckedChange = { store.updateAdBlockEnabled(it) },
                    )
                    SwitchRow(
                        title = "مسدودکردن کوکی‌های شخص ثالث",
                        subtitle = "کوکی‌های سایت‌های دیگر مسدود می‌شوند تا ردیابی بین‌سایتی کم شود",
                        checked = store.blockThirdPartyCookies,
                        onCheckedChange = {
                            store.updateBlockThirdPartyCookies(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = "تیره‌کردن صفحات وب",
                        subtitle = "سایت‌های روشن در حالت تیره نمایش داده می‌شوند",
                        checked = store.darkPages,
                        onCheckedChange = {
                            store.updateDarkPages(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = "ذخیرهٔ تاریخچه",
                        checked = store.saveHistory,
                        onCheckedChange = { store.updateSaveHistory(it) },
                    )
                    SwitchRow(
                        title = "پاک‌کردن هنگام خروج",
                        subtitle = "با بستن کامل برنامه، داده‌های مرور و تاریخچه پاک می‌شوند",
                        checked = store.clearOnExit,
                        onCheckedChange = { store.updateClearOnExit(it) },
                    )
                    SwitchRow(
                        title = tr("کاهش مصرف داده", "Data saver"),
                        subtitle = "تصاویر به‌صورت خودکار بارگذاری نمی‌شوند",
                        checked = store.dataSaver,
                        onCheckedChange = {
                            store.updateDataSaver(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = tr("حالت دسکتاپ", "Desktop mode"),
                        subtitle = "نمایش سایت‌ها با نمای رایانه",
                        checked = store.desktopMode,
                        onCheckedChange = {
                            store.updateDesktopMode(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Delete,
                        title = "پاک‌کردن داده‌های مرور",
                        subtitle = "کوکی‌ها، حافظهٔ سایت و تاریخچه",
                        tint = p.danger,
                        onClick = {
                            tabs.closeAllAndClear()
                            store.clearHistory()
                            Toast.makeText(context, "داده‌های مرور پاک شد.", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                // ------------------------------------------------------------ privacy report
                SectionTitle(text = "گزارش حریم خصوصی")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "آمار زیر فقط روی همین دستگاه نگه داشته می‌شود و جایی ارسال نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    PrivacyStatRow("تبلیغ و ردیاب مسدودشده در این نشست", tabs.blockedAds)
                    PrivacyStatRow("بوکمارک‌های ذخیره‌شده", store.bookmarks.size)
                    PrivacyStatRow("بازدیدهای تاریخچه", store.history.size)
                    PrivacyStatRow("موارد فهرست خواندن", store.readingList.size)
                    PrivacyStatRow(tr("دانلودها", "Downloads"), store.downloads.size)
                }

                // ------------------------------------------------------------ link menu
                SectionTitle(text = tr("منوی پیوند", "Link menu"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    InfoNote(
                        text = "وقتی روی یک پیوند در صفحه نگه دارید، منوی اختصاصی کاوه باز می‌شود: " +
                            "باز کردن در زبانهٔ جدید، ناشناس، گروه یا تودرتو، کپی نشانی و نوشتار، " +
                            "دانلود، فهرست خواندن، بوکمارک و اشتراک‌گذاری. گزینه‌های زیر این منو را " +
                            "شخصی‌سازی می‌کنند.",
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    SwitchRow(
                        title = "پیش‌نمایش صفحه در منو",
                        subtitle = "عنوان و توضیح کوتاه صفحه پیش از باز شدن نمایش داده می‌شود",
                        checked = store.linkMenuPreview,
                        onCheckedChange = { store.updateLinkMenuPreview(it) },
                    )
                    SwitchRow(
                        title = "گزینه‌های تصویر پیوند",
                        subtitle = "ذخیره، کپی نشانی و باز کردن تصویری که پیوند روی آن است",
                        checked = store.linkMenuImageActions,
                        onCheckedChange = { store.updateLinkMenuImageActions(it) },
                    )
                    SwitchRow(
                        title = tr("باز کردن در پس‌زمینه", "Open in background"),
                        subtitle = "پیوند بدون تغییر زبانهٔ فعلی در زبانهٔ تازه بارگذاری می‌شود",
                        checked = store.linkMenuOpenInBackground,
                        onCheckedChange = { store.updateLinkMenuOpenInBackground(it) },
                    )
                }

                // ------------------------------------------------------------ lock & security
                SectionTitle(text = tr("قفل و امنیت", "Lock and security"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    if (!store.lockEnabled) {
                        ActionRow(
                            icon = Icons.Outlined.Lock,
                            title = tr("تنظیم رمز عبور", "Set password"),
                            subtitle = "قفل برنامه با رمز عددی ۴ تا ۸ رقمی، همراه با اثر انگشت",
                            onClick = { openPinDialog("set") },
                        )
                    } else {
                        SwitchRow(
                            title = "باز کردن با اثر انگشت",
                            subtitle = if (canBiometric) {
                                "با حسگر اثر انگشت دستگاه قفل را باز کنید"
                            } else {
                                "اثر انگشت روی این دستگاه در دسترس نیست"
                            },
                            checked = store.biometricEnabled,
                            onCheckedChange = { value ->
                                if (value) {
                                    if (!canBiometric) {
                                        Toast.makeText(
                                            context,
                                            tr("اثر انگشت روی این دستگاه در دسترس نیست؛ از رمز استفاده کنید.", "Fingerprint is not available on this device; use your password."),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        store.updateBiometricEnabled(true)
                                        Toast.makeText(context, "ورود با اثر انگشت فعال شد.", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    store.updateBiometricEnabled(false)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        SwitchRow(
                            title = "قفل تب‌های ناشناس",
                            subtitle = "برای دیدن تب ناشناس، رمز یا اثر انگشت پرسیده می‌شود",
                            checked = store.lockPrivateTabs,
                            onCheckedChange = { value ->
                                AppLockState.resetPrivate()
                                store.updateLockPrivateTabs(value)
                            },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        ActionRow(
                            icon = Icons.Outlined.Lock,
                            title = tr("تغییر رمز", "Change password"),
                            subtitle = "رمز فعلی و سپس رمز جدید",
                            onClick = { openPinDialog("change") },
                        )
                        ActionRow(
                            icon = Icons.Outlined.LockOpen,
                            title = tr("غیرفعال‌سازی قفل", "Disable lock"),
                            subtitle = "برای غیرفعال‌سازی، رمز فعلی پرسیده می‌شود",
                            tint = p.danger,
                            onClick = { openPinDialog("disable") },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "رمز فقط به‌صورت هش PBKDF2 روی همین دستگاه ذخیره می‌شود و پس از رفتن " +
                        "برنامه به پس‌زمینه دوباره قفل فعال می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )

                // ------------------------------------------------------------ personalization
                SectionTitle(text = tr("شخصی‌سازی", "Personalization"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    ActionRow(
                        icon = Icons.Outlined.Palette,
                        title = tr("ظاهر و تم", "Appearance and theme"),
                        subtitle = "پیش‌تنظیم‌ها، رنگ‌ها، پس‌زمینه و فونت",
                        onClick = { nav.go(KavehScreen.APPEARANCE) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Star,
                        title = tr("بوکمارک‌ها", "Bookmarks"),
                        subtitle = tr("${store.bookmarks.size} مورد", "${store.bookmarks.size} items"),
                        onClick = { nav.go(KavehScreen.BOOKMARKS) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.History,
                        title = tr("تاریخچه", "History"),
                        subtitle = tr("${store.history.size} بازدید", "${store.history.size} visits"),
                        onClick = { nav.go(KavehScreen.HISTORY) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Download,
                        title = tr("دانلودها", "Downloads"),
                        subtitle = "${store.downloads.size} فایل",
                        onClick = { nav.go(KavehScreen.DOWNLOADS) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.MenuBook,
                        title = tr("فهرست خواندن", "Reading list"),
                        subtitle = tr("${store.readingList.size} مورد برای خواندن بعدی", "${store.readingList.size} items to read later"),
                        onClick = { nav.go(KavehScreen.READING_LIST) },
                    )
                }

                // ------------------------------------------------------------ Kaveh & family
                SectionTitle(text = tr("کاوه و خانواده", "Kaveh and family"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    ActionRow(
                        icon = Icons.Outlined.Person,
                        title = tr("پروفایل‌ها", "Profiles"),
                        subtitle = "پروفایل فعال: ${store.profiles.firstOrNull { it.id == store.activeProfileId }?.name ?: "پیش‌فرض"}",
                        onClick = { nav.go(KavehScreen.PROFILES) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Shield,
                        title = tr("کنترل والدین", "Parental controls"),
                        subtitle = if (App.parental.isActive) tr("فیلتر فعال است", "Filter is active") else "فیلتر و قفل PIN",
                        onClick = { nav.go(KavehScreen.PARENTAL) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Sync,
                        title = tr("پشتیبان و همگام‌سازی", "Backup and sync"),
                        subtitle = tr("پشتیبان رمزنگاری‌شدهٔ محلی", "Local encrypted backup"),
                        onClick = { nav.go(KavehScreen.SYNC) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = tr("هوش کاوه", "Kaveh AI"),
                        subtitle = "خلاصه، پرسش و ترجمه",
                        onClick = { nav.go(KavehScreen.AI) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Email,
                        title = tr("حساب کاربری و ایمیل", "Account and email"),
                        subtitle = if (store.accountEmail.isNotBlank()) {
                            store.accountEmail
                        } else {
                            tr("ورود با ایمیل و همگام‌سازی", "Sign in with email and sync")
                        },
                        onClick = { nav.go(KavehScreen.SYNC) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Tune,
                        title = tr("پنل مدیریت", "Admin panel"),
                        subtitle = tr("تبلیغات، هوش مصنوعی، آمار و کاربران", "Ads, AI, stats and users"),
                        onClick = { nav.go(KavehScreen.ADMIN) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Star,
                        title = tr("اشتراک کاوه", "Kaveh subscription"),
                        subtitle = tr("پلن فعلی: ${App.entitlement.effectivePlan.title}", "Current plan: ${App.entitlement.effectivePlan.title}"),
                        onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                    )
                }

                // ------------------------------------------------------------ Tor space
                SectionTitle(text = tr("فضای ویژه", "Special space"))
                if (tor.unlocked) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        strong = true,
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        ActionRow(
                            icon = Icons.Outlined.Shield,
                            title = tr("فضای تور", "Tor space"),
                            subtitle = "وضعیت: ${torStatusLabel(tor.power)}",
                            onClick = { nav.go(KavehScreen.TOR_SPACE) },
                        )
                    }
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        strong = true,
                        onClick = { nav.go(KavehScreen.TOR_GATE) },
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.glass),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "فعال‌سازی فضای ویژه",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = p.text,
                                )
                                Text(
                                    text = "یک فضای جداگانه و محافظت‌شده برای مرور؛ اختیاری و فقط با تأیید شما.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = null,
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // ------------------------------------------------------------ support
                SectionTitle(text = tr("پشتیبانی", "Support"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SupportAgent,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("پشتیبانی کاوه", "Kaveh support"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = p.text,
                            )
                            Text(
                                text = tr(
                                    "برای گزارش مشکل یا پیشنهاد، دکمهٔ زیر را بزنید.",
                                    "Tap the button below to report a problem or send a suggestion.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!supportRevealed) {
                        PillButton(
                            text = tr("تماس با پشتیبانی", "Contact support"),
                            icon = Icons.Outlined.SupportAgent,
                            onClick = { supportRevealed = true },
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.glass)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MailOutline,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = Support.EMAIL,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PillButton(
                                text = tr("ارسال ایمیل", "Send email"),
                                icon = Icons.Outlined.MailOutline,
                                onClick = { openSupport() },
                            )
                            PillButton(
                                text = tr("کپی نشانی", "Copy address"),
                                filled = false,
                                icon = Icons.Outlined.ContentCopy,
                                onClick = {
                                    val copied = Support.copyEmail(context)
                                    Toast.makeText(
                                        context,
                                        if (copied) {
                                            tr("نشانی پشتیبانی کپی شد.", "Support address copied.")
                                        } else {
                                            tr("کپی نشانی ممکن نشد.", "Could not copy the address.")
                                        },
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        }
                    }
                }

                // ------------------------------------------------------------ about
                SectionTitle(text = tr("دربارهٔ کاوه", "About Kaveh"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KavehLogo(40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "کاوه — مرورگر وب اندروید",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Text(
                                text = "نسخهٔ ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "کاوه یک مرورگر وب سریع، امن و فارسی‌زبان برای اندروید است که با ظاهری " +
                            "تمیز و راست‌به‌چپ ساخته شده تا وب‌گردی روزمره را ساده و لذت‌بخش کند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "در کاوه می‌توانید تب‌ها را در گروه‌ها سازمان‌دهی کنید، در تب‌های ناشناس " +
                            "بدون ثبت تاریخچه بگردید، تبلیغات و ردیاب‌ها را مسدود کنید، صفحات را به " +
                            "فهرست خواندن و بوکمارک اضافه کنید، از هوش کاوه برای خلاصه و ترجمه کمک " +
                            "بگیرید و ظاهر و فونت مرورگر را دلخواه خود تغییر دهید. همهٔ داده‌های شما " +
                            "روی دستگاه خودتان می‌ماند و حریم خصوصی‌تان محفوظ است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }

        // ---------------------------------------------------------------- PIN dialog
        pinMode?.let { mode ->
            Dialog(onDismissRequest = { pinMode = null }) {
                val cardShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(p.glassStrong)
                        .padding(18.dp),
                ) {
                    val title = when (mode) {
                        "set" -> tr("تنظیم رمز عبور", "Set password")
                        "change" -> tr("تغییر رمز عبور", "Change password")
                        else -> tr("غیرفعال‌سازی قفل", "Disable lock")
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = p.text,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "رمز ${PinHasher.MIN_LENGTH} تا ${PinHasher.MAX_LENGTH} کاراکتری وارد کنید؛ عدد، حرف یا هر نمادی مجاز است.",
                            "Enter a password of ${PinHasher.MIN_LENGTH} to ${PinHasher.MAX_LENGTH} characters; digits, letters and symbols are all allowed.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(12.dp))
                    val numberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password)
                    if (mode == "change" || mode == "disable") {
                        KavehTextField(
                            value = pinCurrent,
                            onValueChange = {
                                pinCurrent = it
                                pinError = null
                            },
                            placeholder = tr("رمز فعلی", "Current password"),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = numberKeyboard,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (mode != "disable") {
                        KavehTextField(
                            value = pinNew,
                            onValueChange = {
                                pinNew = it
                                pinError = null
                            },
                            placeholder = tr("رمز جدید", "New password"),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = numberKeyboard,
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = pinConfirm,
                            onValueChange = {
                                pinConfirm = it
                                pinError = null
                            },
                            placeholder = tr("تکرار رمز جدید", "Repeat new password"),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = numberKeyboard,
                        )
                    }
                    val message = pinError
                    if (message != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.danger,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillButton(
                            text = when (mode) {
                                "set" -> tr("فعال‌سازی قفل", "Enable lock")
                                "change" -> tr("تغییر رمز", "Change password")
                                else -> tr("غیرفعال‌سازی", "Disable")
                            },
                            onClick = {
                                when (mode) {
                                    "set", "change" -> {
                                        val cleanNew = PinHasher.normalizeOrNull(pinNew)
                                        when {
                                            cleanNew == null -> {
                                                pinError = "رمز باید بین ${PinHasher.MIN_LENGTH} تا " +
                                                    "${PinHasher.MAX_LENGTH} رقم باشد."
                                            }
                                            cleanNew != PinHasher.normalizeOrNull(pinConfirm) -> {
                                                pinError = "تکرار رمز با رمز جدید یکسان نیست."
                                            }
                                            mode == "set" -> {
                                                store.setPin(cleanNew)
                                                AppLockState.unlock()
                                                pinMode = null
                                                Toast.makeText(
                                                    context,
                                                    "قفل فعال شد. رمز ذخیره شد.",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            else -> {
                                                if (store.changePin(pinCurrent, cleanNew)) {
                                                    AppLockState.unlock()
                                                    pinMode = null
                                                    Toast.makeText(
                                                        context,
                                                        "رمز تغییر کرد.",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                } else {
                                                    pinError = tr("رمز فعلی نادرست است.", "The current password is wrong.")
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        if (store.disableLock(pinCurrent)) {
                                            AppLockState.lock()
                                            pinMode = null
                                            Toast.makeText(
                                                context,
                                                "قفل غیرفعال شد.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            pinError = tr("رمز فعلی نادرست است.", "The current password is wrong.")
                                        }
                                    }
                                }
                            },
                        )
                        PillButton(
                            text = tr("انصراف", "Cancel"),
                            filled = false,
                            onClick = { pinMode = null },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineRow(
    engine: SearchEngine,
    selected: Boolean,
    custom: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val p = LocalKavehPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) p.accent.copy(alpha = 0.12f) else p.glass),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(19.dp),
                )
            } else {
                Text(
                    text = engine.name.trim().take(1).ifEmpty { "?" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = p.textMuted,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = engine.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = p.text,
            )
            val host = remember(engine.searchUrl) { UrlUtils.hostOf(engine.searchUrl.replace("%s", "q")) }
                ?: engine.homeUrl
            Text(
                text = if (custom) "موتور سفارشی • $host" else host,
                style = MaterialTheme.typography.labelSmall,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "حذف موتور سفارشی",
                    tint = p.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "موتور فعال",
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

internal fun torStatusLabel(power: TorPower): String = when (power) {
    TorPower.OFF -> tr("خاموش", "Off")
    TorPower.CONNECTING -> tr("در حال اتصال…", "Connecting…")
    TorPower.CONNECTED -> tr("متصل", "Connected")
    TorPower.ERROR -> tr("خطا", "Error")
}

@Composable
private fun PrivacyStatRow(label: String, value: Int) {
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
            color = p.text,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = JalaliDate.toPersianDigits(value.toString()),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = p.accent,
        )
    }
}
