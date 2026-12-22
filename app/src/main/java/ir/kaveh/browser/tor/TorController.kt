package ir.kaveh.browser.tor

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import ir.kaveh.browser.ui.i18n.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

enum class TorPower { OFF, CONNECTING, CONNECTED, ERROR }

enum class TorSecurityLevel(
    private val faTitle: String,
    private val enTitle: String,
    private val faDescription: String,
    private val enDescription: String,
) {
    STANDARD(
        "استاندارد", "Standard",
        "همهٔ قابلیت‌ها فعال است؛ مناسب بیشتر سایت‌ها.", "All features are enabled; works with most sites.",
        "All features are enabled; works with most sites.",
    ),
    SAFER(
        "امن‌تر", "Safer",
        "اسکریپت‌ها فقط روی سایت‌های HTTPS اجرا می‌شوند.", "Scripts run only on HTTPS sites.",
        "Scripts run only on HTTPS sites.",
    ),
    SAFEST(
        "امن‌ترین", "Safest",
        "اسکریپت و تصویر غیرفعال است؛ برای بیشترین حریم خصوصی.", "Scripts and images are disabled; maximum privacy.",
        "Scripts and images are disabled; for maximum privacy.",
    );

    val title: String get() = tr(faTitle, enTitle)
    val description: String get() = tr(faDescription, enDescription)
}

/**
 * Drives the optional "Tor space".
 *
 * Design constraints:
 * - No Tor binary is bundled in the APK. The space connects to a local SOCKS5 proxy exposed by a
 *   separate privacy module app installed by the user (default 127.0.0.1:9050, e.g. Orbot).
 * - While the space is ON, WebView is forced through that SOCKS proxy (androidx.webkit
 *   ProxyController). If the proxy is down the browser fails closed: traffic never falls back
 *   to a direct connection.
 * - Until the user unlocks the space from Settings, no Tor/dark-web wording or screen exists.
 */
class TorController(private val context: Context) {

    private val prefs = context.getSharedPreferences("kaveh_tor", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Gate: the whole Tor space stays hidden until the user explicitly unlocks it. */
    var unlocked by mutableStateOf(prefs.getBoolean(KEY_UNLOCKED, false))
        private set

    var power by mutableStateOf(TorPower.OFF)
        private set

    var lastError by mutableStateOf<String?>(null)
        private set

    var proxyApplied by mutableStateOf(false)
        private set

    var securityLevel by mutableStateOf(loadSecurity())
        private set

    var host by mutableStateOf(prefs.getString(KEY_HOST, DEFAULT_HOST) ?: DEFAULT_HOST)
        private set

    var port by mutableStateOf(prefs.getInt(KEY_PORT, DEFAULT_PORT))
        private set

    /** Called after the space is turned off (free proxy override is cleared). */
    var onTurnedOff: (() -> Unit)? = null

    /** Called after the space is turned on and the fail-closed proxy is installed. */
    var onTurnedOn: (() -> Unit)? = null

    private val providerSupported: Boolean
        get() = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)

    /** Space is ON in any state other than OFF (including CONNECTING and ERROR). */
    val isArmed: Boolean
        get() = power != TorPower.OFF

    /** True while navigation must be blocked instead of risking a direct connection. */
    val isBlocking: Boolean
        get() = power == TorPower.CONNECTING || power == TorPower.ERROR

    fun unlock() {
        unlocked = true
        prefs.edit().putBoolean(KEY_UNLOCKED, true).apply()
    }

    fun updateSecurityLevel(level: TorSecurityLevel) {
        securityLevel = level
        prefs.edit().putString(KEY_SECURITY, level.name).apply()
    }

    fun setProxyAddress(newHost: String, newPort: Int): Boolean {
        val trimmed = newHost.trim()
        if (trimmed.isEmpty() || newPort !in 1..65535) return false
        host = trimmed
        port = newPort
        prefs.edit().putString(KEY_HOST, trimmed).putInt(KEY_PORT, newPort).apply()
        return true
    }

    /** Re-applies the fail-closed proxy if the space was ON when the app was last closed. */
    fun onAppStart() {
        if (!unlocked) return
        if (prefs.getBoolean(KEY_WANT_ON, false)) {
            power = TorPower.OFF
            turnOn()
        }
    }

