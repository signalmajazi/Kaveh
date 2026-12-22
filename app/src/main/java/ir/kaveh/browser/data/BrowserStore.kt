package ir.kaveh.browser.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local, on-device browser data. Everything here is stored in SharedPreferences as JSON;
 * nothing leaves the device. Cloud sync is a separate, explicitly opt-in paid feature.
 */
class BrowserStore(context: Context) {

    private val prefs = context.getSharedPreferences("kaveh_data", Context.MODE_PRIVATE)

    val bookmarks = mutableStateListOf<Bookmark>()
    val history = mutableStateListOf<HistoryEntry>()
    val quickLinks = mutableStateListOf<QuickLink>()
    val downloads = mutableStateListOf<DownloadItem>()

    var searchEngineId by mutableStateOf(prefs.getString(KEY_SEARCH_ENGINE, "google") ?: "google")
        private set
    var adBlockEnabled by mutableStateOf(prefs.getBoolean(KEY_ADBLOCK, true))
        private set
    var saveHistory by mutableStateOf(prefs.getBoolean(KEY_SAVE_HISTORY, true))
        private set
    var clearOnExit by mutableStateOf(prefs.getBoolean(KEY_CLEAR_ON_EXIT, false))
        private set
    var dataSaver by mutableStateOf(prefs.getBoolean(KEY_DATA_SAVER, false))
        private set
    var desktopMode by mutableStateOf(prefs.getBoolean(KEY_DESKTOP_MODE, false))
        private set

    init {
        loadAll()
    }

    // ---------------------------------------------------------------- search engine

    fun searchEngine(): SearchEngine =
        SEARCH_ENGINES.firstOrNull { it.id == searchEngineId } ?: SEARCH_ENGINES.first()

    fun setSearchEngine(id: String) {
        searchEngineId = id
        prefs.edit().putString(KEY_SEARCH_ENGINE, id).apply()
    }

    // ---------------------------------------------------------------- settings toggles

    fun updateAdBlockEnabled(value: Boolean) {
        adBlockEnabled = value
        prefs.edit().putBoolean(KEY_ADBLOCK, value).apply()
    }

    fun updateSaveHistory(value: Boolean) {
        saveHistory = value
        prefs.edit().putBoolean(KEY_SAVE_HISTORY, value).apply()
    }

    fun updateClearOnExit(value: Boolean) {
        clearOnExit = value
        prefs.edit().putBoolean(KEY_CLEAR_ON_EXIT, value).apply()
    }

    fun updateDataSaver(value: Boolean) {
        dataSaver = value
        prefs.edit().putBoolean(KEY_DATA_SAVER, value).apply()
    }

