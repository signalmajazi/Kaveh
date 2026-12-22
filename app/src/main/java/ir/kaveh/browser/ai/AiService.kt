package ir.kaveh.browser.ai

import ir.kaveh.browser.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

enum class AiTask(val id: String, val title: String) {
    SUMMARY("summary", "خلاصهٔ صفحه"),
    ASK("ask", "پرسش"),
    TRANSLATE("translate", "ترجمه"),
}

data class AiRequest(
    val task: AiTask,
    val text: String,
    val input: String = "",
    val language: String = "fa",
)

/**
 * Client for the optional Kaveh AI service. The server contract is a single JSON endpoint:
 * POST {KAVEH_AI_BASE_URL}/v1/ai/complete with {task, text, input, language} and a JSON reply
 * containing {result}. When no base URL is configured the app never pretends to have AI.
 */
object AiClient {

    val isConfigured: Boolean
        get() = effectiveBaseUrl().isNotBlank()

    /** Admin-panel override first, then the endpoint baked into the build. */
    private fun effectiveBaseUrl(): String {
        val fromPanel = runCatching { ir.kaveh.browser.App.store.aiBaseUrl }.getOrDefault("")
        return fromPanel.trim().ifBlank { BuildConfig.AI_BASE_URL }.trim()
    }

    suspend fun run(request: AiRequest): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = effectiveBaseUrl().trimEnd('/')
            if (base.isBlank()) {
                throw IllegalStateException("سرویس هوش کاوه هنوز روی سرور پیکربندی نشده است.")
            }
            val body = JSONObject()
                .put("task", request.task.id)
                .put("text", request.text.take(30_000))
                .put("input", request.input.take(4_000))
                .put("language", request.language)
                .apply {
                    val instructions = runCatching {
                        ir.kaveh.browser.App.store.aiSystemPrompt
                    }.getOrDefault("")
                    if (instructions.isNotBlank()) put("instructions", instructions)
                }
                .toString()
            val connection = (URL("$base/v1/ai/complete").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val raw = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
                if (code !in 200..299) {
                    val message = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    throw IllegalStateException(
                        message?.takeIf { it.isNotBlank() }
                            ?: "سرویس هوش کاوه پاسخ داد (کد $code).",
                    )
                }
                val json = JSONObject(raw)
                val result = json.optString("result").ifBlank { json.optString("text") }
                if (result.isBlank()) throw IllegalStateException("پاسخ خالی از سرویس هوش کاوه دریافت شد.")
                result
            } finally {
                connection.disconnect()
            }
        }
    }
}