    fun turnOn() {
        if (!unlocked) return
        if (power == TorPower.CONNECTING || power == TorPower.CONNECTED) return
        if (!providerSupported) {
            power = TorPower.ERROR
            lastError = tr(
                "WebView این دستگاه از پروکسی پشتیبانی نمی‌کند؛ WebView را به‌روزرسانی کنید.",
                "This device's WebView does not support proxies; please update WebView.",
            )
            return
        }
        lastError = null
        power = TorPower.CONNECTING
        prefs.edit().putBoolean(KEY_WANT_ON, true).apply()

        applyProxyOverride { applied ->
            if (!applied) {
                power = TorPower.ERROR
                lastError = tr("اعمال پروکسی ممکن نشد.", "Could not apply the proxy.")
                return@applyProxyOverride
            }
            onTurnedOn?.invoke()
            scope.launch {
                var reachable = false
                for (i in 0 until 5) {
                    if (power != TorPower.CONNECTING) return@launch
                    reachable = withContext(Dispatchers.IO) { canConnect(host, port) }
                    if (reachable) break
                    if (i < 4) delay(1200)
                }
                if (power != TorPower.CONNECTING) return@launch
                if (reachable) {
                    power = TorPower.CONNECTED
                    lastError = null
                } else {
                    power = TorPower.ERROR
                    lastError = tr(
                        "ماژول تور روی $host:$port پاسخ نمی‌دهد. Orbot را باز کنید و اتصال را روشن کنید.",
                        "The Tor module at $host:$port is not responding. Open Orbot and turn its connection on.",
                    )
                }
            }
        }
    }

    fun turnOff() {
        prefs.edit().putBoolean(KEY_WANT_ON, false).apply()
        if (!proxyApplied) {
            power = TorPower.OFF
            lastError = null
            onTurnedOff?.invoke()
            return
        }
        clearProxyOverride {
            proxyApplied = false
            power = TorPower.OFF
            lastError = null
            onTurnedOff?.invoke()
        }
    }

    /**
     * Completely disables the Tor space: disconnects the fail-closed proxy, wipes every Tor
     * preference (gate, proxy address, security level), closes the open tabs through
     * [onTurnedOff] and locks the space again so it stays hidden until the user enables it anew.
     */
    fun disableSpace(onDone: () -> Unit = {}) {
        prefs.edit().clear().apply()
        unlocked = false
        securityLevel = TorSecurityLevel.STANDARD
        host = DEFAULT_HOST
        port = DEFAULT_PORT
        lastError = null
        fun finish() {
            proxyApplied = false
            power = TorPower.OFF
            unlocked = false
            lastError = null
            onTurnedOff?.invoke()
            onDone()
        }
        if (!proxyApplied) {
            finish()
            return
        }
        clearProxyOverride { finish() }
    }

    /** Turns the space off without invoking the cleanup callback (used when the app is closing). */
    fun shutdown() {
        prefs.edit().putBoolean(KEY_WANT_ON, false).apply()
        runCatching { clearProxyOverride { proxyApplied = false; power = TorPower.OFF } }
    }

    private fun applyProxyOverride(onDone: (Boolean) -> Unit) {
        try {
            val config = ProxyConfig.Builder()
                .addProxyRule("socks://$host:$port")
                .build()
            ProxyController.getInstance().setProxyOverride(
                config,
                ContextCompat.getMainExecutor(context),
            ) {
                proxyApplied = true
                onDone(true)
            }
        } catch (t: Throwable) {
            proxyApplied = false
            onDone(false)
        }
    }

    private fun clearProxyOverride(onDone: () -> Unit) {
        try {
            ProxyController.getInstance().clearProxyOverride(
                ContextCompat.getMainExecutor(context),
            ) {
                proxyApplied = false
                onDone()
            }
        } catch (t: Throwable) {
            proxyApplied = false
            onDone()
        }
    }

    private fun canConnect(host: String, port: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 1200)
                true
            }
        } catch (t: Throwable) {
            false
        }
    }

    private fun loadSecurity(): TorSecurityLevel {
        val name = prefs.getString(KEY_SECURITY, TorSecurityLevel.STANDARD.name)
        return TorSecurityLevel.entries.firstOrNull { it.name == name } ?: TorSecurityLevel.STANDARD
    }

    companion object {
        const val DEFAULT_HOST = "127.0.0.1"
        const val DEFAULT_PORT = 9050
        const val TOR_MODULE_PACKAGE = "org.torproject.android"

        private const val KEY_UNLOCKED = "unlocked"
        private const val KEY_WANT_ON = "want_on"
        private const val KEY_SECURITY = "security"
        private const val KEY_HOST = "host"
        private const val KEY_PORT = "port"

        /** Opens the user-installed privacy module app (Orbot) if present. */
        fun openModuleApp(context: Context): Boolean {
            val intent = context.packageManager.getLaunchIntentForPackage(TOR_MODULE_PACKAGE) ?: return false
            return try {
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (t: Throwable) {
                false
            }
        }
    }
}
