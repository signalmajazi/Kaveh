package ir.kaveh.browser.proxy

/**
 * Builds an Xray-core client JSON config with a loopback-only mixed inbound and a single
 * upstream outbound. Pure Kotlin so it can be unit-tested without Android.
 */
object XrayConfig {

    /** Turns the user's choice into Xray's stream network name. */
    fun networkName(network: String): String = when (network.lowercase()) {
        "ws", "websocket" -> "ws"
        "grpc" -> "grpc"
        "httpupgrade" -> "httpupgrade"
        "xhttp", "splithttp" -> "xhttp"
        "kcp", "mkcp" -> "kcp"
        "h2", "http" -> "h2"
        "quic" -> "quic"
        else -> "raw"
    }

    fun build(profile: ServerProfile, port: Int, options: ProxyOptions): String {
        val outbound = outbound(profile, options)
        // Explicit private ranges instead of "geoip:private": geoip.dat is not bundled inside
        // the gomobile library, so a geoip rule makes xray-core fail to start on a phone.
        val routingRules = ArrayList<Any?>()
        if (options.routing != "all") {
            routingRules.add(Json.obj(
                "type" to "field",
                "ip" to Json.arr(listOf(
                    "10.0.0.0/8",
                    "172.16.0.0/12",
                    "192.168.0.0/16",
                    "127.0.0.0/8",
                    "169.254.0.0/16",
                    "100.64.0.0/10",
                    "::1/128",
                    "fc00::/7",
                    "fe80::/10",
                )),
                "outboundTag" to "direct",
            ))
        }
        // Blocking QUIC (UDP 443) avoids losing WebView traffic to HTTP/3 which some upstreams
        // handle poorly through TCP-only transports.
        if (options.blockQuic) {
            routingRules.add(Json.obj(
                "type" to "field",
                "network" to "udp",
                "port" to "443",
                "outboundTag" to "block",
            ))
        }

        val root = LinkedHashMap<String, Any?>()
        root["log"] = Json.obj("loglevel" to "warning")
        if (options.remoteDns) {
            root["dns"] = Json.obj(
                "servers" to Json.arr(listOf("https://1.1.1.1/dns-query", "https://dns.google/dns-query")),
                "queryStrategy" to "UseIP",
            )
        }
        root["inbounds"] = Json.arr(listOf(
            Json.obj(
                "tag" to "mixed-in",
                "listen" to "127.0.0.1",
                "port" to port,
                "protocol" to "mixed",
                "settings" to Json.obj("auth" to "noauth", "udp" to true),
                "sniffing" to Json.obj(
                    "enabled" to true,
                    "destOverride" to Json.arr(listOf("http", "tls", "quic")),
                    "routeOnly" to false,
                ),
            ),
        ))
        root["outbounds"] = Json.arr(listOf(
            outbound,
            Json.obj("tag" to "direct", "protocol" to "freedom", "settings" to Json.obj("domainStrategy" to "AsIs")),
            Json.obj("tag" to "block", "protocol" to "blackhole", "settings" to Json.obj()),
        ))
        if (routingRules.isNotEmpty()) {
            root["routing"] = Json.obj(
                "domainStrategy" to "IPIfNonMatch",
                "rules" to Json.arr(routingRules),
            )
        }
        return Json.stringify(Json.wrap(root))
    }

    /** Xray rejects an empty/placeholder method for Shadowsocks, so fall back to a safe default. */
    private fun ssMethod(method: String): String {
        val m = method.trim().lowercase()
        return if (m.isBlank() || m == "auto") "aes-256-gcm" else method.trim()
    }

    /**
     * VLESS "xtls-rprx-vision" only makes sense on raw/TCP with TLS or REALITY. Xray rejects
     * or mis-handles that flow on WebSocket/gRPC, so drop it instead of breaking the core.
     */
    private fun vlessFlow(profile: ServerProfile): String {
        val flow = profile.flow.trim()
        if (flow.isEmpty()) return ""
        val network = networkName(profile.network)
        val secure = profile.security == "tls" || profile.security == "reality"
        val raw = network == "raw"
        return if (raw && secure) flow else ""
    }

