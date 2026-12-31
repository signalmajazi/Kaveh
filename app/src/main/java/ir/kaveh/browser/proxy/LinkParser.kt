package ir.kaveh.browser.proxy

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64
import java.util.Locale

/** Parses share links and subscription payloads into [ServerProfile]s. Pure JVM. */
object LinkParser {

    fun parse(input: String): List<ServerProfile> {
        val text = input.trim()
        if (text.isEmpty()) return emptyList()
        val out = ArrayList<ServerProfile>()
        // Direct links separated by whitespace/newlines first.
        val direct = text.split(Regex("\\s+")).mapNotNull { parseLink(it) }
        if (direct.isNotEmpty()) return direct
        // Otherwise treat the whole payload as a base64 subscription.
        val decoded = decodeBase64(text) ?: return emptyList()
        for (line in decoded.split('\n', '\r')) {
            val clean = line.trim()
            if (clean.isEmpty() || clean.startsWith("#")) continue
            parseLink(clean)?.let { out.add(it) }
        }
        return out
    }

    fun parseLink(line: String): ServerProfile? {
        val raw = line.trim()
        if (raw.isEmpty()) return null
        val scheme = raw.substringBefore("://", "").lowercase(Locale.US)
        return when (scheme) {
            "vless" -> parseVless(raw)
            "trojan" -> parseTrojan(raw)
            "vmess" -> parseVmess(raw)
            "ss" -> parseShadowsocks(raw)
            "socks", "socks5", "socks4" -> parseSocks(raw, "socks")
            "http", "https" -> parseHttpProxy(raw)
            "wg", "wireguard" -> parseWireguard(raw)
            else -> null
        }
    }

    private fun decodeBase64(text: String, requireScheme: Boolean = true): String? {
        val clean = text.trim().replace("\n", "").replace("\r", "").replace(" ", "")
        val candidates = listOf(clean, clean.replace('-', '+').replace('_', '/'))
        for (c in candidates) {
            val padded = c + "=".repeat((4 - c.length % 4) % 4)
            val bytes = runCatching { Base64.getDecoder().decode(padded) }.getOrNull() ?: continue
            val s = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull()
            if (s != null && (!requireScheme || s.contains("://"))) return s
        }
        return null
    }

    private fun queryMap(query: String): Map<String, String> {
        val out = HashMap<String, String>()
        for (part in query.split('&')) {
            if (part.isEmpty()) continue
            val k = decode(part.substringBefore('=')).lowercase(Locale.US)
            val v = decode(part.substringAfter('=', ""))
            out[k] = v
        }
        return out
    }

