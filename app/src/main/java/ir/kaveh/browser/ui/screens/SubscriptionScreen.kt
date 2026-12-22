package ir.kaveh.browser.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.billing.Plan
import ir.kaveh.browser.billing.PlanCatalog
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import ir.kaveh.browser.util.JalaliDate
import kotlinx.coroutines.launch

@Composable
fun SubscriptionScreen(nav: NavState) {
    val p = LocalKavehPalette.current
    val entitlement = App.entitlement
    val plan = entitlement.effectivePlan
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var resultOk by remember { mutableStateOf(false) }
    val configured = entitlement.isConfigured

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = tr("اشتراک کاوه", "Kaveh subscription"),
                subtitle = tr("هستهٔ مرور همیشه رایگان است", "The browser core is always free"),
                onBack = { nav.back() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                InfoNote(
                    text = tr("مرور، حریم خصوصی، مسدودسازی تبلیغات، شخصی‌سازی کامل ظاهر و فضای تور ", "Browsing, privacy, ad blocking, full appearance customization and Tor space ") +
                        tr("رایگان‌اند و هیچ اشتراکی لازم ندارند. اشتراک فقط برای قابلیت‌هایی است که ", "are free and need no subscription. The subscription is only for features that ") +
                        tr("هزینهٔ سرور دارند: هوش مصنوعی، همگام‌سازی رمزنگاری‌شده، پشتیبان ابری، ", "have server costs: AI, encrypted sync, cloud backup, ") +
                        tr("اتوماسیون و کنترل والدین.", "automation and parental controls."),
                )

                Spacer(Modifier.height(12.dp))
                GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("پلن فعلی: ${plan.title}", "Current plan: ${plan.title}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            if (plan != Plan.FREE) {
                                Text(
                                    text = when {
                                        entitlement.isExpired -> tr("این اشتراک منقضی شده است.", "This subscription has expired.")
                                        entitlement.expiresAt > 0L ->
                                            tr("معتبر تا ${JalaliDate.formatMillis(entitlement.expiresAt)}", "Valid until ${JalaliDate.formatMillis(entitlement.expiresAt)}")
                                        else -> tr("اشتراک فعال است.", "Subscription is active.")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (entitlement.isExpired) p.warning else p.textMuted,
                                )
                            } else {
                                Text(
                                    text = tr("همهٔ امکانات پایه برای شما فعال است.", "All basic features are active for you."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                    }
                    if (plan != Plan.FREE) {
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = tr("لغو فعال‌سازی روی این دستگاه", "Deactivate on this device"),
                            filled = false,
                            onClick = {
                                entitlement.clearEntitlement()
                                resultMessage = tr("پلن این دستگاه به رایگان برگشت.", "This device is back on the Free plan.")
                                resultOk = true
                            },
                        )
                    }
                }

                SectionTitle(text = tr("پلن‌ها", "Plans"))
                PlanCatalog.plans.forEach { info ->
                    val current = info.plan == plan
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        radius = 22.dp,
                        strong = info.recommended,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = info.plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                                modifier = Modifier.weight(1f),
                            )
                            if (current) {
                                Badge(text = tr("پلن فعلی", "Current plan"), color = p.accent)
                                Spacer(Modifier.width(6.dp))
                            }
                            if (info.recommended) {
                                Badge(text = tr("پیشنهادی", "Recommended"), color = p.accent2)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = info.plan.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = info.priceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = p.accent,
                        )
                        Spacer(Modifier.height(10.dp))
                        info.highlights.forEach { line ->
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.text,
                                )
                            }
                        }
                    }
                }

                SectionTitle(text = tr("مقایسهٔ قابلیت‌ها", "Compare features"))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Feature.entries.forEach { feature ->
                        val included = entitlement.has(feature)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = feature.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                )
                                Text(
                                    text = feature.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (feature.requiredPlan == Plan.FREE) tr("رایگان", "Free") else feature.requiredPlan.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (included) p.success else p.textMuted,
                                )
                                Text(
                                    text = if (included) tr("فعال", "On") else tr("نیاز به ارتقا", "Requires upgrade"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (included) p.success else p.textMuted,
                                )
                            }
                        }
                    }
                }

                SectionTitle(text = tr("فعال‌سازی با کد", "Activate with code"))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (!configured) {
                        Text(
                            text = tr("سرویس اشتراک هنوز به سرور متصل نشده است. پس از راه‌اندازی سرویس ", "The subscription service is not connected to a server yet. After setting up the ") +
                                tr("اشتراک (پوشهٔ server در مخزن) و تنظیم آدرس آن هنگام ساخت، کد ", "subscription service (the server folder in the repo) is set up and its address is configured at build time, the ") +
                                tr("فعال‌سازی اینجا کار می‌کند.", "activation works here."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                    } else {
                        Text(
                            text = tr("کد فعال‌سازی را وارد کنید.", "Enter the activation code."),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = code,
                            onValueChange = { code = it },
                            placeholder = tr("مثلاً KV-XXXX-XXXX-XXXX", "e.g. KV-XXXX-XXXX-XXXX"),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = if (busy) tr("در حال بررسی…", "Checking…") else tr("فعال‌سازی", "Activate"),
                            enabled = code.isNotBlank() && !busy,
                            onClick = {
                                if (busy) return@PillButton
                                busy = true
                                resultMessage = null
                                scope.launch {
                                    val result = entitlement.redeem(code)
                                    resultOk = result.isSuccess
                                    resultMessage = result.getOrElse {
                                        it.message ?: tr("فعال‌سازی ناموفق بود.", "Activation failed.")
                                    }
                                    busy = false
                                    if (result.isSuccess) code = ""
                                }
                            },
                        )
                    }
                    val msg = resultMessage
                    if (msg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (resultOk) p.success else p.danger,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                InfoNote(
                    text = tr("پرداخت درون‌برنامه‌ای فروشگاه‌ها (کافه‌بازار، مایکت) هنوز متصل نیست و ", "In-app store payments (Cafe Bazaar, Myket) are not connected yet and ") +
                        tr("قیمتی در این صفحه نشان داده نمی‌شود. قیمت واقعی هنگام اتصال درگاه ", "No price is shown on this page. The real price will be announced when the payment gateway ") +
                        tr("و انتشار نسخهٔ فروشگاه اعلام می‌شود.", "and the store release is published."),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: androidx.compose.ui.graphics.Color) {
    val p = LocalKavehPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = p.text,
        )
    }
}
