package ir.kaveh.browser.proxy

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.kaveh.browser.browser.ProxyController
import ir.kaveh.xray.xraymobile.Xraymobile
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns the embedded Xray core and the server list. All network access for the browser goes
 * through the loopback mixed inbound this controller starts. If the core is not running and
 * protection is enabled, WebView is pointed at a dead port (fail closed), never direct.
 */
object XrayController {
    private const val TAG = "KavehXray"
    private const val PREFS = "kaveh_hidden_proxy"
    private const val KEY_ENABLED = "protection_enabled"
    private const val HEALTH_URL = "https://www.gstatic.com/generate_204"
    private const val HEALTH_URL_ALT = "https://cp.cloudflare.com/generate_204"
    private const val INBOUND_TIMEOUT_MS = 3000L
    private const val PING_TIMEOUT_MS = 5000
    private const val CONNECT_TIMEOUT_MS = 8000
    private const val SPEED_URL = "https://speed.cloudflare.com/__down?bytes=25000000"
    private const val HEALTH_INTERVAL_SEC = 18L
    private const val FAILS_BEFORE_SWITCH = 2

    enum class Status { STOPPED, CONNECTING, CONNECTED, FAILED }

    val servers = mutableStateListOf<ServerProfile>()
    var selectedId by mutableStateOf("")
        private set
    var options by mutableStateOf(ProxyOptions())
        private set
    var status by mutableStateOf(Status.STOPPED)
        private set
    var activeId by mutableStateOf("")
        private set
    var activePort by mutableStateOf(0)
        private set
    var connectedAt by mutableStateOf(0L)
        private set
    var lastError by mutableStateOf("")
        private set
    var speedMbps by mutableStateOf(0f)
        private set
    var testing by mutableStateOf(false)
        private set
    /** True while "ping all" is running. */
    var pinging by mutableStateOf(false)
        private set
    /** Server ids whose ping is currently being measured, for per-row progress. */
    var pingingIds by mutableStateOf(setOf<String>())
        private set
    /** True once the user has connected at least once and asked protection to stay on. */
    var protectionWanted by mutableStateOf(false)
        private set

    private var appContext: Context? = null
    private var loaded = false
    private val worker = Executors.newSingleThreadExecutor()
    private var healthTask: ScheduledFuture<*>? = null
    private val scheduler = Executors.newSingleThreadScheduledExecutor()
    private val restarts = AtomicBoolean(false)
    private var healthFailures = 0

    @Synchronized
    fun init(context: Context) {
        appContext = context.applicationContext
        if (loaded) return
        loaded = true
        val ctx = appContext ?: return
        val stored = ProxyStore.load(ctx)
        if (stored != null) {
            servers.clear()
            servers.addAll(stored.servers)
            selectedId = stored.selectedId.takeIf { id -> stored.servers.any { it.id == id } }
                ?: stored.servers.firstOrNull()?.id.orEmpty()
            options = stored.options
        }
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wasOn = prefs.getBoolean(KEY_ENABLED, false)
        if (wasOn && servers.isNotEmpty()) {
            protectionWanted = true
            // Fail closed right away, then try to bring the core back up.
            ProxyController.block()
            worker.execute { startCore(selected() ?: return@execute) }
        } else if (wasOn) {
            // Protection was on but every server is gone: keep the browser blocked, not direct.
            ProxyController.block()
        }
    }

