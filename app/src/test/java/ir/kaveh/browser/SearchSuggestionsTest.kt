package ir.kaveh.browser

import ir.kaveh.browser.browser.SearchSuggestions
import ir.kaveh.browser.browser.SuggestionKind
import ir.kaveh.browser.data.Bookmark
import ir.kaveh.browser.data.HistoryEntry
import ir.kaveh.browser.data.QuickLink
import ir.kaveh.browser.data.RecentSearch
import ir.kaveh.browser.data.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSuggestionsTest {

    private val engine = SearchEngine("google", "گوگل", "https://www.google.com/search?q=%s", "https://www.google.com")

    @Test
    fun emptyQueryReturnsNoSuggestions() {
        assertTrue(
            SearchSuggestions.build("  ", engine, emptyList(), emptyList(), emptyList()).isEmpty(),
        )
    }

    @Test
    fun firstRowIsDirectSearchOrUrl() {
        val rows = SearchSuggestions.build("کاوه", engine, emptyList(), emptyList(), emptyList())
        assertEquals(1, rows.size)
        assertEquals(SuggestionKind.SEARCH, rows[0].kind)
        assertTrue(rows[0].text.contains("کاوه"))
        assertTrue(rows[0].url.startsWith("https://www.google.com/search?q="))

        val urlRows = SearchSuggestions.build("example.com", engine, emptyList(), emptyList(), emptyList())
        assertEquals("https://example.com", urlRows[0].url)
        assertTrue(urlRows[0].text.startsWith("رفتن به"))
    }

    @Test
    fun mergesLocalSourcesAndDeduplicates() {
        val history = listOf(
            HistoryEntry("وب آزاد کاوه", "https://kaveh.example/", 1L),
            HistoryEntry("سایت دیگر", "https://other.example/", 2L),
        )
        val bookmarks = listOf(
            Bookmark("کاوه — وب آزاد", "https://kaveh.example/"),
            Bookmark("مقالهٔ کاوه", "https://kaveh.example/article"),
        )
        val quick = listOf(QuickLink("q1", "کاوه", "https://kaveh.example/quick", 0))

        val rows = SearchSuggestions.build("کاوه", engine, history, bookmarks, quick)
        assertEquals(SuggestionKind.SEARCH, rows[0].kind)
        assertEquals(1, rows.count { it.url == "https://kaveh.example/" })
        assertTrue(rows.any { it.kind == SuggestionKind.HISTORY })
        assertTrue(rows.any { it.kind == SuggestionKind.BOOKMARK })
        assertTrue(rows.any { it.kind == SuggestionKind.QUICK_LINK })
    }

    @Test
    fun respectsLimit() {
        val history = (1..10).map { HistoryEntry("کاوه $it", "https://kaveh$it.example/", it.toLong()) }
        val rows = SearchSuggestions.build("کاوه", engine, history, emptyList(), emptyList(), limit = 4)
        assertEquals(4, rows.size)
    }

    @Test
    fun recentSearchesComeAfterTheDirectAction() {
        val recent = listOf(RecentSearch("کاوه وب", 5L), RecentSearch("کاوه پروژه", 4L))
        val rows = SearchSuggestions.build(
            "کاوه",
            engine,
            emptyList(),
            emptyList(),
            emptyList(),
            recentSearches = recent,
        )
        assertEquals(SuggestionKind.SEARCH, rows[0].kind)
        assertEquals(SuggestionKind.RECENT_SEARCH, rows[1].kind)
        assertEquals("کاوه وب", rows[1].text)
        assertTrue(rows[1].url.contains("search?q="))
    }

    @Test
    fun recentSearchUsesActiveEngine() {
        val recent = listOf(RecentSearch("kaveh", 1L))
        val rows = SearchSuggestions.build("kav", engine, emptyList(), emptyList(), emptyList(), recentSearches = recent)
        val row = rows.first { it.kind == SuggestionKind.RECENT_SEARCH }
        assertTrue(row.url.startsWith("https://www.google.com/search?q="))
    }
}
