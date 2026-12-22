package ir.kaveh.browser.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.browser.TabManager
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
fun ProfilesScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val store = App.store
    val unlocked = App.entitlement.has(Feature.MULTI_PROFILE)
    var name by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("پروفایل‌ها", "Profiles"),
                subtitle = "فضای دادهٔ جدا برای هر کاربرد",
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
                                    text = "ویژهٔ پلن کاوه پرو",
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
                            text = "هر پروفایل بوکمارک، تاریخچه، میان‌بر، دانلود و تنظیمات مستقل " +
                                "دارد. با تغییر پروفایل، تب‌های باز بسته می‌شوند تا داده بین پروفایل‌ها جابه‌جا نشود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(12.dp))
                        PillButton(
                            text = tr("مشاهدهٔ پلن‌ها", "View plans"),
                            onClick = { nav.go(KavehScreen.SUBSCRIPTION) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    return@Column
                }

                InfoNote(
                    text = "داده‌های ذخیره‌شده (بوکمارک، تاریخچه، میان‌بر، دانلود و تنظیمات) برای " +
                        "هر پروفایل جداست. کوکی‌ها و نشست سایت‌ها در WebView دستگاه بین پروفایل‌ها مشترک‌اند.",
                )
                Spacer(Modifier.height(12.dp))

                SectionTitle(text = "پروفایل‌ها (${store.profiles.size})")
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(8.dp)) {
                    store.profiles.forEach { profile ->
                        val active = profile.id == store.activeProfileId
                        val shape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .then(if (active) Modifier.border(1.dp, p.accent, shape) else Modifier)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Outlined.CheckCircle else Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = if (active) p.accent else p.textMuted,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = p.text,
                                )
                                Text(
                                    text = if (active) tr("فعال", "On") else "برای فعال‌سازی بزنید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) p.accent else p.textMuted,
                                )
                            }
                            if (!active) {
                                PillButton(
                                    text = "انتخاب",
                                    filled = false,
                                    onClick = {
                                        tabs.closeAll()
                                        store.switchProfile(profile.id)
                                    },
                                )
                            }
                            if (profile.id != store.profiles.firstOrNull()?.id) {
                                IconButton(
                                    onClick = {
                                        if (active) tabs.closeAll()
                                        store.deleteProfile(profile.id)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "حذف ${profile.name}",
                                        tint = p.danger,
                                    )
                                }
                            }
                        }
                    }
                }

                SectionTitle(text = "افزودن پروفایل")
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    KavehTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "نام پروفایل (مثلاً کار یا خرید)",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = tr("افزودن", "Add"),
                            icon = Icons.Outlined.Add,
                            onClick = {
                                if (name.isNotBlank()) {
                                    store.addProfile(name)
                                    name = ""
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