    fun updateDesktopMode(value: Boolean) {
        desktopMode = value
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, value).apply()
    }

    // ---------------------------------------------------------------- bookmarks

    fun isBookmarked(url: String): Boolean = bookmarks.any { it.url == url }

    fun addBookmark(title: String, url: String) {
        if (url.isBlank() || isBookmarked(url)) return
        bookmarks.add(0, Bookmark(title.ifBlank { url }, url))
        persistBookmarks()
    }

    fun removeBookmark(url: String) {
        bookmarks.removeAll { it.url == url }
        persistBookmarks()
    }

    // ---------------------------------------------------------------- history

    fun addHistory(title: String, url: String) {
        if (!saveHistory) return
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        history.removeAll { it.url == url }
        history.add(0, HistoryEntry(title.ifBlank { url }, url))
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        persistHistory()
    }

    fun removeHistory(url: String) {
        history.removeAll { it.url == url }
        persistHistory()
    }

    fun clearHistory() {
        history.clear()
        persistHistory()
    }

    // ---------------------------------------------------------------- quick links (home shortcuts)

    fun addQuickLink(title: String, url: String) {
        if (url.isBlank()) return
        val id = "q-${System.currentTimeMillis()}"
        quickLinks.add(QuickLink(id, title.ifBlank { url }, url, quickLinks.size % 8))
        persistQuickLinks()
    }

    fun removeQuickLink(id: String) {
        quickLinks.removeAll { it.id == id }
        persistQuickLinks()
    }

    fun resetQuickLinks() {
        quickLinks.clear()
        quickLinks.addAll(defaultQuickLinks())
        persistQuickLinks()
    }

    // ---------------------------------------------------------------- downloads

    fun addDownload(item: DownloadItem) {
        downloads.add(0, item)
        while (downloads.size > MAX_DOWNLOADS) downloads.removeAt(downloads.lastIndex)
        persistDownloads()
    }

    fun clearDownloads() {
        downloads.clear()
        persistDownloads()
    }

    // ---------------------------------------------------------------- persistence

    private fun loadAll() {
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_BOOKMARKS, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                bookmarks.add(Bookmark(o.optString("title"), o.optString("url"), o.optLong("addedAt")))
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_HISTORY, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                history.add(HistoryEntry(o.optString("title"), o.optString("url"), o.optLong("visitedAt")))
            }
        }
        runCatching {
            val raw = prefs.getString(KEY_QUICK_LINKS, null)
            if (raw == null) {
                quickLinks.addAll(defaultQuickLinks())
            } else {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    quickLinks.add(
                        QuickLink(
                            o.optString("id"),
                            o.optString("title"),
                            o.optString("url"),
                            o.optInt("colorIndex"),
                        ),
                    )
                }
            }
        }
        runCatching {
            val arr = JSONArray(prefs.getString(KEY_DOWNLOADS, "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                downloads.add(
                    DownloadItem(
                        o.optLong("id"),
                        o.optString("fileName"),
                        o.optString("url"),
                        o.optLong("startedAt"),
                    ),
                )
            }
        }
    }

    private fun persistBookmarks() {
        val arr = JSONArray()
        bookmarks.forEach {
            arr.put(JSONObject().put("title", it.title).put("url", it.url).put("addedAt", it.addedAt))
        }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    private fun persistHistory() {
        val arr = JSONArray()
        history.forEach {
            arr.put(JSONObject().put("title", it.title).put("url", it.url).put("visitedAt", it.visitedAt))
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun persistQuickLinks() {
        val arr = JSONArray()
        quickLinks.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("url", it.url)
                    .put("colorIndex", it.colorIndex),
            )
        }
        prefs.edit().putString(KEY_QUICK_LINKS, arr.toString()).apply()
    }

    private fun persistDownloads() {
        val arr = JSONArray()
        downloads.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("fileName", it.fileName)
                    .put("url", it.url)
                    .put("startedAt", it.startedAt),
            )
        }
        prefs.edit().putString(KEY_DOWNLOADS, arr.toString()).apply()
    }

    private fun defaultQuickLinks(): List<QuickLink> = listOf(
        QuickLink("q1", "دیجی‌کالا", "https://www.digikala.com", 0),
        QuickLink("q2", "آپارات", "https://www.aparat.com", 1),
        QuickLink("q3", "ورزش سه", "https://www.varzesh3.com", 2),
        QuickLink("q4", "ویکی‌پدیا", "https://fa.wikipedia.org", 3),
        QuickLink("q5", "گیت‌هاب", "https://github.com", 4),
        QuickLink("q6", "گوگل", "https://www.google.com", 5),
    )

    private companion object {
        const val KEY_SEARCH_ENGINE = "search_engine"
        const val KEY_ADBLOCK = "adblock"
        const val KEY_SAVE_HISTORY = "save_history"
        const val KEY_CLEAR_ON_EXIT = "clear_on_exit"
        const val KEY_DATA_SAVER = "data_saver"
        const val KEY_DESKTOP_MODE = "desktop_mode"
        const val KEY_BOOKMARKS = "bookmarks_json"
        const val KEY_HISTORY = "history_json"
        const val KEY_QUICK_LINKS = "quick_links_json"
        const val KEY_DOWNLOADS = "downloads_json"
        const val MAX_HISTORY = 300
        const val MAX_DOWNLOADS = 100
    }
}
