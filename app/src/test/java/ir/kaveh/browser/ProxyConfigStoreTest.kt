package ir.kaveh.browser

import ir.kaveh.browser.proxy.Json
import ir.kaveh.browser.proxy.JsonValue
import ir.kaveh.browser.proxy.ProxyOptions
import ir.kaveh.browser.proxy.ProxyStore
import ir.kaveh.browser.proxy.ServerProfile
import ir.kaveh.browser.proxy.XrayConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyConfigStoreTest {

    private fun parseConfig(json: String): JsonValue.Obj =
        Json.parse(json) as JsonValue.Obj

    private fun JsonValue.Obj.items(key: String): List<JsonValue> =
        (this[key] as JsonValue.Arr).items

    private fun firstObj(list: List<JsonValue>): JsonValue.Obj =
        list[0] as JsonValue.Obj

    private fun outbound(cfg: JsonValue.Obj, index: Int = 0): JsonValue.Obj =
        firstObj(cfg.items("outbounds").let { listOf(it[index]) })

    private val vless = ServerProfile(
        name = "edge", protocol = "vless", address = "edge.example.com", port = 443,
        credential = "uuid-1", flow = "xtls-rprx-vision", network = "ws",
        security = "tls", sni = "cdn.example.com", path = "/ws", host = "cdn.example.com",
    )

    @Test
    fun vlessConfigHasLoopbackMixedInboundAndProxyOutbound() {
        val cfg = parseConfig(XrayConfig.build(vless, 20808, ProxyOptions()))
        val inbound = firstObj(cfg.items("inbounds"))
        assertEquals("mixed-in", inbound.str("tag"))
        assertEquals("127.0.0.1", inbound.str("listen"))
        assertEquals(20808, inbound.int("port"))
        assertEquals("mixed", inbound.str("protocol"))

        val proxy = outbound(cfg)
        assertEquals("proxy", proxy.str("tag"))
        assertEquals("vless", proxy.str("protocol"))

        val settings = proxy.obj("settings")!!
        val vnext = firstObj(settings.items("vnext"))
        val user = firstObj(vnext.items("users"))
        assertEquals("uuid-1", user.str("id"))
        // xtls-rprx-vision is only valid on raw/TCP with TLS or REALITY; on WebSocket it is dropped.
        assertEquals("", user.str("flow"))

        val stream = proxy.obj("streamSettings")!!
        assertEquals("ws", stream.str("network"))
        assertEquals("tls", stream.str("security"))
        assertEquals("cdn.example.com", stream.obj("tlsSettings")!!.str("serverName"))
        assertEquals("/ws", stream.obj("wsSettings")!!.str("path"))
    }

    @Test
    fun vlessFlowIsKeptOnRawWithReality() {
        val raw = ServerProfile(
            name = "raw", protocol = "vless", address = "r.example.com", port = 443,
            credential = "uuid-2", flow = "xtls-rprx-vision", network = "tcp",
            security = "reality", sni = "cdn.example.com", publicKey = "PUBKEY", shortId = "abcd",
        )
        val cfg = parseConfig(XrayConfig.build(raw, 1080, ProxyOptions()))
        val proxy = outbound(cfg)
        val vnext = firstObj(proxy.obj("settings")!!.items("vnext"))
        val user = firstObj(vnext.items("users"))
        assertEquals("xtls-rprx-vision", user.str("flow"))
        val stream = proxy.obj("streamSettings")!!
        assertEquals("raw", stream.str("network"))
        assertEquals("reality", stream.str("security"))
        assertEquals("PUBKEY", stream.obj("realitySettings")!!.str("publicKey"))

        val ws = parseConfig(XrayConfig.build(vless, 1080, ProxyOptions()))
        val wsUser = firstObj(firstObj(outbound(ws).obj("settings")!!.items("vnext")).items("users"))
        assertEquals("", wsUser.str("flow"))
    }

    @Test
    fun routingAndDnsOptionsChangeConfig() {
        val bypass = parseConfig(XrayConfig.build(vless, 1080, ProxyOptions(routing = "bypass-local", remoteDns = true)))
        val rule = firstObj(bypass.obj("routing")!!.items("rules"))
        assertEquals("direct", rule.str("outboundTag"))
        // geoip.dat is not inside the gomobile library, so the rule must only list raw CIDRs.
        val ips = (rule["ip"] as JsonValue.Arr).items.map { (it as JsonValue.Str).value }
        assertTrue(ips.contains("10.0.0.0/8"))
        assertFalse(ips.any { it.startsWith("geoip:") })
        assertNotNull(bypass["dns"])

        val directDns = parseConfig(XrayConfig.build(vless, 1080, ProxyOptions(routing = "all", remoteDns = false)))
        assertNull(directDns["dns"])
        // No rules at all means the routing block is left out instead of shipping an empty one.
        assertNull(directDns["routing"])
    }

    @Test
    fun blockQuicAddsUdp443Rule() {
        val cfg = parseConfig(XrayConfig.build(vless, 1080, ProxyOptions(blockQuic = true)))
        val rules = cfg.obj("routing")!!.items("rules")
        assertEquals(1, rules.size)
        val rule = rules[0] as JsonValue.Obj
        assertEquals("udp", rule.str("network"))
        assertEquals("443", rule.str("port"))
        assertEquals("block", rule.str("outboundTag"))
    }

    @Test
    fun trojanShadowsocksAndWireguardOutboundsUseTheirFields() {
        val trojan = parseConfig(XrayConfig.build(
            ServerProfile(protocol = "trojan", address = "t.example.com", port = 443, credential = "pw"),
            1080, ProxyOptions(),
        ))
        val tServer = firstObj(outbound(trojan).obj("settings")!!.items("servers"))
        assertEquals("pw", tServer.str("password"))

        val ss = parseConfig(XrayConfig.build(
            ServerProfile(protocol = "ss", address = "s.example.com", port = 8388, method = "aes-256-gcm", credential = "pass"),
            1080, ProxyOptions(),
        ))
        val sServer = firstObj(outbound(ss).obj("settings")!!.items("servers"))
        assertEquals("aes-256-gcm", sServer.str("method"))
        assertEquals("pass", sServer.str("password"))

        val wg = parseConfig(XrayConfig.build(
            ServerProfile(
                protocol = "wireguard", address = "wg.example.com", port = 51820,
                wgPrivateKey = "priv", wgPeerPublicKey = "peer", wgAddress = "10.0.0.2/32", wgMtu = 1280,
            ),
            1080, ProxyOptions(),
        ))
        val wgOut = outbound(wg)
        assertEquals("wireguard", wgOut.str("protocol"))
        assertEquals("priv", wgOut.obj("settings")!!.str("secretKey"))
    }

    @Test
    fun storeRoundTripsServersAndOptions() {
        val options = ProxyOptions(routing = "bypass-local", remoteDns = false, uTlsFingerprint = "firefox", killSwitch = false, blockQuic = true)
        val text = ProxyStore.encode(
            listOf(vless, ServerProfile(protocol = "trojan", address = "t.example.com", port = 443, credential = "pw")),
            vless.id, options,
        )
        val stored = ProxyStore.decode(text)
        assertNotNull(stored)
        stored!!
        assertEquals(2, stored.servers.size)
        assertEquals(vless.id, stored.selectedId)
        assertEquals(vless.credential, stored.servers[0].credential)
        assertEquals("bypass-local", stored.options.routing)
        assertFalse(stored.options.remoteDns)
        assertEquals("firefox", stored.options.uTlsFingerprint)
        assertFalse(stored.options.killSwitch)
        assertTrue(stored.options.blockQuic)
    }

    @Test
    fun storeDropsServersWithoutAddressAndRejectsBadJson() {
        val text = ProxyStore.encode(listOf(ServerProfile(protocol = "vless", address = "")), "", ProxyOptions())
        assertEquals(0, ProxyStore.decode(text)!!.servers.size)
        assertNull(ProxyStore.decode("not-json"))
        assertNull(ProxyStore.decode("[]"))
        assertEquals("all", ProxyStore.decode("{}")!!.options.routing)
    }
}