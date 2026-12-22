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
                subtitle = "هستهٔ مرور همیشه رایگان است",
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
                    text = "مرور، حریم خصوصی، مسدودسازی تبلیغات، شخصی‌سازی کامل ظاهر و فضای تور " +
                        "رایگان‌اند و هیچ اشتراکی لازم ندارند. اشتراک فقط برای قابلیت‌هایی است که " +
                        "هزینهٔ سرور دارند: هوش مصنوعی، همگام‌سازی رمزنگاری‌شده، پشتیبان ابری، " +
                        "اتوماسیون و کنترل والدین.",
                )

                Spacer(Modifier.height(12.dp))
                GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "پلن فعلی: ${plan.title}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = p.text,
                            )
                            if (plan != Plan.FREE) {
                                Text(
                                    text = when {
                                        entitlement.isExpired -> "این اشتراک منقضی شده است."
                                        entitlement.expiresAt > 0L ->
                                            "معتبر تا ${JalaliDate.formatMillis(entitlement.expiresAt)}"
                                        else -> "اشتراک فعال است."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (entitlement.isExpired) p.warning else p.textMuted,
                                )
                            } else {
                                Text(
                                    text = "همهٔ امکانات پایه برای شما فعال است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                    }
                    if (plan != Plan.FREE) {
                        Spacer(Modifier.height(8.dp))
                        PillButton(
                            text = "لغو فعال‌سازی روی این دستگاه",
                            filled = false,
                            onClick = {
                                entitlement.clearEntitlement()
                                resultMessage = "پلن این دستگاه به رایگان برگشت."
                                resultOk = true
                            },
                        )
                    }
                }

                SectionTitle(text = "پلن‌ها")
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
                                Badge(text = "پلن فعلی", color = p.accent)
                                Spacer(Modifier.width(6.dp))
                            }
                            if (info.recommended) {
                                Badge(text = "پیشنهادی", color = p.accent2)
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

                SectionTitle(text = "مقایسهٔ قابلیت‌ها")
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
                                    text = if (feature.requiredPlan == Plan.FREE) "رایگان" else feature.requiredPlan.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (included) p.success else p.textMuted,
                                )
                                Text(
                                    text = if (included) tr("فعال", "On") else "نیاز به ارتقا",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (included) p.success else p.textMuted,
                                )
                            }
                        }
                    }
                }

                SectionTitle(text = "فعال‌سازی با کد")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (!configured) {
                        Text(
                            text = "سرویس اشتراک هنوز به سرور متصل نشده است. پس از راه‌اندازی سرویس " +
                                "اشتراک (پوشهٔ server در مخزن) و تنظیم آدرس آن هنگام ساخت، کد " +
                                "فعال‌سازی اینجا کار می‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                    } else {
                        Text(
                            text = "کد فعال‌سازی را وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        KavehTextField(
                            value = code,
                            onValueChange = { code = it },
                            placeholder = "مثلاً KV-XXXX-XXXX-XXXX",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            text = if (busy) "در حال بررسی…" else "فعال‌سازی",
                            enabled = code.isNotBlank() && !busy,
                            onClick = {
                                if (busy) return@PillButton
                                busy = true
                                resultMessage = null
                                scope.launch {
                                    val result = entitlement.redeem(code)
                                    resultOk = result.isSuccess
                                    resultMessage = result.getOrElse {
                                        it.message ?: "فعال‌سازی ناموفق بود."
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
                    text = "پرداخت درون‌برنامه‌ای فروشگاه‌ها (کافه‌بازار، مایکت) هنوز متصل نیست و " +
                        "قیمتی در این صفحه نشان داده نمی‌شود. قیمت واقعی هنگام اتصال درگاه " +
                        "و انتشار نسخهٔ فروشگاه اعلام می‌شود.",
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
