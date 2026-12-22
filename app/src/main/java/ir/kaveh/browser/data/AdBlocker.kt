package ir.kaveh.browser.data

import android.content.Context
import java.util.Locale

/** Brave-style grouping of everything Kaveh blocks while loading pages. */
enum class AdCategory(val key: String) {
    ADS("ads"),
    TRACKERS("trackers"),
    ANALYTICS("analytics"),
    SOCIAL("social"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): AdCategory =
            entries.firstOrNull { it.key == key } ?: OTHER
    }
}

/**
 * Simple, memory-cheap host block-list (StevenBlack hosts format, trimmed to top 30k entries).
 * Blocking happens per-request in WebViewClient.shouldInterceptRequest and is always on.
 */
object AdBlocker {

    private val hosts = HashSet<String>(32_768)

    @Volatile
    private var loaded = false

    private val adKeywords = listOf(
        "doubleclick", "googlesyndication", "googleadservices", "google-analytics",
        "adservice", "adserver", "adnxs", "adsystem", "amazon-adsystem", "taboola",
        "outbrain", "criteo", "pubmatic", "rubicon", "openx", "adform", "adsafeprotected",
        "propellerads", "popads", "popcash", "mgid", "revcontent", "adcolony", "applovin",
        "unityads", "inmobi", "mopub", "startapp", "adroll", "adsrvr", "advertising",
        "adfox", "ads.yahoo", "yads", "yandex-ads", "adhigh", "ad-delivery", "exoclick",
        "juicyads", "trafficjunky", "hilltopads", "clickadu", "adcash", "banner",
    )

    private val analyticsKeywords = listOf(
        "analytics", "telemetry", "metrics", "measurement", "statcounter", "mixpanel",
        "amplitude", "segment.io", "segment.com", "hotjar", "clarity.ms", "scorecardresearch",
        "quantserve", "comscore", "chartbeat", "newrelic", "datadoghq", "bugsnag",
        "sentry", "crashlytics", "app-measurement", "firebase", "appsflyer", "adjust.com",
        "braze", "onesignal", "pusher", "logrocket", "smartlook",
    )

    private val trackerKeywords = listOf(
        "track", "tracker", "pixel", "beacon", "collect", "telemetry", "sync", "bat.bing",
        "bluekai", "demdex", "krxd", "tidaltv", "mathtag", "agkn", "tapad", "bidswitch",
        "casalemedia", "33across", "sharethrough", "adsafeprotected", "confiant",
        "adsymptotic", "rlcdn", "liadm", "zeotap", "sitescout", "simpli.fi", "quantserve",
        "imrworldwide", "adsrvr", "advertising.com", "contextweb", "gumgum", "indexww",
    )

    private val socialKeywords = listOf(
        "facebook", "fbcdn", "fb.me", "twitter", "t.co", "tiktok", "bytedance",
        "linkedin", "pinterest", "snapchat", "instagram", "reddit", "telegram",
    )

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            runCatching {
                context.assets.open("blocklist.txt").bufferedReader().useLines { lines ->
                    lines.forEach { raw ->
                        val line = raw.trim().lowercase(Locale.ROOT)
                        if (line.isNotEmpty() && !line.startsWith("#")) {
                            hosts.add(line)
                        }
                    }
                }
            }
            loaded = true
        }
    }

    /** Number of domains in the on-device block-list (0 until the list is loaded). */
    val hostCount: Int
        get() = hosts.size

    fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank() || !loaded) return false
        val h = host.lowercase(Locale.ROOT).trimEnd('.')
        if (hosts.contains(h)) return true
        var idx = h.indexOf('.')
        while (idx > 0) {
            val parent = h.substring(idx + 1)
            if (hosts.contains(parent)) return true
            idx = h.indexOf('.', idx + 1)
        }
        return false
    }

    /** Best-effort category for a blocked host so the stats screen can break things down. */
    fun classify(host: String?): AdCategory {
        val h = host?.lowercase(Locale.ROOT).orEmpty()
        if (h.isBlank()) return AdCategory.OTHER
        if (adKeywords.any { h.contains(it) }) return AdCategory.ADS
        if (socialKeywords.any { h.contains(it) }) return AdCategory.SOCIAL
        if (analyticsKeywords.any { h.contains(it) }) return AdCategory.ANALYTICS
        if (trackerKeywords.any { h.contains(it) }) return AdCategory.TRACKERS
        return AdCategory.OTHER
    }
}
