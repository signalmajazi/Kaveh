package ir.kaveh.browser.ui.screens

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
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.App
import ir.kaveh.browser.ai.AiClient
import ir.kaveh.browser.ai.AiRequest
import ir.kaveh.browser.ai.AiTask
import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.browser.TabManager
import ir.kaveh.browser.ui.KavehScreen
import ir.kaveh.browser.ui.NavState
import ir.kaveh.browser.ui.components.GlassCard
import ir.kaveh.browser.ui.components.InfoNote
import ir.kaveh.browser.ui.components.KavehTextField
import ir.kaveh.browser.ui.components.OptionChip
import ir.kaveh.browser.ui.components.PillButton
import ir.kaveh.browser.ui.components.ScreenTopBar
import ir.kaveh.browser.ui.components.SectionTitle
import ir.kaveh.browser.ui.theme.LocalKavehPalette
import kotlinx.coroutines.launch

@Composable
fun AiScreen(nav: NavState, tabs: TabManager) {
    val p = LocalKavehPalette.current
    val entitlement = App.entitlement
    val unlocked = entitlement.has(Feature.AI_SUMMARY) || entitlement.has(Feature.AI_SEARCH)
    val scope = rememberCoroutineScope()

    var task by remember { mutableStateOf(if (nav.aiQuery.isNotBlank()) AiTask.ASK else AiTask.SUMMARY) }
    var input by remember { mutableStateOf(nav.aiQuery) }
    var text by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("fa") }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun extractPage() {
        error = null
        tabs.extractArticle { title, body ->
            if (body.isBlank()) {
                error = tr("متنی از صفحهٔ فعلی استخراج نشد؛ ممکن است صفحه هنوز باز نشده یا جاوااسکریپت غیرفعال باشد.", "No text could be extracted from the current page; it may not be loaded yet or JavaScript may be disabled.")
            } else {
                text = if (title.isBlank()) body else "$title\n\n$body"
            }
        }
    }

    fun submit() {
        if (loading) return
        error = null
        result = null
        if (!unlocked) {
            error = tr("این قابلیت در پلن کاوه پلاس و بالاتر فعال است.", "This feature is available on Kaveh Plus and higher plans.")
            return
        }
        if (text.isBlank() && input.isBlank()) {
            error = tr("متن صفحه را بخوانید یا پرسش خود را بنویسید.", "Read the page text or write your question.")
            return
        }
        if (!AiClient.isConfigured) {
            error = tr("پلن شما فعال است، اما سرویس هوش کاوه هنوز به سرور متصل نشده است.", "Your plan is active, but the Kaveh AI service is not connected to a server yet.")
            return
        }
        loading = true
        scope.launch {
            val response = AiClient.run(
                AiRequest(task = task, text = text, input = input, language = language),
            )
            loading = false
            response.onSuccess { result = it }
                .onFailure { error = it.message ?: tr("ارتباط با سرویس هوش کاوه ممکن نشد.", "Could not reach the Kaveh AI service.") }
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
                title = tr("هوش کاوه", "Kaveh AI"),
                subtitle = tr("خلاصه، پرسش و ترجمه با سرور اختیاری کاوه", "Summaries, questions and translation via Kaveh’s optional server"),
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
                            androidx.compose.material3.Icon(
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
                                    text = tr("پلن فعلی: ${entitlement.effectivePlan.title}", "Current plan: ${entitlement.effectivePlan.title}"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr("خلاصهٔ صفحه، پرسش از محتوا و ترجمه وقتی فعال می‌شوند که اشتراک ", "Page summaries, content questions and translation are enabled when the ") +
                                tr("کاوه پلاس فعال باشد و سرویس هوش روی سرور پیکربندی شده باشد.", "Kaveh Plus is active and the AI service is configured on the server."),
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

                if (!AiClient.isConfigured) {
                    InfoNote(
                        text = tr("سرویس هوش کاوه هنوز روی سرور پیکربندی نشده است. پس از تنظیم ", "The Kaveh AI service is not configured on the server yet. After setting ") +
                            tr("KAVEH_AI_BASE_URL در ساخت، همین صفحه به سرویس واقعی وصل می‌شود. ", "KAVEH_AI_BASE_URL at build time, this page connects to the real service. ") +
                            tr("در این فاصله می‌توانید متن صفحه را بخوانید و با «حالت مطالعه» ببینید.", "In the meantime you can read the page text in Reader mode."),
                        tint = p.warning,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                SectionTitle(text = tr("نوع کار", "Task type"))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiTask.entries.forEach { item ->
                        OptionChip(
                            text = item.title,
                            selected = task == item,
                            onClick = { task = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                SectionTitle(text = tr("متن صفحه", "Page text"))
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (tabs.activeTab?.url.isNullOrBlank()) {
                                tr("صفحه‌ای باز نیست", "No page is open")
                            } else {
                                tabs.activeTab?.title?.ifBlank { tabs.activeTab?.url } ?: ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                        )
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        PillButton(
                            text = tr("خواندن صفحه", "Read page"),
                            filled = false,
                            icon = Icons.Outlined.Article,
                            onClick = { extractPage() },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    KavehTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = tr("متن صفحه اینجا قرار می‌گیرد یا خودتان وارد کنید", "Page text appears here, or paste your own"),
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (task == AiTask.ASK) {
                    SectionTitle(text = tr("پرسش شما", "Your question"))
                    KavehTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = tr("از این صفحه چه می‌خواهید بدانید؟", "What do you want to know about this page?"),
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (task == AiTask.TRANSLATE) {
                    SectionTitle(text = tr("زبان مقصد", "Target language"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("fa" to tr("فارسی", "Persian"), "en" to tr("انگلیسی", "English"), "ar" to tr("عربی", "Arabic")).forEach { (id, title) ->
                            OptionChip(
                                text = title,
                                selected = language == id,
                                onClick = { language = id },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = if (loading) tr("در حال انجام…", "Working…") else tr("اجرا", "Run"),
                    onClick = { submit() },
                    enabled = !loading && unlocked,
                    icon = Icons.Outlined.AutoAwesome,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) {
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = p.accent)
                    }
                }

                error?.let {
                    Spacer(Modifier.height(12.dp))
                    InfoNote(text = it, tint = p.warning)
                }

                result?.let {
                    Spacer(Modifier.height(14.dp))
                    SectionTitle(text = tr("پاسخ کاوه", "Kaveh's answer"))
                    GlassCard(modifier = Modifier.fillMaxWidth(), strong = true) {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