    private fun outbound(profile: ServerProfile, options: ProxyOptions): JsonValue.Obj {
        val settings: Any? = when (profile.protocol) {
            "vless" -> Json.obj(
                "vnext" to Json.arr(listOf(
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                        "users" to Json.arr(listOf(
                            Json.obj(
                                "id" to profile.credential,
                                "encryption" to "none",
                                "flow" to vlessFlow(profile),
                            ),
                        )),
                    ),
                )),
            )
            "vmess" -> Json.obj(
                "vnext" to Json.arr(listOf(
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                        "users" to Json.arr(listOf(
                            Json.obj(
                                "id" to profile.credential,
                                "alterId" to 0,
                                "security" to profile.method.ifBlank { "auto" },
                            ),
                        )),
                    ),
                )),
            )
            "trojan" -> Json.obj(
                "servers" to Json.arr(listOf(
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                        "password" to profile.credential,
                    ),
                )),
            )
            "ss" -> Json.obj(
                "servers" to Json.arr(listOf(
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                        "method" to ssMethod(profile.method),
                        "password" to profile.credential,
                    ),
                )),
            )
            "socks", "http" -> {
                val user = profile.credential.substringBefore(':', "")
                val pass = profile.credential.substringAfter(':', "")
                val server = if (user.isNotBlank()) {
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                        "users" to Json.arr(listOf(Json.obj("user" to user, "pass" to pass))),
                    )
                } else {
                    Json.obj(
                        "address" to profile.address,
                        "port" to profile.port,
                    )
                }
                Json.obj("servers" to Json.arr(listOf(server)))
            }
            "wireguard" -> {
                val address = profile.wgAddress.ifBlank { "172.16.0.2/32" }
                val peer = LinkedHashMap<String, Any?>()
                peer["publicKey"] = profile.wgPeerPublicKey
                peer["endpoint"] = "${profile.address}:${profile.port}"
                if (profile.wgPresharedKey.isNotBlank()) peer["preSharedKey"] = profile.wgPresharedKey
                Json.obj(
                    "secretKey" to profile.wgPrivateKey.ifBlank { profile.credential },
                    "address" to Json.arr(listOf(address)),
                    "mtu" to profile.wgMtu.coerceAtLeast(576),
                    "peers" to Json.arr(listOf(Json.obj(*peer.toList().toTypedArray()))),
                )
            }
            else -> Json.obj()
        }

        val stream = streamSettings(profile, options)
        return Json.obj(
            "tag" to "proxy",
            "protocol" to profile.protocol,
            "settings" to settings,
            "streamSettings" to stream,
            "mux" to Json.obj(
                "enabled" to profile.muxEnabled,
                "concurrency" to profile.muxConcurrency,
            ),
        )
    }

    private fun streamSettings(profile: ServerProfile, options: ProxyOptions): JsonValue.Obj {
        val network = networkName(profile.network)
        val fingerprint = profile.fingerprint.ifBlank { options.uTlsFingerprint }
        val map = LinkedHashMap<String, Any?>()
        map["network"] = network
        map["security"] = when (profile.security) {
            "tls" -> "tls"
            "reality" -> "reality"
            else -> "none"
        }
        if (profile.security == "tls") {
            val tls = LinkedHashMap<String, Any?>()
            if (profile.sni.isNotBlank()) tls["serverName"] = profile.sni else if (profile.host.isNotBlank()) tls["serverName"] = profile.host
            if (profile.allowInsecure) tls["allowInsecure"] = true
            if (profile.alpn.isNotBlank()) tls["alpn"] = Json.arr(profile.alpn.split(',').map { it.trim() })
            if (fingerprint.isNotBlank()) tls["fingerprint"] = fingerprint
            map["tlsSettings"] = Json.obj(*tls.toList().toTypedArray())
        } else if (profile.security == "reality") {
            val reality = LinkedHashMap<String, Any?>()
            reality["serverName"] = profile.sni.ifBlank { profile.host }
            reality["fingerprint"] = fingerprint.ifBlank { "chrome" }
            reality["publicKey"] = profile.publicKey
            reality["shortId"] = profile.shortId
            reality["spiderX"] = profile.spiderX.ifBlank { "/" }
            map["realitySettings"] = Json.obj(*reality.toList().toTypedArray())
        }

        when (network) {
            "ws" -> {
                val ws = LinkedHashMap<String, Any?>()
                ws["path"] = profile.path.ifBlank { "/" }
                if (profile.host.isNotBlank()) {
                    ws["host"] = profile.host
                    ws["headers"] = Json.obj("Host" to profile.host)
                }
                ws["maxEarlyData"] = 0
                map["wsSettings"] = Json.obj(*ws.toList().toTypedArray())
            }
            "grpc" -> map["grpcSettings"] = Json.obj(
                "serviceName" to profile.path.removePrefix("/"),
                "multiMode" to false,
            )
            "httpupgrade" -> map["httpupgradeSettings"] = Json.obj(
                "path" to profile.path.ifBlank { "/" },
                "host" to profile.host,
            )
            "xhttp" -> map["xhttpSettings"] = Json.obj(
                "path" to profile.path.ifBlank { "/" },
                "host" to profile.host,
                "mode" to "auto",
            )
            "kcp" -> map["kcpSettings"] = Json.obj(
                "header" to Json.obj("type" to profile.headerType.ifBlank { "none" }),
                "seed" to "",
            )
            "h2" -> map["httpSettings"] = Json.obj(
                "path" to profile.path.ifBlank { "/" },
                "host" to Json.arr(listOf(profile.host.ifBlank { profile.sni })),
            )
            "quic" -> map["quicSettings"] = Json.obj(
                "security" to "none",
                "key" to "",
                "header" to Json.obj("type" to profile.headerType.ifBlank { "none" }),
            )
            else -> {
                if (profile.headerType.isNotBlank() && profile.headerType != "none") {
                    map["rawSettings"] = Json.obj(
                        "header" to Json.obj("type" to profile.headerType),
                    )
                }
            }
        }
        return Json.obj(*map.toList().toTypedArray())
    }
}