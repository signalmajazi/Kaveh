package ir.kaveh.browser.parental

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.kaveh.browser.App
import ir.kaveh.browser.billing.Feature
import java.security.MessageDigest

/**
 * Local parental filter and PIN. The filter is enforced in [ir.kaveh.browser.browser.TabManager]
 * for every new tab, typed address and in-page navigation. It only stays active while the
 * FAMILY entitlement is valid, so an expired plan cannot silently keep or remove protection.
 */
class ParentalRepository(context: Context) {

    private val prefs = context.getSharedPreferences("kaveh_parental", Context.MODE_PRIVATE)

    var enabled by mutableStateOf(prefs.getBoolean(KEY_ENABLED, false))
        private set

    var rules by mutableStateOf(loadRules())
        private set

    var pinHash by mutableStateOf(prefs.getString(KEY_PIN, "") ?: "")
        private set

    val isActive: Boolean
        get() = enabled && App.entitlement.has(Feature.PARENTAL)

    fun updateEnabled(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun addRule(input: String) {
        val normalized = SiteFilter.normalizeRule(input)
        if (normalized.isBlank()) return
        if (rules.none { it.equals(normalized, ignoreCase = true) }) {
            rules = rules + normalized
            persistRules()
        }
    }

    fun removeRule(rule: String) {
        val updated = rules.filter { it != rule }
        if (updated.size != rules.size) {
            rules = updated
            persistRules()
        }
    }

    fun setPin(pin: String) {
        val clean = pin.trim()
        pinHash = if (clean.isEmpty()) "" else sha256(clean)
        prefs.edit().putString(KEY_PIN, pinHash).apply()
    }

    fun verifyPin(pin: String): Boolean = pinHash.isNotBlank() && sha256(pin.trim()) == pinHash

    fun isBlocked(url: String): Boolean = isActive && SiteFilter.isBlocked(url, rules)

    private fun loadRules(): List<String> {
        val raw = prefs.getString(KEY_RULES, "") ?: ""
        return raw.split('\n').map { it.trim() }.filter { it.isNotBlank() }
    }

    private fun persistRules() {
        prefs.edit().putString(KEY_RULES, rules.joinToString("\n")).apply()
    }

    private fun sha256(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_RULES = "rules"
        const val KEY_PIN = "pin_hash"
    }
}