    private fun decode(s: String): String = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)

    private fun encode(s: String): String = runCatching { URLEncoder.encode(s, "UTF-8").replace("+", "%20") }.getOrDefault(s)

    private fun splitHostPort(authority: String): Pair<String, Int>? {
        var host = authority
        var port = -1
        if (authority.startsWith("[")) {
            val end = authority.indexOf(']')
            if (end < 0) return null
            host = authority.substring(1, end)
            val rest = authority.substring(end + 1)
            if (rest.startsWith(":")) port = rest.substring(1).toIntOrNull() ?: -1
        } else {
            val colon = authority.lastIndexOf(':')
            if (colon > 0) {
                host = authority.substring(0, colon)
                port = authority.substring(colon + 1).toIntOrNull() ?: -1
            }
        }
        if (host.isBlank() || port !in 1..65535) return null
        return host to port
    }

    

    private fun baseProfile(raw: String, scheme: String): Triple<String, Map<String, String>, String>? {
        val body = raw.substringAfter("://")
        val fragment = if (body.contains('#')) decode(body.substringAfter('#')) else ""
        val noFrag = body.substringBefore('#')
        val main = noFrag.substringBefore('?')
        val query = if (noFrag.contains('?')) noFrag.substringAfter('?') else ""
        return Triple(main, queryMap(query), fragment)
    }

    private fun parseVless(raw: String): ServerProfile? {
        val (main, q, name) = baseProfile(raw, "vless") ?: return null
        val at = main.lastIndexOf('@')
        if (at <= 0) return null
        val uuid = decode(main.substring(0, at))
        val (host, port) = splitHostPort(main.substring(at + 1)) ?: return null
        val security = normalizeSecurity(q["security"])
        val network = normalizeNetwork(q["type"])
        val sni = q["sni"] ?: q["peer"] ?: ""
        val path = q["path"] ?: q["servicename"]?.let { "/$it" } ?: ""
        return ServerProfile(
            name = name.ifBlank { "$host:$port" },
            protocol = "vless",
            address = host,
            port = port,
            credential = uuid,
            flow = q["flow"] ?: "",
            network = network,
            security = security,
            sni = sni,
            alpn = q["alpn"] ?: "",
            fingerprint = q["fp"] ?: q["fingerprint"] ?: "chrome",
            publicKey = q["pbk"] ?: q["publickey"] ?: "",
            shortId = q["sid"] ?: q["shortid"] ?: "",
            spiderX = q["spx"] ?: q["spiderx"] ?: "/",
            path = if (network == "grpc") (q["servicename"] ?: path.removePrefix("/")) else path,
            host = q["host"] ?: "",
            headerType = q["headertype"] ?: "none",
            allowInsecure = (q["allowinsecure"] ?: q["insecure"] ?: "0").let { it == "1" || it.equals("true", true) },
        )
    }

    private fun parseTrojan(raw: String): ServerProfile? {
        val (main, q, name) = baseProfile(raw, "trojan") ?: return null
        val at = main.lastIndexOf('@')
        if (at <= 0) return null
        val password = decode(main.substring(0, at))
        val (host, port) = splitHostPort(main.substring(at + 1)) ?: return null
        val security = normalizeSecurity(q["security"] ?: "tls")
        return ServerProfile(
            name = name.ifBlank { "$host:$port" },
            protocol = "trojan",
            address = host,
            port = port,
            credential = password,
            network = normalizeNetwork(q["type"]),
            security = security,
            sni = q["sni"] ?: q["peer"] ?: "",
            alpn = q["alpn"] ?: "",
            fingerprint = q["fp"] ?: q["fingerprint"] ?: "chrome",
            publicKey = q["pbk"] ?: "",
            shortId = q["sid"] ?: "",
            spiderX = q["spx"] ?: "/",
            path = q["path"] ?: (q["servicename"]?.let { "/$it" } ?: ""),
            host = q["host"] ?: "",
            allowInsecure = (q["allowinsecure"] ?: q["insecure"] ?: "0").let { it == "1" || it.equals("true", true) },
        )
    }

    private fun parseVmess(raw: String): ServerProfile? {
        val body = raw.substringAfter("://").substringBefore('#')
        val jsonText = decodeBase64(body, requireScheme = false) ?: return null
        val obj = Json.parse(jsonText) as? JsonValue.Obj ?: return null
        val host = obj.str("add")?.trim().orEmpty()
        val port = obj.int("port") ?: obj.str("port")?.toIntOrNull() ?: return null
        if (host.isBlank() || port !in 1..65535) return null
        val tls = (obj.str("tls") ?: "").equals("tls", true)
        val network = normalizeNetwork(obj.str("net") ?: "tcp")
        val path = obj.str("path").orEmpty()
        val service = obj.str("path").orEmpty()
        return ServerProfile(
            name = obj.str("ps")?.takeIf { it.isNotBlank() } ?: "$host:$port",
            protocol = "vmess",
            address = host,
            port = port,
            credential = obj.str("id").orEmpty(),
            method = obj.str("scy")?.takeIf { it.isNotBlank() } ?: "auto",
            network = network,
            security = if (tls) "tls" else "none",
            sni = obj.str("sni")?.takeIf { it.isNotBlank() } ?: obj.str("host").orEmpty(),
            alpn = obj.str("alpn").orEmpty(),
            fingerprint = obj.str("fp")?.takeIf { it.isNotBlank() } ?: "chrome",
            path = if (network == "grpc") service.removePrefix("/") else path,
            host = obj.str("host").orEmpty(),
            headerType = obj.str("type")?.takeIf { it.isNotBlank() } ?: "none",
            allowInsecure = (obj.str("allowInsecure") ?: obj.str("skip-cert-verify") ?: "0").let { it == "1" || it.equals("true", true) },
        )
    }

    private fun parseShadowsocks(raw: String): ServerProfile? {
        val body = raw.substringAfter("://")
        val fragment = if (body.contains('#')) decode(body.substringAfter('#')) else ""
        val noFrag = body.substringBefore('#')
        val main = noFrag.substringBefore('?')
        val q = queryMap(if (noFrag.contains('?')) noFrag.substringAfter('?') else "")
        var userInfo: String
        var serverPart: String
        if (main.contains('@')) {
            userInfo = main.substringBeforeLast('@')
            serverPart = main.substringAfterLast('@')
            if (!userInfo.contains(':')) decodeBase64(userInfo, requireScheme = false)?.let { userInfo = it }
        } else {
            val decoded = decodeBase64(main, requireScheme = false) ?: return null
            val at = decoded.lastIndexOf('@')
            if (at <= 0) return null
            userInfo = decoded.substring(0, at)
            serverPart = decoded.substring(at + 1)
        }
        val method = userInfo.substringBefore(':', "")
        val password = userInfo.substringAfter(':', "")
        val (host, port) = splitHostPort(serverPart) ?: return null
        if (method.isBlank()) return null
        return ServerProfile(
            name = fragment.ifBlank { "$host:$port" },
            protocol = "ss",
            address = host,
            port = port,
            credential = password,
            method = method,
            ssPlugin = q["plugin"] ?: "",
            network = "tcp",
            security = "none",
        )
    }

    private fun parseSocks(raw: String, protocol: String): ServerProfile? {
        val body = raw.substringAfter("://")
        val fragment = if (body.contains('#')) decode(body.substringAfter('#')) else ""
        val main = body.substringBefore('#').substringBefore('?')
        val at = main.lastIndexOf('@')
        val cred = if (at >= 0) decode(main.substring(0, at)) else ""
        val (host, port) = splitHostPort(if (at >= 0) main.substring(at + 1) else main) ?: return null
        return ServerProfile(
            name = fragment.ifBlank { "$host:$port" },
            protocol = protocol, address = host, port = port,
            credential = cred, method = "socks5", security = "none",
        )
    }

    private fun parseHttpProxy(raw: String): ServerProfile? {
        val body = raw.substringAfter("://")
        val main = body.substringBefore('#').substringBefore('?')
        val at = main.lastIndexOf('@')
        val cred = if (at >= 0) decode(main.substring(0, at)) else ""
        val hostPort = if (at >= 0) main.substring(at + 1) else main
        val (host, port) = splitHostPort(hostPort) ?: return null
        return ServerProfile(
            name = host, protocol = "http", address = host, port = port,
            credential = cred, method = "http", security = "none",
        )
    }

    private fun parseWireguard(raw: String): ServerProfile? {
        val body = raw.substringAfter("://")
        val fragment = if (body.contains('#')) decode(body.substringAfter('#')) else ""
        val noFrag = body.substringBefore('#')
        val main = noFrag.substringBefore('?')
        val q = queryMap(if (noFrag.contains('?')) noFrag.substringAfter('?') else "")
        val at = main.lastIndexOf('@')
        val privateKey = if (at > 0) decode(main.substring(0, at)) else q["privatekey"].orEmpty()
        val serverPart = if (at > 0) main.substring(at + 1) else main
        val (host, port) = splitHostPort(serverPart) ?: return null
        return ServerProfile(
            name = fragment.ifBlank { "$host:$port" },
            protocol = "wireguard", address = host, port = port,
            credential = privateKey, wgPrivateKey = privateKey,
            wgPeerPublicKey = q["publickey"] ?: q["peerpublickey"] ?: "",
            wgPresharedKey = q["presharedkey"] ?: "",
            wgAddress = q["address"]?.replace(",", "/32,")?.let { if (it.contains('/')) it else "$it/32" } ?: "172.16.0.2/32",
            wgMtu = q["mtu"]?.toIntOrNull() ?: 1280,
            method = "wireguard", security = "none",
        )
    }

    private fun normalizeSecurity(raw: String?): String = when (raw?.lowercase(Locale.US)) {
        "tls", "xtls" -> "tls"
        "reality" -> "reality"
        else -> "none"
    }

    private fun normalizeNetwork(raw: String?): String = when (raw?.lowercase(Locale.US)) {
        "ws", "websocket" -> "ws"
        "grpc", "gun" -> "grpc"
        "httpupgrade" -> "httpupgrade"
        "xhttp", "splithttp" -> "xhttp"
        "kcp", "mkcp" -> "kcp"
        "h2", "http" -> "h2"
        "quic" -> "quic"
        else -> "tcp"
    }
}

