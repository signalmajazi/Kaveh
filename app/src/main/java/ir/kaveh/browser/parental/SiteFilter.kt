package ir.kaveh.browser.parental

import java.net.URI

/**
 * Pure, testable matching logic for the parental filter. A rule that looks like a domain
 * (contains a dot, e.g. "example.com") matches that host and its subdomains; any other rule is
 * treated as a keyword and matched against the whole URL (host + path).
 */
object SiteFilter {

    fun normalizeRule(input: String): String {
        var value = input.trim().lowercase()
        value = value.removePrefix("https://").removePrefix("http://")
        value = value.removePrefix("www.")
        value = value.substringBefore('/').substringBefore('?').substringBefore('#')
        return value
    }

    fun hostOf(url: String): String? {
        val candidate = if (url.contains("://")) url else "https://$url"
        return runCatching { URI(candidate).host?.lowercase()?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun isBlocked(url: String, rules: List<String>): Boolean {
        val host = hostOf(url) ?: return false
        val full = url.lowercase()
        return rules.any { raw ->
            val rule = normalizeRule(raw)
            if (rule.isBlank()) return@any false
            if (rule.contains('.')) {
                host == rule || host.endsWith(".$rule")
            } else {
                full.contains(rule)
            }
        }
    }
}