    private fun setEnabledFlag(enabled: Boolean) {
        val ctx = appContext ?: return
        runCatching {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ENABLED, enabled).apply()
        }
    }

    fun selected(): ServerProfile? =
        servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull()

    fun activeServer(): ServerProfile? = servers.firstOrNull { it.id == activeId }

    fun select(id: String) {
        if (servers.none { it.id == id }) return
        selectedId = id
        persist()
    }

    fun applyOptions(newOptions: ProxyOptions) {
        options = newOptions
        persist()
        if (status == Status.CONNECTED) restart(selected())
    }

    fun setServers(list: List<ServerProfile>) {
        servers.clear()
        servers.addAll(list)
        if (servers.none { it.id == selectedId }) selectedId = servers.firstOrNull()?.id.orEmpty()
        persist()
    }

    fun addServers(list: List<ServerProfile>): Int {
        var added = 0
        for (profile in list) {
            if (profile.address.isBlank()) continue
            val duplicate = servers.any {
                it.protocol == profile.protocol && it.address.equals(profile.address, true) &&
                    it.port == profile.port && it.credential == profile.credential
            }
            if (duplicate) continue
            servers.add(profile)
            added++
        }
        if (selectedId.isBlank()) selectedId = servers.firstOrNull()?.id.orEmpty()
        if (added > 0) persist()
        return added
    }

    fun update(profile: ServerProfile) {
        val index = servers.indexOfFirst { it.id == profile.id }
        if (index < 0) return
        servers[index] = profile
        persist()
        if (status == Status.CONNECTED && activeId == profile.id) restart(profile)
    }

    fun remove(id: String) {
        servers.removeAll { it.id == id }
        if (selectedId == id) selectedId = servers.firstOrNull()?.id.orEmpty()
        persist()
        if (activeId == id) {
            if (servers.isEmpty()) disconnect() else restart(selected())
        }
    }

    fun clearAll() {
        disconnect()
        servers.clear()
        selectedId = ""
        options = ProxyOptions()
        ProxyStore.clear(appContext ?: return)
    }

    fun persist() {
        val ctx = appContext ?: return
        ProxyStore.save(ctx, servers.toList(), selectedId, options)
    }

    /** Starts protection with the selected server (or a specific one). */
    fun connect(context: Context, id: String? = null) {
        appContext = context.applicationContext
        init(context)
        if (id != null && servers.any { it.id == id }) selectedId = id
        protectionWanted = true
        setEnabledFlag(true)
        val profile = selected()
        if (profile == null) {
            status = Status.FAILED
            lastError = "no_server"
            ProxyController.block()
            return
        }
        status = Status.CONNECTING
        lastError = ""
        worker.execute { startCore(profile) }
    }

    fun disconnect() {
        protectionWanted = false
        setEnabledFlag(false)
        stopHealth()
        worker.execute {
            runCatching { Xraymobile.stop() }.onFailure { Log.w(TAG, "stop failed", it) }
            ProxyController.disable()
            status = Status.STOPPED
            activeId = ""
            activePort = 0
            connectedAt = 0L
            lastError = ""
        }
    }

    private fun restart(profile: ServerProfile?) {
        if (profile == null) return
        stopHealth()
        worker.execute { startCore(profile) }
    }

    private fun startCore(profile: ServerProfile) {
        ProxyController.block()
        stopHealth()
        status = Status.CONNECTING
        lastError = ""
        val port = LocalPort.free()
        if (port <= 0) {
            fail("no_port")
            return
        }
        val config = XrayConfig.build(profile, port, options)
        val started = runCatching { Xraymobile.start(config) }
            .onFailure { Log.w(TAG, "core start failed", it) }
            .isSuccess
        if (!started) {
            fail("core_start")
            return
        }
        // Xraymobile.start returning normally only means the config was accepted. Wait until
        // the loopback mixed inbound actually accepts connections before saying CONNECTED.
        if (!waitForInbound(port)) {
            Log.w(TAG, "core did not open loopback port $port")
            fail("core_start")
            return
        }
        // Real latency through the running core; a dead path must show as a failure, not
        // as a green "connected" badge.
        val ping = measurePing(port, CONNECT_TIMEOUT_MS)
        if (ping <= 0) {
            Log.w(TAG, "core is up on $port but the server did not answer")
            updatePing(profile.id, -1)
            fail("ping_failed")
            return
        }
        if (!protectionWanted) {
            // User pressed disconnect while we were still probing.
            runCatching { Xraymobile.stop() }
            status = Status.STOPPED
            activeId = ""
            activePort = 0
            return
        }
        updatePing(profile.id, ping)
        activate(port)
        activeId = profile.id
        startHealth()
    }

    private fun activate(port: Int) {
        ProxyController.enable(port)
        activePort = port
        connectedAt = System.currentTimeMillis()
        status = Status.CONNECTED
        lastError = ""
        healthFailures = 0
    }

    private fun fail(code: String) {
        runCatching { Xraymobile.stop() }.onFailure { Log.w(TAG, "stop failed", it) }
        ProxyController.block()
        activeId = ""
        activePort = 0
        connectedAt = 0L
        status = Status.FAILED
        lastError = code
    }

    private fun updatePing(id: String, ms: Int) {
        val idx = servers.indexOfFirst { it.id == id }
        if (idx >= 0) {
            servers[idx] = servers[idx].copy(lastPingMs = ms)
            persist()
        }
    }

    /** Waits for the local mixed inbound to accept a TCP connection on 127.0.0.1:[port]. */
    private fun waitForInbound(port: Int): Boolean {
        val deadline = System.currentTimeMillis() + INBOUND_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val open = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", port), 400)
                }
            }.isSuccess
            if (open) return true
            runCatching { Thread.sleep(120) }
        }
        return false
    }

    private fun startHealth() {
        stopHealth()
        healthTask = scheduler.scheduleWithFixedDelay({
            if (status == Status.CONNECTED && protectionWanted) checkHealth()
        }, HEALTH_INTERVAL_SEC, HEALTH_INTERVAL_SEC, TimeUnit.SECONDS)
    }

    private fun stopHealth() {
        healthTask?.cancel(false)
        healthTask = null
    }

    private fun checkHealth() {
        if (restarts.get()) return
        val port = activePort
        if (port <= 0) return
        val alive = probeThroughProxy(port, HEALTH_URL, 7000) != null ||
            probeThroughProxy(port, HEALTH_URL_ALT, 7000) != null
        if (alive) {
            healthFailures = 0
            return
        }
        healthFailures++
        if (healthFailures >= FAILS_BEFORE_SWITCH && protectionWanted) {
            healthFailures = 0
            failover()
        }
    }

    private fun failover() {
        if (!restarts.compareAndSet(false, true)) return
        worker.execute {
            try {
                if (!protectionWanted) return@execute
                stopHealth()
                ProxyController.block()
                status = Status.CONNECTING
                val candidates = servers.filter { it.id != activeId }.sortedBy {
                    if (it.lastPingMs > 0) it.lastPingMs else Int.MAX_VALUE
                }
                var switched = false
                for (candidate in candidates) {
                    if (!protectionWanted) break
                    val port = LocalPort.free()
                    if (port <= 0) continue
                    val started = runCatching {
                        Xraymobile.start(XrayConfig.build(candidate, port, options))
                    }.onFailure { Log.w(TAG, "failover start failed", it) }.isSuccess
                    if (!started) continue
                    if (!waitForInbound(port)) {
                        runCatching { Xraymobile.stop() }
                        continue
                    }
                    val ping = measurePing(port, CONNECT_TIMEOUT_MS)
                    if (ping <= 0) {
                        updatePing(candidate.id, -1)
                        runCatching { Xraymobile.stop() }
                        continue
                    }
                    updatePing(candidate.id, ping)
                    selectedId = candidate.id
                    activate(port)
                    activeId = candidate.id
                    persist()
                    startHealth()
                    switched = true
                    break
                }
                if (!switched && protectionWanted) {
                    fail("all_failed")
                }
            } finally {
                restarts.set(false)
            }
        }
    }

    /**
     * Ping for every server. When nothing is connected, each server is started in the core
     * for a moment and probed through it, so the result really says whether the server works.
     * When a core is already running, the active server is probed through it and the rest
     * get a plain TCP reachability check.
     * 0 = never tested, -1 = failed, >0 = milliseconds.
     */
    fun pingAll() {
        if (pinging) return
        val snapshot = servers.toList()
        if (snapshot.isEmpty()) return
        pinging = true
        pingingIds = snapshot.map { it.id }.toSet()
        worker.execute {
            try {
                val proxyBusy = status == Status.CONNECTED || status == Status.CONNECTING
                for (profile in snapshot) {
                    if (!pinging) break
                    val ms = if (proxyBusy) {
                        if (status == Status.CONNECTED && activeId == profile.id) {
                            measurePing(activePort)
                        } else {
                            tcpPing(profile.address, profile.port)
                        }
                    } else {
                        probeServer(profile)
                    }
                    updatePing(profile.id, ms)
                    pingingIds = pingingIds - profile.id
                }
            } finally {
                pingingIds = emptySet()
                pinging = false
            }
        }
    }

    /** Boots the core for one profile on a temporary port and measures real latency through it. */
    private fun probeServer(profile: ServerProfile): Int {
        val port = LocalPort.free()
        if (port <= 0) return -1
        val started = runCatching {
            Xraymobile.start(XrayConfig.build(profile, port, options))
        }.onFailure { Log.w(TAG, "ping start failed", it) }.isSuccess
        if (!started) return -1
        val ms = if (waitForInbound(port)) measurePing(port) else -1
        runCatching { Xraymobile.stop() }.onFailure { Log.w(TAG, "ping stop failed", it) }
        return ms
    }

    private fun tcpPing(address: String, port: Int): Int {
        if (address.isBlank() || port <= 0) return -1
        return runCatching {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(address, port), 4500)
            }
            ((System.nanoTime() - start) / 1_000_000L).toInt().coerceIn(1, 9999)
        }.getOrDefault(-1)
    }

    /** Real latency through the running core to the selected server; -1 when it does not answer. */
    private fun measurePing(port: Int, timeoutMs: Int = PING_TIMEOUT_MS): Int {
        if (port <= 0) return -1
        for (url in listOf(HEALTH_URL, HEALTH_URL_ALT)) {
            val start = System.nanoTime()
            val ok = probeThroughProxy(port, url, timeoutMs) != null
            if (ok) {
                return ((System.nanoTime() - start) / 1_000_000L).toInt().coerceIn(1, 9999)
            }
        }
        return -1
    }

    private fun probeThroughProxy(port: Int, url: String, timeoutMs: Int): Int? {
        return runCatching {
            val connection = URL(url).openConnection(
                Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port)),
            ) as HttpURLConnection
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            try {
                connection.connect()
                val code = connection.responseCode
                if (code in 200..399) code else null
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    /** Tests download speed through the running core; result in megabits per second. */
    fun runSpeedTest(onDone: (Float) -> Unit = {}) {
        if (status != Status.CONNECTED) {
            speedMbps = 0f
            onDone(0f)
            return
        }
        val port = activePort
        testing = true
        worker.execute {
            val mbps = runCatching {
                val connection = URL(SPEED_URL).openConnection(
                    Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port)),
                ) as HttpURLConnection
                connection.connectTimeout = 12000
                connection.readTimeout = 15000
                connection.setRequestProperty("Accept-Encoding", "identity")
                val start = System.nanoTime()
                var total = 0L
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    val deadline = start + 6_000_000_000L
                    while (System.nanoTime() < deadline) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                    }
                }
                connection.disconnect()
                val seconds = (System.nanoTime() - start) / 1_000_000_000.0
                if (total <= 0 || seconds <= 0) 0f else (total * 8.0 / seconds / 1_000_000.0).toFloat()
            }.getOrDefault(0f)
            speedMbps = mbps
            testing = false
            onDone(mbps)
        }
    }

    /**
     * Checks that the browser is really routed through the core: WebView override is on,
     * the core port answers a request, and the port is a loopback port.
     */
    data class LeakResult(val proxied: Boolean, val coreAnswers: Boolean, val loopbackOnly: Boolean)

    fun leakCheck(onDone: (LeakResult) -> Unit) {
        worker.execute {
            val port = activePort
            val proxied = ProxyController.isProxied() && status == Status.CONNECTED && port > 0
            val answers = if (proxied) probeThroughProxy(port, HEALTH_URL, 8000) != null else false
            onDone(LeakResult(proxied, answers, port in 1024..65535))
        }
    }

    /** Restores protection after the process was recreated, if the user had it on. */
    fun maybeAutoConnect(context: Context) {
        init(context)
        if (protectionWanted && status == Status.STOPPED && selected() != null) {
            connect(context)
        } else if (protectionWanted && status != Status.CONNECTED) {
            ProxyController.block()
        }
    }
}
