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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.browser.UrlUtils
import ir.kaveh.browser.data.SearchEngine
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.theme.LocalKavehPalette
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

    fun openSupport() {
        if (!Support.openEmail(context)) {
            Toast.makeText(
                context,
                "برنامهٔ ایمیل پیدا نشد؛ نشانی پشتیبانی کپی شد: ${Support.EMAIL}",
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
            ScreenTopBar(title = "تنظیمات", onBack = { nav.back() })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp),
            ) {
                // ------------------------------------------------------------ search engine
                SectionTitle(text = "موتور جست‌وجو")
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
                            text = if (addingEngine) "بستن فرم" else "افزودن موتور جست‌وجو",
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
                SectionTitle(text = "تبلیغات")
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
                SectionTitle(text = "حریم خصوصی و مرور")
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
                        title = "کاهش مصرف داده",
                        subtitle = "تصاویر به‌صورت خودکار بارگذاری نمی‌شوند",
                        checked = store.dataSaver,
                        onCheckedChange = {
                            store.updateDataSaver(it)
                            tabs.applySettingsToAll()
                        },
                    )
                    SwitchRow(
                        title = "حالت دسکتاپ",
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

                // ------------------------------------------------------------ personalization
                SectionTitle(text = "شخصی‌سازی")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    ActionRow(
                        icon = Icons.Outlined.Palette,
                        title = "ظاهر و تم",
                        subtitle = "پیش‌تنظیم‌ها، رنگ‌ها، پس‌زمینه و فونت",
                        onClick = { nav.go(KavehScreen.APPEARANCE) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Star,
                        title = "بوکمارک‌ها",
                        subtitle = "${store.bookmarks.size} مورد",
                        onClick = { nav.go(KavehScreen.BOOKMARKS) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.History,
                        title = "تاریخچه",
                        subtitle = "${store.history.size} بازدید",
                        onClick = { nav.go(KavehScreen.HISTORY) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Download,
                        title = "دانلودها",
                        subtitle = "${store.downloads.size} فایل",
                        onClick = { nav.go(KavehScreen.DOWNLOADS) },
                    )
                }

                // ------------------------------------------------------------ Kaveh & family
                SectionTitle(text = "کاوه و خانواده")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(6.dp),
                ) {
                    ActionRow(
                        icon = Icons.Outlined.Person,
                        title = "پروفایل‌ها",
                        subtitle = "پروفایل فعال: ${store.profiles.firstOrNull { it.id == store.activeProfileId }?.name ?: "پیش‌فرض"}",
                        onClick = { nav.go(KavehScreen.PROFILES) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Shield,
                        title = "کنترل والدین",
                        subtitle = if (App.parental.isActive) "فیلتر فعال است" else "فیلتر و قفل PIN",
                        onClick = { nav.go(KavehScreen.PARENTAL) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Sync,
                        title = "پشتیبان و همگام‌سازی",
                        subtitle = "پشتیبان رمزنگاری‌شدهٔ محلی",
                        onClick = { nav.go(KavehScreen.SYNC) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "هوش کاوه",
                        subtitle = "خلاصه، پرسش و ترجمه",
                        onClick = { nav.go(KavehScreen.AI) },
                    )
                    ActionRow(
                        icon = Icons.Outlined.Star,
                        title = "اشتراک کاوه",
                        subtitle = "پلن فعلی: ${App.entitlement.effectivePlan.title}",
                        onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                    )
                }

                // ------------------------------------------------------------ Tor space
                SectionTitle(text = "فضای ویژه")
                if (tor.unlocked) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        strong = true,
                        contentPadding = PaddingValues(6.dp),
                    ) {
                        ActionRow(
                            icon = Icons.Outlined.Shield,
                            title = "فضای تور",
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
                SectionTitle(text = "پشتیبانی")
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
                                text = "پشتیبانی کاوه",
                                style = MaterialTheme.typography.bodyLarge,
                                color = p.text,
                            )
                            Text(
                                text = "برای گزارش مشکل یا پیشنهاد با ما در تماس باشید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "ارسال ایمیل",
                            icon = Icons.Outlined.MailOutline,
                            onClick = { openSupport() },
                        )
                        PillButton(
                            text = "کپی نشانی",
                            filled = false,
                            icon = Icons.Outlined.ContentCopy,
                            onClick = {
                                val copied = Support.copyEmail(context)
                                Toast.makeText(
                                    context,
                                    if (copied) "نشانی پشتیبانی کپی شد." else "کپی نشانی ممکن نشد.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                    }
                }

                // ------------------------------------------------------------ about
                SectionTitle(text = "دربارهٔ کاوه")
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
                        text = "صفحه‌ها با موتور WebView سیستم (Chromium) نمایش داده می‌شوند. " +
                            "بوکمارک‌ها، تاریخچه، میان‌برها و تنظیمات روی همین دستگاه ذخیره می‌شوند و " +
                            "جایی فرستاده نمی‌شوند؛ مگر خودتان قابلیت مبتنی بر سرور مثل هوش کاوه یا " +
                            "اشتراک را فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "محدودیت‌ها: WebView از افزونه‌های مرورگرهای دسکتاپ پشتیبانی نمی‌کند؛ " +
                            "تب ناشناس تاریخچهٔ همان تب را ذخیره نمی‌کند ولی کوکی‌های مشترک ممکن است تا " +
                            "بستن تب باقی بمانند؛ فضای تور اختیاری است و برای کار به برنامهٔ Orbot نیاز دارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                Spacer(Modifier.height(24.dp))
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
    TorPower.OFF -> "خاموش"
    TorPower.CONNECTING -> "در حال اتصال…"
    TorPower.CONNECTED -> "متصل"
    TorPower.ERROR -> "خطا"
}
