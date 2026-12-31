package ir.kaveh.browser.proxy

import java.util.UUID

/**
 * One proxy server the user added. Supports everything Xray-core can dial:
 * VLESS, VMess, Trojan, Shadowsocks, SOCKS, HTTP and WireGuard outbounds, with TCP/WebSocket/
 * gRPC/HTTPUpgrade/XHTTP/mKCP transports and none/TLS/REALITY security.
 */
data class ServerProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    /** vless | vmess | trojan | ss | socks | http | wireguard */
    val protocol: String = "vless",
    val address: String = "",
    val port: Int = 443,
    /** VLESS/VMess UUID or Trojan/SS/SOCKS/HTTP password. */
    val credential: String = "",
    /** VLESS flow, e.g. xtls-rprx-vision. */
    val flow: String = "",
    /** VMess alterId / SS method / etc. */
    val method: String = "auto",
    /** tcp | ws | grpc | httpupgrade | xhttp | kcp | h2 | quic */
    val network: String = "tcp",
    /** none | tls | reality */
    val security: String = "none",
    val sni: String = "",
    val alpn: String = "",
    val fingerprint: String = "chrome",
    /** REALITY public key and short id. */
    val publicKey: String = "",
    val shortId: String = "",
    val spiderX: String = "/",
    /** Transport path / gRPC service name / host header. */
    val path: String = "",
    val host: String = "",
    val headerType: String = "none",
    /** Shadowsocks 2022 / WireGuard extras. */
    val ssPlugin: String = "",
    val wgPrivateKey: String = "",
    val wgPeerPublicKey: String = "",
    val wgPresharedKey: String = "",
    val wgAddress: String = "172.16.0.2/32",
    val wgMtu: Int = 1280,
    val allowInsecure: Boolean = false,
    val muxEnabled: Boolean = false,
    val muxConcurrency: Int = 8,
    /** Optional label group for the user's own list. */
    val group: String = "",
    /** Last measured latency in milliseconds (0 = unknown), stored for sorting. */
    val lastPingMs: Int = 0,
) {
    fun displayName(): String = name.ifBlank { address.ifBlank { "Server" } }

    /** Shareable link back to the server (used for QR codes and export). */
    fun toShareLink(): String = ShareLink.encode(this)

    fun toJson(): JsonValue.Obj = Json.obj(
        "id" to id, "name" to name, "protocol" to protocol, "address" to address,
        "port" to port, "credential" to credential, "flow" to flow, "method" to method,
        "network" to network, "security" to security, "sni" to sni, "alpn" to alpn,
        "fingerprint" to fingerprint, "publicKey" to publicKey, "shortId" to shortId,
        "spiderX" to spiderX, "path" to path, "host" to host, "headerType" to headerType,
        "ssPlugin" to ssPlugin, "wgPrivateKey" to wgPrivateKey, "wgPeerPublicKey" to wgPeerPublicKey,
        "wgPresharedKey" to wgPresharedKey, "wgAddress" to wgAddress, "wgMtu" to wgMtu,
        "allowInsecure" to allowInsecure, "muxEnabled" to muxEnabled,
        "muxConcurrency" to muxConcurrency, "group" to group, "lastPingMs" to lastPingMs,
    )

    companion object {
        fun fromJson(o: JsonValue.Obj): ServerProfile? {
            val address = o.str("address")?.trim().orEmpty()
            if (address.isBlank()) return null
            return ServerProfile(
                id = o.str("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                name = o.str("name").orEmpty(),
                protocol = o.str("protocol")?.lowercase()?.takeIf { it.isNotBlank() } ?: "vless",
                address = address,
                port = o.int("port") ?: 443,
                credential = o.str("credential").orEmpty(),
                flow = o.str("flow").orEmpty(),
                method = o.str("method")?.takeIf { it.isNotBlank() } ?: "auto",
                network = o.str("network")?.lowercase()?.takeIf { it.isNotBlank() } ?: "tcp",
                security = o.str("security")?.lowercase()?.takeIf { it.isNotBlank() } ?: "none",
                sni = o.str("sni").orEmpty(),
                alpn = o.str("alpn").orEmpty(),
                fingerprint = o.str("fingerprint")?.takeIf { it.isNotBlank() } ?: "chrome",
                publicKey = o.str("publicKey").orEmpty(),
                shortId = o.str("shortId").orEmpty(),
                spiderX = o.str("spiderX")?.takeIf { it.isNotBlank() } ?: "/",
                path = o.str("path").orEmpty(),
                host = o.str("host").orEmpty(),
                headerType = o.str("headerType")?.takeIf { it.isNotBlank() } ?: "none",
                ssPlugin = o.str("ssPlugin").orEmpty(),
                wgPrivateKey = o.str("wgPrivateKey").orEmpty(),
                wgPeerPublicKey = o.str("wgPeerPublicKey").orEmpty(),
                wgPresharedKey = o.str("wgPresharedKey").orEmpty(),
                wgAddress = o.str("wgAddress")?.takeIf { it.isNotBlank() } ?: "172.16.0.2/32",
                wgMtu = o.int("wgMtu") ?: 1280,
                allowInsecure = o.boolean("allowInsecure") ?: false,
                muxEnabled = o.boolean("muxEnabled") ?: false,
                muxConcurrency = o.int("muxConcurrency") ?: 8,
                group = o.str("group").orEmpty(),
                lastPingMs = o.int("lastPingMs") ?: 0,
            )
        }
    }
}

/** Global routing / DNS / uTLS choices saved alongside the server list. */
data class ProxyOptions(
    /** all | bypass-local */
    val routing: String = "all",
    /** system-tunnel DNS (via proxy) | builtin */
    val remoteDns: Boolean = true,
    val uTlsFingerprint: String = "chrome",
    /** Fail closed: block direct traffic whenever protection is on but the core is stopped. */
    val killSwitch: Boolean = true,
    /** Block UDP 443 (QUIC) so browsers don't bypass a TCP proxy with HTTP/3. */
    val blockQuic: Boolean = false,
) {
    fun toJson(): JsonValue.Obj = Json.obj(
        "routing" to routing, "remoteDns" to remoteDns,
        "uTlsFingerprint" to uTlsFingerprint, "killSwitch" to killSwitch,
        "blockQuic" to blockQuic,
    )
}
