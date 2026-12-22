package ir.kaveh.browser.billing

import ir.kaveh.browser.ui.i18n.tr
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.kaveh.browser.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Stores the current plan. A paid plan is activated by redeeming an activation code against
 * the Kaveh entitlement service (see /server). When no service is configured the app stays on
 * the FREE plan — no fake purchase state is ever shown.
 */
class EntitlementRepository(context: Context) {

    private val prefs = context.getSharedPreferences("kaveh_entitlement", Context.MODE_PRIVATE)

    var plan by mutableStateOf(loadPlan())
        private set
    var expiresAt by mutableStateOf(prefs.getLong(KEY_EXPIRES_AT, 0L))
        private set
    var lastCode by mutableStateOf(prefs.getString(KEY_LAST_CODE, "") ?: "")
        private set

    val isConfigured: Boolean
        get() = BuildConfig.BILLING_BASE_URL.isNotBlank()

    val isExpired: Boolean
        get() = plan != Plan.FREE && expiresAt > 0L && expiresAt < System.currentTimeMillis()

    val effectivePlan: Plan
        get() = if (isExpired) Plan.FREE else plan

    fun has(feature: Feature): Boolean = PlanCatalog.includes(effectivePlan, feature)

    fun has(plan: Plan): Boolean = PlanCatalog.rank(effectivePlan) >= PlanCatalog.rank(plan)

    suspend fun redeem(code: String): Result<String> {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException(tr("کد فعال‌سازی را وارد کنید.", "Enter the activation code.")))
        if (!isConfigured) {
            return Result.failure(IllegalStateException(tr("سرویس اشتراک هنوز پیکربندی نشده است.", "The subscription service is not configured yet.")))
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val base = BuildConfig.BILLING_BASE_URL.trimEnd('/')
                val body = JSONObject().put("code", trimmed).toString()
                val response = postJson("$base/v1/entitlement/redeem", body)
                if (response.first !in 200..299) {
                    val message = runCatching { JSONObject(response.second).optString("error") }.getOrNull()
                    throw IllegalStateException(
                        if (!message.isNullOrBlank()) message else tr("فعال‌سازی ناموفق بود (کد ${response.first}).", "Activation failed (code ${response.first})."),
                    )
                }
                val json = JSONObject(response.second)
                val planName = json.optString("plan", "PLUS").uppercase()
                val newPlan = Plan.entries.firstOrNull { it.name == planName } ?: Plan.PLUS
                val newExpiry = json.optLong("expiresAt", 0L)
                plan = newPlan
                expiresAt = newExpiry
                lastCode = trimmed
                prefs.edit()
                    .putString(KEY_PLAN, newPlan.name)
                    .putLong(KEY_EXPIRES_AT, newExpiry)
                    .putString(KEY_LAST_CODE, trimmed)
                    .apply()
                tr("پلن ${newPlan.title} فعال شد.", "${newPlan.title} plan activated.")
            }
        }
    }

    fun clearEntitlement() {
        plan = Plan.FREE
        expiresAt = 0L
        lastCode = ""
        prefs.edit().clear().apply()
    }

    private fun loadPlan(): Plan {
        val name = prefs.getString(KEY_PLAN, Plan.FREE.name) ?: Plan.FREE.name
        return Plan.entries.firstOrNull { it.name == name } ?: Plan.FREE
    }

    private fun postJson(url: String, body: String): Pair<Int, String> {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
            return code to text
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val KEY_PLAN = "plan"
        const val KEY_EXPIRES_AT = "expires_at"
        const val KEY_LAST_CODE = "last_code"
    }
}
