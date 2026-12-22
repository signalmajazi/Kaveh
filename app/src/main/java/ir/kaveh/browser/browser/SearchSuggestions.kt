package ir.kaveh.browser.browser

import ir.kaveh.browser.data.Bookmark
import ir.kaveh.browser.data.HistoryEntry
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.SearchEngine

enum class SuggestionKind {
    SEARCH,
    HISTORY,
    BOOKMARK,
    QUICK_LINK,
}

data class SearchSuggestion(
    val text: String,
    val url: String,
    val kind: SuggestionKind,
    val subtitle: String,
)

/**
 * Builds Chrome-like home suggestions without sending anything to a server: the first row is
 * always the direct action (open a URL or search the current engine) and the rest come from the
 * user's local history, bookmarks and quick links. Pure JVM code so it can be unit-tested.
 */
object SearchSuggestions {

    fun build(
        query: String,
        engine: SearchEngine,
        history: List<HistoryEntry>,
        bookmarks: List<Bookmark>,
        quickLinks: List<QuickLink>,
        limit: Int = 6,
    ): List<SearchSuggestion> {
        val q = query.trim()
        if (q.isEmpty() || limit <= 0) return emptyList()
        val needle = q.lowercase()
        val out = mutableListOf<SearchSuggestion>()
        val seenUrls = mutableSetOf<String>()

        val normalized = UrlUtils.normalize(q, engine.searchUrl)
        val looksLikeUrl = normalized.startsWith("http://", ignoreCase = true) ||
            normalized.startsWith("https://", ignoreCase = true)
        out.add(
            SearchSuggestion(
                text = if (looksLikeUrl) "رفتن به $q" else "جست‌وجو برای «$q»",
                url = normalized,
                kind = SuggestionKind.SEARCH,
                subtitle = if (looksLikeUrl) "نشانی وب" else "با ${engine.name}",
            ),
        )
        seenUrls.add(normalized)

        fun add(text: String, url: String, kind: SuggestionKind, subtitle: String) {
            if (out.size >= limit) return
            if (text.isBlank() || url.isBlank() || !seenUrls.add(url)) return
            out.add(SearchSuggestion(text, url, kind, subtitle))
        }

        history.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { entry ->
                add(entry.title.ifBlank { entry.url }, entry.url, SuggestionKind.HISTORY, "تاریخچه")
            }

        bookmarks.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { item ->
                add(item.title.ifBlank { item.url }, item.url, SuggestionKind.BOOKMARK, "بوکمارک")
            }

        quickLinks.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { link ->
                add(link.title.ifBlank { link.url }, link.url, SuggestionKind.QUICK_LINK, "میان‌بر")
            }

        return out.take(limit)
    }
}
