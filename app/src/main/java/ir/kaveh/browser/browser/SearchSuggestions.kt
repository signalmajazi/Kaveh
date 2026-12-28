package ir.kaveh.browser.browser

import ir.kaveh.browser.ui.i18n.tr
import ir.kaveh.browser.data.Bookmark
import ir.kaveh.browser.data.HistoryEntry
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.RecentSearch
import ir.kaveh.browser.data.SearchEngine
import java.net.URLEncoder

enum class SuggestionKind {
    SEARCH,
    RECENT_SEARCH,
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
 * always the direct action (open a URL or search the current engine); then the user's recent
 * searches, local history, bookmarks and quick links. Pure JVM code so it can be unit-tested.
 */
object SearchSuggestions {

    fun build(
        query: String,
        engine: SearchEngine,
        history: List<HistoryEntry>,
        bookmarks: List<Bookmark>,
        quickLinks: List<QuickLink>,
        recentSearches: List<RecentSearch> = emptyList(),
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
                text = if (looksLikeUrl) tr("رفتن به $q", "Go to $q") else tr("جست‌وجو برای «$q»", "Search for “$q”"),
                url = normalized,
                kind = SuggestionKind.SEARCH,
                subtitle = if (looksLikeUrl) tr("نشانی وب", "Web address") else tr("با ${engine.name}", "with ${engine.name}"),
            ),
        )
        seenUrls.add(normalized)

        fun add(text: String, url: String, kind: SuggestionKind, subtitle: String) {
            if (out.size >= limit) return
            if (text.isBlank() || url.isBlank() || !seenUrls.add(url)) return
            out.add(SearchSuggestion(text, url, kind, subtitle))
        }

        recentSearches.asSequence()
            .filter { it.query.contains(needle, ignoreCase = true) }
            .forEach { item ->
                // Typing a phrase that exactly matches a past search means the user likely wants
                // that same search again; otherwise the row repeats their earlier query.
                val searchUrl = engine.searchUrl.replace("%s", URLEncoder.encode(item.query, "UTF-8"))
                add(
                    text = item.query,
                    url = searchUrl,
                    kind = SuggestionKind.RECENT_SEARCH,
                    subtitle = tr("جست‌وجوی اخیر", "Recent search"),
                )
            }

        history.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { entry ->
                add(entry.title.ifBlank { entry.url }, entry.url, SuggestionKind.HISTORY, tr("تاریخچه", "History"))
            }

        bookmarks.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { item ->
                add(item.title.ifBlank { item.url }, item.url, SuggestionKind.BOOKMARK, tr("بوکمارک", "Bookmark"))
            }

        quickLinks.asSequence()
            .filter { it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true) }
            .forEach { link ->
                add(link.title.ifBlank { link.url }, link.url, SuggestionKind.QUICK_LINK, tr("میان‌بر", "Shortcut"))
            }

        return out.take(limit)
    }
}
