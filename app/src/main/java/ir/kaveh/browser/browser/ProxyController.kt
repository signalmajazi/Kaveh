package ir.kaveh.browser.browser

import android.util.Log
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController as WebViewProxyController
import androidx.webkit.WebViewFeature
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.Executors

/**
 * Routes WebView traffic through the local Xray mixed inbound. When protection is enabled but
 * the core is not running we point the proxy at a dead local port instead of clearing it, so
 * the browser fails closed and never falls back to the direct connection.
 */
object ProxyController {
    const val TAG = "KavehProxy"

    // A port nothing listens on: connections fail immediately instead of leaking directly.
    private const val DEAD_HOST = "127.0.0.1"
    private const val DEAD_PORT = 9

    @Volatile
    private var activePort: Int = 0
    @Volatile
    private var failClosed: Boolean = false

    private val executor = Executors.newSingleThreadExecutor()

    /** True when WebView traffic is expected to go through a proxy rather than direct. */
    fun isProxied(): Boolean = activePort > 0 || failClosed

    /** The local port of the running core, or 0 when it is stopped. */
    fun localPort(): Int = activePort

    /** The HTTP proxy for JVM-side downloads (MediaDownloader), or null when direct. */
    fun javaProxy(): Proxy? {
        if (activePort > 0) {
            return Proxy(Proxy.Type.HTTP, InetSocketAddress(DEAD_HOST, activePort))
        }
        // Fail closed for downloads too: a dead proxy makes the connection fail.
        return if (failClosed) Proxy(Proxy.Type.HTTP, InetSocketAddress(DEAD_HOST, DEAD_PORT)) else null
    }

    /** Points WebView at 127.0.0.1:[port]. */
    fun enable(port: Int) {
        activePort = port
        failClosed = false
        apply(port)
    }

    /**
     * Keeps traffic blocked: if protection is on but the core crashed or is stopped,
     * clear nothing and route to a dead port so no request leaks directly.
     */
    fun block() {
        activePort = 0
        failClosed = true
        apply(DEAD_PORT)
    }

    /** Restores direct browsing (protection explicitly turned off). */
    fun disable() {
        activePort = 0
        failClosed = false
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            runCatching {
                WebViewProxyController.getInstance().clearProxyOverride(executor) { }
            }.onFailure { Log.w(TAG, "Could not clear proxy override", it) }
        }
    }

    private fun apply(port: Int) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            Log.w(TAG, "Proxy override is not supported by this WebView")
            return
        }
        val config = ProxyConfig.Builder()
            .addProxyRule("$DEAD_HOST:$port")
            .build()
        runCatching {
            WebViewProxyController.getInstance().setProxyOverride(config, executor) { }
        }.onFailure { Log.w(TAG, "Could not apply proxy override", it) }
    }
}