package ir.kaveh.browser.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Save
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
import ir.kaveh.browser.browser.TabManager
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

/**
 * In-app admin panel. It brings the management code for ads, the Kaveh AI relay and usage
 * statistics inside the app right now; when a hosting panel is ready the same fields can be
 * synced to it through the endpoints described in docs/ADMIN_PANEL_API.md.
 *
 * Everything here is stored locally in BrowserStore for the current device; nothing is sent
 * anywhere until a host endpoint is configured.
 */
@Composable
fun AdminPanelScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val context = LocalContext.current

    var adTitle by remember { mutableStateOf(store.adBannerTitle) }
    var adUrl by remember { mutableStateOf(store.adBannerUrl) }
    var aiBase by remember { mutableStateOf(store.aiBaseUrl) }
    var aiPrompt by remember { mutableStateOf(store.aiSystemPrompt) }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("پنل مدیریت", "Admin panel"),
                subtitle = tr("تبلیغات، هوش مصنوعی، آمار و کاربران", "Ads, AI, stats and users"),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // ------------------------------------------------------------ stats
                SectionTitle(text = tr("آمار", "Statistics"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("تب‌های باز", "Open tabs"),
                            value = tabs.tabs.size.toString(),
                        )
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("گروه‌ها", "Groups"),
                            value = tabs.groups.size.toString(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("بوکمارک", "Bookmarks"),
                            value = store.bookmarks.size.toString(),
                        )
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("تاریخچه", "History"),
                            value = store.history.size.toString(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("دانلود", "Downloads"),
                            value = store.downloads.size.toString(),
                        )
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("فهرست خواندن", "Reading list"),
                            value = store.readingList.size.toString(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("تبلیغ مسدودشده", "Blocked ads"),
                            value = tabs.blockedAds.toString(),
                        )
                        AdminStatTile(
                            modifier = Modifier.weight(1f),
                            label = tr("سایت‌های ستاره‌دار", "Rated sites"),
                            value = store.siteRatings.size.toString(),
                        )
                    }
                }

                // ------------------------------------------------------------ ads
                SectionTitle(text = tr("مدیریت تبلیغات", "Ads management"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    SwitchRow(
                        title = tr("نمایش جایگاه تبلیغات", "Show ad slots"),
                        subtitle = tr(
                            "وقتی خاموش باشد هیچ جایگاه تبلیغاتی در برنامه دیده نمی‌شود.",
                            "When off, no ad slot is shown anywhere in the app.",
                        ),
                        checked = store.adsEnabled,
                        onCheckedChange = { store.updateAdsEnabled(it) },
                    )
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = adTitle,
                        onValueChange = { adTitle = it },
                        placeholder = tr("عنوان بنر تبلیغاتی", "Ad banner title"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = adUrl,
                        onValueChange = { adUrl = it },
                        placeholder = tr("نشانی مقصد بنر (https://…)", "Banner target URL (https://…)"),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = tr("ذخیرهٔ تنظیمات تبلیغات", "Save ad settings"),
                        icon = Icons.Outlined.Save,
                        onClick = {
                            store.updateAdBanner(adTitle, adUrl)
                            toast(tr("تنظیمات تبلیغات ذخیره شد.", "Ad settings saved."))
                        },
                    )
                }

                // ------------------------------------------------------------ AI
                SectionTitle(text = tr("مدیریت هوش مصنوعی", "AI management"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = p.accent,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (store.aiBaseUrl.isNotBlank() || ir.kaveh.browser.ai.AiClient.isConfigured) {
                                tr("سرویس هوش کاوه فعال است", "Kaveh AI service is configured")
                            } else {
                                tr("سرویس هوش کاوه هنوز متصل نشده", "Kaveh AI service is not connected yet")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = p.text,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    KavehTextField(
                        value = aiBase,
                        onValueChange = { aiBase = it },
                        placeholder = tr(
                            "نشانی سرور هوش (مثلاً https://api.example.com)",
                            "AI server base URL (e.g. https://api.example.com)",
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = aiPrompt,
                        onValueChange = { aiPrompt = it },
                        placeholder = tr(
                            "دستور سیستمی برای پاسخ‌های هوش کاوه",
                            "System instructions for Kaveh AI replies",
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                    )
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = tr("ذخیرهٔ تنظیمات هوش مصنوعی", "Save AI settings"),
                        icon = Icons.Outlined.Save,
                        onClick = {
                            store.updateAiSettings(aiBase, aiPrompt)
                            toast(tr("تنظیمات هوش مصنوعی ذخیره شد.", "AI settings saved."))
                        },
                    )
                }

                // ------------------------------------------------------------ users
                SectionTitle(text = tr("کاربران و حساب‌ها", "Users and accounts"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 22.dp,
                    strong = true,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (store.accountVerified) {
                                Icons.Outlined.CheckCircle
                            } else {
                                Icons.Outlined.People
                            },
                            contentDescription = null,
                            tint = if (store.accountVerified) p.success else p.accent,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = store.accountEmail.ifBlank {
                                    tr("حسابی وارد نشده است", "No account signed in")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (store.accountVerified) {
                                    tr("تأییدشده با کد ایمیل", "Verified with email code")
                                } else if (store.accountEmail.isNotBlank()) {
                                    tr("در انتظار تأیید کد ایمیل", "Waiting for email code")
                                } else {
                                    tr(
                                        "ورود با ایمیل از بخش حساب کاربری انجام می‌شود.",
                                        "Email sign-in is available in the account section.",
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = tr("حساب و ورود با ایمیل", "Account and email sign-in"),
                            icon = Icons.Outlined.Sync,
                            onClick = { nav.go(KavehScreen.SYNC) },
                        )
                        if (store.accountEmail.isNotBlank()) {
                            PillButton(
                                text = tr("خروج", "Sign out"),
                                filled = false,
                                icon = Icons.Outlined.CloudOff,
                                onClick = {
                                    store.signOutAccount()
                                    toast(tr("از حساب خارج شدید.", "Signed out."))
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                InfoNote(
                    text = tr(
                        "این پنل فعلاً روی همین دستگاه ذخیره می‌شود. وقتی پنل میزبانی آماده شد، همان تنظیمات تبلیغات، هوش مصنوعی و آمار از طریق نشانی‌های مستندشده در ADMIN_PANEL_API همگام می‌شود.",
                        "This panel is stored on-device for now. Once the hosted panel is ready, the same ads, AI and stats settings can sync through the endpoints documented in ADMIN_PANEL_API.",
                    ),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalKavehPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.glass)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.BarChart,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.padding(end = 6.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = p.text,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = p.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Icon-only helper kept for panels that list ad management shortcuts. */
@Suppress("unused")
private val adminAdsIcon = Icons.Outlined.Campaign
