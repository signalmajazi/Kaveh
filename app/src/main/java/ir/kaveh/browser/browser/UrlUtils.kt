package ir.kaveh.browser.browser

import java.net.URI
import java.net.URLEncoder

object UrlUtils {

    private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val bareSchemeRegex = Regex("^(about|data|javascript|mailto|tel|file|blob|content):.*", RegexOption.IGNORE_CASE)
    private val hostRegex = Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$")
    private val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")
    private val localRegex = Regex("^localhost(:\\d+)?(/.*)?$")
    private val hostExtractRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://([^/:?#]+)")

    /**
     * Converts user input (a URL or a search phrase) into a loadable URL.
     * Pure JVM function so it can be unit-tested without Android.
     */
    fun normalize(input: String, searchTemplate: String): String {
        val text = input.trim()
        if (text.isEmpty()) return ""
        if (schemeRegex.matches(text)) return text
        if (bareSchemeRegex.matches(text)) return text
        val candidate = text.removePrefix("//")
        if (hostRegex.matches(candidate) || ipv4Regex.matches(candidate) || localRegex.matches(candidate)) {
            return withDefaultScheme(candidate)
        }
        if (text.contains(".") && !text.contains(" ")) {
            return withDefaultScheme(text)
        }
        val encoded = URLEncoder.encode(text, "UTF-8")
        return searchTemplate.replace("%s", encoded)
    }

    private fun withDefaultScheme(candidate: String): String {
        val hostPart = candidate
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .lowercase()
        val scheme = if (hostPart == "onion" || hostPart.endsWith(".onion")) "http" else "https"
        return "$scheme://$candidate"
    }

    fun hostOf(url: String): String? {
        val direct = runCatching { URI(url).host?.lowercase() }.getOrNull()
        if (!direct.isNullOrBlank()) return direct
        return hostExtractRegex.find(url)?.groupValues?.getOrNull(1)?.lowercase()
    }

    fun isOnion(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return host == "onion" || host.endsWith(".onion")
    }
}
