package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.ui.input.pointer.pointerInput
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
import ir.kaveh.browser.ui.components.backdropTextShadow
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.util.Support

@Composable
fun SettingsScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var addingEngine by remember { mutableStateOf(false) }
    var engineOpen by remember { mutableStateOf(false) }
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
                    // مثل کروم: فقط موتور فعلی دیده می‌شود و با زدن روی آن لیست موتورها باز می‌شود.
                    val currentEngine = store.allEngines().firstOrNull { it.id == store.searchEngineId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                engineOpen = !engineOpen
                                if (!engineOpen) {
                                    addingEngine = false
                                    engineError = null
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = currentEngine?.name?.trim()?.take(1)?.ifEmpty { "?" } ?: "?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.accent,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentEngine?.name ?: tr("انتخاب موتور", "Choose engine"),
                                style = MaterialTheme.typography.bodyLarge,
                                color = p.text,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("موتور جست‌وجوی فعلی", "Current search engine"),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                        Icon(
                            imageVector = if (engineOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (engineOpen) {
                                tr("بستن فهرست", "Close list")
                            } else {
                                tr("باز کردن فهرست", "Open list")
                            },
                            tint = p.textMuted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    if (engineOpen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp)
                                .padding(bottom = 4.dp),
                        ) {
                            store.allEngines().forEach { engine ->
                                EngineRow(
                                    engine = engine,
                                    selected = store.searchEngineId == engine.id,
                                    custom = engine.id.startsWith("custom-"),
                                    onSelect = {
                                        store.setSearchEngine(engine.id)
                                        engineOpen = false
                                    },
                                    onDelete = if (engine.id.startsWith("custom-")) {
                                        { store.removeCustomSearchEngine(engine.id) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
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
                            text = if (addingEngine) {
                                tr("بستن فرم", "Close form")
                            } else {
                                tr("افزودن موتور جست‌وجو", "Add search engine")
                            },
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
                                placeholder = tr("نام موتور (مثلاً جست‌وجوی من)", "Engine name (e.g. My search)"),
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
                                text = tr(
                                    "نشانی جست‌وجوی سایت را وارد کنید و به‌جای عبارت جست‌وجو %s بگذارید. " +
                                        tr("اگر %s نگذارید، به انتهای نشانی اضافه می‌شود.", "If you leave out %s, the query is appended to the end of the address."),
                                    "Enter the site's search address and put %s where the query goes. " +
                                        "If you leave %s out, it is appended to the address.",
                                ),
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
                                    text = tr("افزودن و انتخاب", "Add and select"),
                                    onClick = {
                                        val added = store.addCustomSearchEngine(engineName, engineTemplate)
                                        if (added == null) {
                                            engineError = tr(
                                                "نشانی واردشده معتبر نیست. نمونه: https://example.com/search?q=%s",
                                                "The address is not valid. Example: https://example.com/search?q=%s",
                                            )
                                        } else {
                                            engineName = ""
                                            engineTemplate = ""
                                            engineError = null
                                            addingEngine = false
                                            Toast.makeText(
                                                context,
                                                tr(
                                                    "موتور «${added.name}» اضافه و انتخاب شد.",
                                                    "Engine \"${added.name}\" was added and selected.",
                                                ),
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
                    text = tr(
                        "موتور فعال: ${store.searchEngine().name}",
                        "Active engine: ${store.searchEngine().name}",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )

                // ------------------------------------------------------------ privacy
                SectionTitle(text = tr("حریم خصوصی و مرور", "Privacy and browsing"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    SwitchRow(
                        title = tr("مسدودکردن کوکی‌های شخص ثالث", "Block third-party cookies"),
                        subtitle = tr(
                            "کوکی‌های سایت‌های دیگر مسدود می‌شوند تا ردیابی بین‌سایتی کم شود",
                            "Blocks cookies from other sites to reduce cross-site tracking",
                        ),
                        checked = store.blockThirdPartyCookies,
                        onCheckedChange = {
                            store.updateBlockThirdPartyCookies(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = tr("تیره‌کردن صفحات وب", "Darken web pages"),
                        subtitle = tr(
                            "سایت‌های روشن در حالت تیره نمایش داده می‌شوند",
                            "Shows light sites in a dark theme",
                        ),
                        checked = store.darkPages,
                        onCheckedChange = {
                            store.updateDarkPages(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = tr("ذخیرهٔ تاریخچه", "Save history"),
                        checked = store.saveHistory,
                        onCheckedChange = { store.updateSaveHistory(it) },
                    )
                    SwitchRow(
                        title = tr("پاک‌کردن هنگام خروج", "Clear on exit"),
                        subtitle = tr(
                            "با بستن کامل برنامه، داده‌های مرور و تاریخچه پاک می‌شوند",
                            "Browsing data and history are cleared when the app is fully closed",
                        ),
                        checked = store.clearOnExit,
                        onCheckedChange = { store.updateClearOnExit(it) },
                    )
                    SwitchRow(
                        title = tr("کاهش مصرف داده", "Data saver"),
                        subtitle = tr(
                            "تصاویر به‌صورت خودکار بارگذاری نمی‌شوند",
                            "Images are not loaded automatically",
                        ),
                        checked = store.dataSaver,
                        onCheckedChange = {
                            store.updateDataSaver(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = tr("حالت دسکتاپ", "Desktop mode"),
                        subtitle = tr("نمایش سایت‌ها با نمای رایانه", "Show sites in desktop layout"),
                        checked = store.desktopMode,
                        onCheckedChange = {
                            store.updateDesktopMode(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Delete,
                        title = tr("پاک‌کردن داده‌های مرور", "Clear browsing data"),
                        subtitle = tr("کوکی‌ها، حافظهٔ سایت و تاریخچه", "Cookies, site storage and history"),
                        tint = p.danger,
                        onClick = {
                            tabs.closeAllAndClear()
                            store.clearAllBrowsingData()
                            Toast.makeText(
                                context,
                                tr("داده‌های مرور پاک شد.", "Browsing data cleared."),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }

                // ------------------------------------------------------------ privacy report
                SectionTitle(text = tr("گزارش حریم خصوصی", "Privacy report"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = tr(
                            "آمار زیر فقط روی همین دستگاه نگه داشته می‌شود و جایی ارسال نمی‌شود.",
                            "These statistics are kept only on this device and are never sent anywhere.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    PrivacyStatRow(
                        tr("تبلیغ و ردیاب مسدودشده در این نشست", "Ads and trackers blocked this session"),
                        tabs.blockedAds.toLong(),
                    )
                    PrivacyStatRow(
                        tr("کل مسدودشده از ابتدای نصب", "Total blocked since install"),
                        store.blockedTotal,
                    )
                    PrivacyStatRow(
                        tr("مسدودشده امروز", "Blocked today"),
                        store.blockedToday,
                    )
                    PrivacyStatRow(tr("بوکمارک‌های ذخیره‌شده", "Saved bookmarks"), store.bookmarks.size.toLong())
                    PrivacyStatRow(tr("بازدیدهای تاریخچه", "History visits"), store.history.size.toLong())
                    PrivacyStatRow(tr("موارد فهرست خواندن", "Reading-list items"), store.readingList.size.toLong())
                    PrivacyStatRow(tr("دانلودها", "Downloads"), store.downloads.size.toLong())
                    Spacer(Modifier.height(8.dp))
                    ActionRow(
                        icon = Icons.Outlined.Shield,
                        title = tr("آمار کامل مسدودسازی", "Full blocking statistics"),
                        subtitle = tr(
                            "نمایش جزئیات تبلیغات و ردیاب‌های مسدودشده",
                            "See the breakdown of blocked ads and trackers",
                        ),
                        onClick = { nav.go(KavehScreen.AD_BLOCK_STATS) },
                    )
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
                        text = tr(
                            "وقتی روی یک پیوند در صفحه نگه دارید، منوی اختصاصی کاوه باز می‌شود: " +
                                tr("باز کردن در زبانهٔ جدید، ناشناس، گروه یا تودرتو، کپی نشانی و نوشتار، ", "Open in a new, private, grouped or nested tab, copy address and text, ") +
                                tr("دانلود، فهرست خواندن، بوکمارک و اشتراک‌گذاری. گزینه‌های زیر این منو را ", "download, reading list, bookmark and share. The options below customize this menu ") +
                                tr("شخصی‌سازی می‌کنند.", "customize them."),
                            "Long-press a link to open Kaveh's own link menu: open in a new, private, " +
                                "grouped or nested tab, copy the address and text, download, add to the " +
                                "reading list or bookmarks, and share. The options below tune that menu.",
                        ),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    SwitchRow(
                        title = tr("پیش‌نمایش صفحه در منو", "Page preview in the menu"),
                        subtitle = tr(
                            "عنوان و توضیح کوتاه صفحه پیش از باز شدن نمایش داده می‌شود",
                            "Shows the page title and a short description before opening",
                        ),
                        checked = store.linkMenuPreview,
                        onCheckedChange = { store.updateLinkMenuPreview(it) },
                    )
                    SwitchRow(
                        title = tr("گزینه‌های تصویر پیوند", "Image options for links"),
                        subtitle = tr(
                            "ذخیره، کپی نشانی و باز کردن تصویری که پیوند روی آن است",
                            "Save, copy the address of, or open the image behind a link",
                        ),
                        checked = store.linkMenuImageActions,
                        onCheckedChange = { store.updateLinkMenuImageActions(it) },
                    )
                    SwitchRow(
                        title = tr("باز کردن در پس‌زمینه", "Open in background"),
                        subtitle = tr(
                            "پیوند بدون تغییر زبانهٔ فعلی در زبانهٔ تازه بارگذاری می‌شود",
                            "Opens the link in a new tab without leaving the current one",
                        ),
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
                            subtitle = tr(
                                "قفل برنامه با رمز عددی ۴ تا ۸ رقمی، همراه با اثر انگشت",
                                "Lock the app with a 4 to 8 character password, plus fingerprint",
                            ),
                            onClick = { openPinDialog("set") },
                        )
                    } else {
                        SwitchRow(
                            title = tr("باز کردن با اثر انگشت", "Unlock with fingerprint"),
                            subtitle = if (canBiometric) {
                                tr(
                                    "با حسگر اثر انگشت دستگاه قفل را باز کنید",
                                    "Use this device's fingerprint sensor to unlock",
                                )
                            } else {
                                tr(
                                    "اثر انگشت روی این دستگاه در دسترس نیست",
                                    "Fingerprint is not available on this device",
                                )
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
                                        Toast.makeText(
                                            context,
                                            tr("ورود با اثر انگشت فعال شد.", "Fingerprint unlock enabled."),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                } else {
                                    store.updateBiometricEnabled(false)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        SwitchRow(
                            title = tr("قفل تب‌های ناشناس", "Lock private tabs"),
                            subtitle = tr(
                                "برای دیدن تب ناشناس، رمز یا اثر انگشت پرسیده می‌شود",
                                "Ask for the password or fingerprint before showing a private tab",
                            ),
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
                            subtitle = tr("رمز فعلی و سپس رمز جدید", "Current password, then the new one"),
                            onClick = { openPinDialog("change") },
                        )
                        ActionRow(
                            icon = Icons.Outlined.LockOpen,
                            title = tr("غیرفعال‌سازی قفل", "Disable lock"),
                            subtitle = tr(
                                "برای غیرفعال‌سازی، رمز فعلی پرسیده می‌شود",
                                "The current password is asked before turning the lock off",
                            ),
                            tint = p.danger,
                            onClick = { openPinDialog("disable") },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr(
                        "رمز فقط به‌صورت هش PBKDF2 روی همین دستگاه ذخیره می‌شود و پس از رفتن " +
                            tr("برنامه به پس‌زمینه دوباره قفل فعال می‌شود.", "the app goes to the background, the lock is re-engaged."),
                        "The password is stored only as a PBKDF2 hash on this device, and the lock " +
                            "re-engages when the app goes to the background.",
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(shadow = backdropTextShadow()),
                    color = p.backdropTextMuted,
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
                        subtitle = tr(
                            "پیش‌تنظیم‌ها، رنگ‌ها، پس‌زمینه و فونت",
                            "Presets, colors, backgrounds and font",
                        ),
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
                        subtitle = tr("${store.downloads.size} فایل", "${store.downloads.size} files"),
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
                        subtitle = tr(
                            "پروفایل فعال: ${store.profiles.firstOrNull { it.id == store.activeProfileId }?.name ?: "پیش‌فرض"}",
                            "Active profile: ${store.profiles.firstOrNull { it.id == store.activeProfileId }?.name ?: "Default"}",
                        ),
                        onClick = { nav.go(KavehScreen.PROFILES) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Shield,
                        title = tr("کنترل والدین", "Parental controls"),
                        subtitle = if (App.parental.isActive) {
                            tr("فیلتر فعال است", "Filter is active")
                        } else {
                            tr("فیلتر و قفل PIN", "Filter and PIN lock")
                        },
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
                        subtitle = tr("خلاصه، پرسش و ترجمه", "Summaries, questions and translation"),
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
                        icon = Icons.Outlined.Star,
                        title = tr("اشتراک کاوه", "Kaveh subscription"),
                        subtitle = tr("پلن فعلی: ${App.entitlement.effectivePlan.title}", "Current plan: ${App.entitlement.effectivePlan.title}"),
                        onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                    )
                }

                // -------------------------------------------- about & support (merged)
                SectionTitle(text = tr("درباره و پشتیبانی", "About and support"))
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

                Spacer(Modifier.height(10.dp))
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
                                text = tr("کاوه — مرورگر وب اندروید", "Kaveh — Android web browser"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            Text(
                                text = tr(
                                    "نسخهٔ ${BuildConfig.VERSION_NAME}",
                                    "Version ${BuildConfig.VERSION_NAME}",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(
                            "کاوه یک مرورگر وب سریع، امن و فارسی‌زبان برای اندروید است که با ظاهری " +
                                tr("تمیز و راست‌به‌چپ ساخته شده تا وب‌گردی روزمره را ساده و لذت‌بخش کند.", "clean right-to-left interface to make everyday browsing simple and enjoyable."),
                            "Kaveh is a fast, secure Android web browser built with a clean right-to-left " +
                                "design that makes everyday browsing simple and enjoyable.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr(
                            "در کاوه می‌توانید تب‌ها را در گروه‌ها سازمان‌دهی کنید، در تب‌های ناشناس " +
                                tr("بدون ثبت تاریخچه بگردید، تبلیغات و ردیاب‌ها را مسدود کنید، صفحات را به ", "without saving history, block ads and trackers, add pages to ") +
                                tr("فهرست خواندن و بوکمارک اضافه کنید، از هوش کاوه برای خلاصه و ترجمه کمک ", "add to your reading list and bookmarks, ") +
                                tr("بگیرید و ظاهر و فونت مرورگر را دلخواه خود تغییر دهید. همهٔ داده‌های شما ", "get help from Kaveh AI, and customize the browser's look and font. All your data ") +
                                tr("روی دستگاه خودتان می‌ماند و حریم خصوصی‌تان محفوظ است.", "stays on your own device and your privacy is protected."),
                            "In Kaveh you can organize tabs into groups, browse privately without keeping " +
                                "history, block ads and trackers, save pages to the reading list and bookmarks, " +
                                "use Kaveh AI for summaries and translation, and change the browser's look " +
                                "and font. All of your data stays on your own device.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )

                    Spacer(Modifier.height(18.dp))
                    // Hidden entry (not listed in any menu): double-tap this footer text, or
                    // triple-tap the heart, to open the hidden V2Ray/Xray server settings.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val openHidden = { nav.go(KavehScreen.HIDDEN_PROXY) }
                        fun doubleTap() = Modifier.pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { openHidden() })
                        }
                        Text(
                            text = tr("ساخته شده با ", "Made with "),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                            modifier = doubleTap(),
                        )
                        var heartTaps by remember { mutableStateOf(0) }
                        var heartLastTap by remember { mutableStateOf(0L) }
                        Text(
                            text = "❤️",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    val now = System.currentTimeMillis()
                                    if (now - heartLastTap > 1500L) heartTaps = 1 else heartTaps += 1
                                    heartLastTap = now
                                    if (heartTaps >= 3) {
                                        heartTaps = 0
                                        heartLastTap = 0L
                                        openHidden()
                                    }
                                })
                            },
                        )
                        Text(
                            text = tr(" توسط سیگنال مجازی", " by Signal Majazi"),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                            modifier = doubleTap(),
                        )
                    }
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
                                                pinError = tr(
                                                    "رمز باید بین ${PinHasher.MIN_LENGTH} تا " +
                                                        tr("${PinHasher.MAX_LENGTH} کاراکتر باشد.", "${PinHasher.MAX_LENGTH} characters."),
                                                    "The password must be ${PinHasher.MIN_LENGTH} to " +
                                                        "${PinHasher.MAX_LENGTH} characters long.",
                                                )
                                            }
                                            cleanNew != PinHasher.normalizeOrNull(pinConfirm) -> {
                                                pinError = tr(
                                                    "تکرار رمز با رمز جدید یکسان نیست.",
                                                    "The confirmation does not match the new password.",
                                                )
                                            }
                                            mode == "set" -> {
                                                store.setPin(cleanNew)
                                                AppLockState.unlock()
                                                pinMode = null
                                                Toast.makeText(
                                                    context,
                                                    tr("قفل فعال شد. رمز ذخیره شد.", "Lock enabled. Password saved."),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            else -> {
                                                if (store.changePin(pinCurrent, cleanNew)) {
                                                    AppLockState.unlock()
                                                    pinMode = null
                                                    Toast.makeText(
                                                        context,
                                                        tr("رمز تغییر کرد.", "Password changed."),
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
                                                tr("قفل غیرفعال شد.", "Lock disabled."),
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
                text = if (custom) tr("موتور سفارشی • $host", "Custom engine • $host") else host,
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
                    contentDescription = tr("حذف موتور سفارشی", "Remove custom engine"),
                    tint = p.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = tr("موتور فعال", "Active engine"),
                tint = p.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PrivacyStatRow(label: String, value: Long) {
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
            text = if (App.store.language == "en") value.toString() else JalaliDate.toPersianDigits(value.toString()),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = p.accent,
        )
    }
}
