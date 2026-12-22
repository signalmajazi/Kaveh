package ir.kaveh.browser.data

import android.content.Context
import java.util.Locale

/**
 * Simple, memory-cheap host block-list (StevenBlack hosts format, trimmed to top 30k entries).
 * Blocking happens per-request in WebViewClient.shouldInterceptRequest.
 */
object AdBlocker {

    private val hosts = HashSet<String>(32_768)

    @Volatile
    private var loaded = false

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
}
