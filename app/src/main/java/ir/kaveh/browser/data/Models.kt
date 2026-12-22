package ir.kaveh.browser.data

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

data class DownloadItem(
    val id: Long,
    val fileName: String,
    val url: String,
    val startedAt: Long = System.currentTimeMillis(),
)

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

val SEARCH_ENGINES: List<SearchEngine> = listOf(
    SearchEngine("google", "گوگل", "https://www.google.com/search?q=%s", "https://www.google.com"),
    SearchEngine("duckduckgo", "داک‌داک‌گو", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    SearchEngine("bing", "بینگ", "https://www.bing.com/search?q=%s", "https://www.bing.com"),
    SearchEngine("yandex", "یاندکس", "https://yandex.com/search/?text=%s", "https://yandex.com"),
)
