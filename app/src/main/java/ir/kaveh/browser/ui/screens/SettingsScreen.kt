package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.App
import ir.kaveh.browser.BuildConfig
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.data.SEARCH_ENGINES
import ir.kaveh.browser.tor.TorPower
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.ActionRow
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.KavehLogo
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.components.SwitchRow
import ir.kaveh.browser.ui.theme.LocalKavehPalette

@Composable
fun SettingsScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val tor = App.tor
    val context = LocalContext.current
    val scroll = rememberScrollState()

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
                SectionTitle(text = "موتور جست‌وجو")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SEARCH_ENGINES.forEach { engine ->
                        OptionChip(
                            text = engine.name,
                            selected = store.searchEngineId == engine.id,
                            onClick = { store.setSearchEngine(engine.id) },
                        )
                    }
                }

                SectionTitle(text = "حریم خصوصی و مرور")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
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
                        onClick = {
                            tabs.closeAllAndClear()
                            store.clearHistory()
                            Toast.makeText(context, "داده‌های مرور پاک شد.", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                SectionTitle(text = "شخصی‌سازی")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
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
                    ActionRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "اشتراک کاوه",
                        subtitle = "پلن فعلی: ${App.entitlement.effectivePlan.title}",
                        onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                    )
                }

                SectionTitle(text = "کاوه و خانواده")
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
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
                }

                SectionTitle(text = "فضای ویژه")
                if (tor.unlocked) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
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

                SectionTitle(text = "دربارهٔ کاوه")
                GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KavehLogo(40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "کاوه — وبِ آزاد",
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
                        text = "موتور مرور: WebView دستگاه (Chromium). داده‌های مرور شما روی دستگاه " +
                            "می‌مانند و چیزی به سرور فرستاده نمی‌شود، مگر قابلیت‌هایی که خودتان فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "محدودیت‌های شناخته‌شده: WebView از افزونه‌های دسکتاپ پشتیبانی نمی‌کند، " +
                            "تب‌های ناشناس مخزن کوکی مشترک دارند و فضای تور به ماژول جداگانه (Orbot) نیاز دارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

internal fun torStatusLabel(power: TorPower): String = when (power) {
    TorPower.OFF -> "خاموش"
    TorPower.CONNECTING -> "در حال اتصال…"
    TorPower.CONNECTED -> "متصل"
    TorPower.ERROR -> "خطا"
}
