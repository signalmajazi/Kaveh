package ir.kaveh.browser.data

import ir.kaveh.browser.ui.i18n.tr

data class Bookmark(
    val title: String,
    val url: String,
    val addedAt: Long = System.currentTimeMillis(),
)

data class HistoryEntry(
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

data class QuickLink(
    val id: String,
    val title: String,
    val url: String,
    val colorIndex: Int = 0,
)

data class ReadingItem(
    val title: String,
    val url: String,
    val addedAt: Long = System.currentTimeMillis(),
)

data class DownloadItem(
    val id: Long,
    val fileName: String,
    val url: String,
    val startedAt: Long = System.currentTimeMillis(),
    /** Total size in bytes when known (0 = unknown). */
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    /** On-device file path once the download finishes (used to open, share, play or delete). */
    val localPath: String = "",
    /** "done", "running" or "failed". */
    val status: String = STATUS_DONE,
) {
    companion object {
        const val STATUS_DONE = "done"
        const val STATUS_RUNNING = "running"
        const val STATUS_FAILED = "failed"
    }
}

data class Profile(
    val id: String,
    val name: String,
    val colorIndex: Int = 0,
)

data class SearchEngine(
    val id: String,
    val name: String,
    val searchUrl: String,
    val homeUrl: String,
)

val SEARCH_ENGINES: List<SearchEngine>
    get() = listOf(
        SearchEngine("parsgd", tr("پارس‌گرد", "Parsgard"), "https://parsgard.ir/search/?q=%s", "https://parsgard.ir"),
        SearchEngine("bing", tr("بینگ", "Bing"), "https://www.bing.com/search?q=%s", "https://www.bing.com"),
        SearchEngine("yandex", tr("یاندکس", "Yandex"), "https://yandex.com/search/?text=%s", "https://yandex.com"),
        SearchEngine("duckduckgo", tr("داک‌داک‌گو", "DuckDuckGo"), "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
        SearchEngine("google", tr("گوگل", "Google"), "https://www.google.com/search?q=%s", "https://www.google.com"),
    )

/**
 * Helpers for user-defined search engines. The template is the search URL with a `%s` (or
 * `{query}`) placeholder where the encoded query is inserted. Pure JVM code so it is unit-testable.
 */
object CustomSearchEngines {

    /** Normalizes a user-entered search URL template, or returns null if it is not usable. */
    fun normalizeTemplate(raw: String): String? {
        var template = raw.trim()
        if (template.isEmpty()) return null
        if (!template.startsWith("http://", ignoreCase = true) &&
            !template.startsWith("https://", ignoreCase = true)
        ) {
            template = "https://$template"
        }
        template = template.replace("{query}", "%s").replace("{q}", "%s")
        if (!template.contains("%s")) {
            template = when {
                template.endsWith("=") -> "${template}%s"
                template.endsWith("?") || template.endsWith("&") -> "${template}q=%s"
                template.contains("?") -> "$template&q=%s"
                else -> "$template?q=%s"
            }
        }
        val sample = template.replace("%s", "kaveh")
        val uri = runCatching { java.net.URI(sample) }.getOrNull() ?: return null
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty() || !host.contains(".")) return null
        return template
    }

    /** Builds a [SearchEngine] from user input, or null when the name/template is invalid. */
    fun build(id: String, name: String, rawTemplate: String): SearchEngine? {
        val template = normalizeTemplate(rawTemplate) ?: return null
        val sample = template.replace("%s", "kaveh")
        val uri = runCatching { java.net.URI(sample) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.isEmpty()) return null
        val scheme = uri.scheme ?: "https"
        val cleanName = name.trim().ifBlank { host }
        return SearchEngine(
            id = id,
            name = cleanName,
            searchUrl = template,
            homeUrl = "$scheme://$host",
        )
    }
}

/** Story highlight shown at the top of the tab switcher (one of several). */
data class Highlight(
    val url: String,
    val title: String,
    val addedAt: Long = System.currentTimeMillis(),
)

/** A tab saved inside a saved tab-group collection ("tab workshop"). */
data class SavedTab(
    val title: String,
    val url: String,
)

/** A named collection of tabs saved by the user from the tab switcher. */
data class SavedGroup(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val tabs: List<SavedTab>,
    val savedAt: Long = System.currentTimeMillis(),
)
