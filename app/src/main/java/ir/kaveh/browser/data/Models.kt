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

/** A query the signed-in user searched for; saved only while account saving is on. */
data class RecentSearch(
    val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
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
        SearchEngine("brave", tr("بریو", "Brave Search"), "https://search.brave.com/search?q=%s", "https://search.brave.com"),
        SearchEngine("startpage", tr("استارت‌پیج", "Startpage"), "https://www.startpage.com/sp/search?query=%s", "https://www.startpage.com"),
        SearchEngine("ecosia", tr("اکوشا", "Ecosia"), "https://www.ecosia.org/search?q=%s", "https://www.ecosia.org"),
        SearchEngine("qwant", tr("کوانت", "Qwant"), "https://www.qwant.com/?q=%s", "https://www.qwant.com"),
        SearchEngine("mojeek", tr("مجیک", "Mojeek"), "https://www.mojeek.com/search?q=%s", "https://www.mojeek.com"),
        SearchEngine("yahoo", tr("یاهو", "Yahoo"), "https://search.yahoo.com/search?p=%s", "https://search.yahoo.com"),
        SearchEngine("wikipedia", tr("ویکی‌پدیا", "Wikipedia"), "https://fa.wikipedia.org/w/index.php?search=%s", "https://fa.wikipedia.org"),
        SearchEngine("yep", tr("یپ", "Yep"), "https://yep.com/web?q=%s", "https://yep.com"),
        SearchEngine("searx", tr("سیرکس", "SearXNG"), "https://searx.be/search?q=%s", "https://searx.be"),
        SearchEngine("mullvad", tr("لتا", "Leta"), "https://leta.mullvad.net/search?q=%s", "https://leta.mullvad.net"),
        SearchEngine("aol", tr("ای‌او‌ال", "AOL"), "https://search.aol.com/aol/search?q=%s", "https://search.aol.com"),
        SearchEngine("ask", tr("اسک", "Ask"), "https://www.ask.com/web?q=%s", "https://www.ask.com"),
        SearchEngine("baidu", tr("بایدو", "Baidu"), "https://www.baidu.com/s?wd=%s", "https://www.baidu.com"),
        SearchEngine("naver", tr("نیور", "Naver"), "https://search.naver.com/search.naver?query=%s", "https://search.naver.com"),
        SearchEngine("presearch", tr("پری‌سرچ", "Presearch"), "https://presearch.com/search?q=%s", "https://presearch.com"),
        SearchEngine("swisscows", tr("سوئیس‌کاوز", "Swisscows"), "https://swisscows.com/en/web?query=%s", "https://swisscows.com"),
        SearchEngine("metager", tr("متاگر", "MetaGer"), "https://metager.org/meta/meta.ger3?eingabe=%s", "https://metager.org"),
        SearchEngine("marginalia", tr("مارجینالیا", "Marginalia"), "https://search.marginalia.nu/search?query=%s", "https://search.marginalia.nu"),
        SearchEngine("perplexity", tr("پرپلکسیتی", "Perplexity"), "https://www.perplexity.ai/search?q=%s", "https://www.perplexity.ai"),
        SearchEngine("you", tr("یو", "You.com"), "https://you.com/search?q=%s", "https://you.com"),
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

/** A website the user saved under «سایت‌های من» with an optional category. */
data class UserSite(
    val id: String,
    val title: String,
    val url: String,
    val category: String = "",
    val colorIndex: Int = 0,
    /** Starter entries that can be removed by the user like any other site. */
    val builtIn: Boolean = false,
)

/** Three removable starter sites offered the first time «سایت‌های من» opens. */
val DEFAULT_USER_SITES: List<UserSite>
    get() = listOf(
        UserSite("seed-bale", tr("بله", "Bale"), "https://bale.ai", tr("پیام‌رسان‌ها", "Messaging"), 4, true),
        UserSite("seed-my-gov", tr("دولت من", "My Gov"), "https://my.gov.ir", tr("دولتی", "Government"), 0, true),
        UserSite("seed-sanjesh", tr("سازمان سنجش", "Sanjesh"), "https://sanjesh.org", tr("آموزشی", "Education"), 2, true),
    )

/** Pure helpers for «سایت‌های من»: URL cleanup, default titles and tile colors. */
object UserSites {

    /** Normalizes what the user typed into a usable http(s) URL, or null if it is not a site. */
    fun normalizeUrl(raw: String): String? {
        var text = raw.trim()
        if (text.isEmpty()) return null
        if (!text.startsWith("http://", ignoreCase = true) &&
            !text.startsWith("https://", ignoreCase = true)
        ) {
            text = "https://$text"
        }
        val uri = runCatching { java.net.URI(text) }.getOrNull() ?: return null
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty() || host.any { it.isWhitespace() }) return null
        if (!host.contains('.') && host != "localhost") return null
        return text
    }

    /** A tidy label for a site whose title was left empty. */
    fun titleFromUrl(url: String): String {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty()
        return host.removePrefix("www.").ifBlank { url }
    }

    /** Stable color index for a site, so the same site always gets the same tile color. */
    fun colorFor(url: String): Int {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
        var hash = 7
        for (c in host) hash = hash * 31 + c.code
        return Math.abs(hash) % 8
    }
}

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