/** Encodes a [ServerProfile] back to a standard share link (for QR and export). */
object ShareLink {
    fun encode(s: ServerProfile): String {
        val name = "#" + enc(s.displayName())
        val hostPart = if (s.address.contains(':')) "[${s.address}]" else s.address
        return when (s.protocol) {
            "vless", "trojan" -> {
                val q = LinkedHashMap<String, String>()
                q["type"] = s.network
                q["security"] = s.security
                if (s.sni.isNotBlank()) q["sni"] = s.sni
                if (s.alpn.isNotBlank()) q["alpn"] = s.alpn
                if (s.fingerprint.isNotBlank()) q["fp"] = s.fingerprint
                if (s.security == "reality") {
                    q["pbk"] = s.publicKey
                    q["sid"] = s.shortId
                    q["spx"] = s.spiderX.ifBlank { "/" }
                }
                if (s.flow.isNotBlank()) q["flow"] = s.flow
                if (s.path.isNotBlank()) q[if (s.network == "grpc") "serviceName" else "path"] = s.path.removePrefix("/").takeIf { s.network == "grpc" } ?: s.path
                if (s.host.isNotBlank()) q["host"] = s.host
                if (s.headerType.isNotBlank() && s.headerType != "none") q["headerType"] = s.headerType
                if (s.allowInsecure) q["allowInsecure"] = "1"
                val query = q.entries.joinToString("&") { "${it.key}=${enc(it.value)}" }
                "${s.protocol}://${enc(s.credential)}@$hostPart:${s.port}?$query$name"
            }
            "vmess" -> {
                val obj = Json.obj(
                    "v" to "2", "ps" to s.displayName(), "add" to s.address, "port" to s.port.toString(),
                    "id" to s.credential, "aid" to "0", "scy" to s.method, "net" to s.network,
                    "type" to s.headerType, "host" to s.host, "path" to s.path,
                    "tls" to if (s.security == "tls") "tls" else "", "sni" to s.sni,
                    "alpn" to s.alpn, "fp" to s.fingerprint,
                )
                "vmess://" + Base64.getEncoder().encodeToString(Json.stringify(obj).toByteArray(Charsets.UTF_8))
            }
            "ss" -> {
                val user = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString("${s.method}:${s.credential}".toByteArray(Charsets.UTF_8))
                "ss://$user@$hostPart:${s.port}$name"
            }
            "socks", "http" -> {
                val scheme = if (s.protocol == "socks") "socks" else "http"
                val cred = if (s.credential.isNotBlank()) "${enc(s.credential)}@" else ""
                "$scheme://$cred$hostPart:${s.port}$name"
            }
            "wireguard" -> {
                val q = "publickey=${enc(s.wgPeerPublicKey)}&address=${enc(s.wgAddress)}&mtu=${s.wgMtu}"
                "wg://${enc(s.wgPrivateKey)}@$hostPart:${s.port}?$q$name"
            }
            else -> "vless://${enc(s.credential)}@$hostPart:${s.port}$name"
        }
    }

    private fun enc(v: String): String = runCatching { URLEncoder.encode(v, "UTF-8").replace("+", "%20") }.getOrDefault(v)
}
