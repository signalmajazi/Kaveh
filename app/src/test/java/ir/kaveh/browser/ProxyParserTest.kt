package ir.kaveh.browser

import ir.kaveh.browser.proxy.Json
import ir.kaveh.browser.proxy.JsonValue
import ir.kaveh.browser.proxy.LinkParser
import ir.kaveh.browser.proxy.ServerProfile
import ir.kaveh.browser.proxy.ShareLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ProxyParserTest {

    @Test
    fun jsonRoundTripsNestedValuesAndEscapes() {
        val original = Json.obj(
            "name" to "کاوه \"test\"\nline",
            "count" to 3,
            "ratio" to 1.5,
            "enabled" to true,
            "nothing" to null,
            "list" to Json.arr(listOf("a", 2, false)),
        )
        val text = Json.stringify(original)
        val parsed = Json.parse(text) as JsonValue.Obj
        assertEquals("کاوه \"test\"\nline", parsed.str("name"))
        assertEquals(3, parsed.int("count"))
        assertEquals(true, parsed.boolean("enabled"))
        assertEquals(3, parsed.arr("list")?.items?.size)
    }

    @Test
    fun invalidJsonReturnsNull() {
        assertNull(Json.parse("{\"a\":}"))
        assertNull(Json.parse("not json"))
        assertNull(Json.parse("[1,2"))
    }

    @Test
    fun vlessRealityLinkIsParsed() {
        val link = "vless://11111111-2222-3333-4444-555555555555@example.com:443" +
            "?type=tcp&security=reality&sni=cdn.example.com&fp=chrome&pbk=PUBKEY&sid=abcd&spx=%2F&flow=xtls-rprx-vision#%D9%86%D9%85%D9%88%D9%86%D9%87"
        val p = LinkParser.parseLink(link)
        assertNotNull(p)
        p!!
        assertEquals("vless", p.protocol)
        assertEquals("example.com", p.address)
        assertEquals(443, p.port)
        assertEquals("11111111-2222-3333-4444-555555555555", p.credential)
        assertEquals("reality", p.security)
        assertEquals("cdn.example.com", p.sni)
        assertEquals("PUBKEY", p.publicKey)
        assertEquals("abcd", p.shortId)
        assertEquals("xtls-rprx-vision", p.flow)
        assertEquals("نمونه", p.name)
    }

    @Test
    fun vlessWithIpv6AndWebSocketParses() {
        val p = LinkParser.parseLink(
            "vless://id@[2001:db8::1]:8443?type=ws&security=tls&path=%2Fchat&host=cdn.example.com&sni=cdn.example.com#ws"
        )!!
        assertEquals("2001:db8::1", p.address)
        assertEquals(8443, p.port)
        assertEquals("ws", p.network)
        assertEquals("tls", p.security)
        assertEquals("/chat", p.path)
        assertEquals("cdn.example.com", p.host)
        assertEquals(8443, p.port)
        assertEquals("cdn.example.com", p.sni)
    }

    @Test
    fun vmessJsonPayloadIsParsed() {
        val obj = Json.obj(
            "v" to "2", "ps" to "my server", "add" to "vm.example.com", "port" to "10086",
            "id" to "uuid-value", "aid" to "0", "scy" to "auto", "net" to "grpc",
            "type" to "none", "host" to "", "path" to "svc", "tls" to "tls",
            "sni" to "sni.example.com", "alpn" to "", "fp" to "chrome",
        )
        val encoded = Base64.getEncoder().encodeToString(Json.stringify(obj).toByteArray(Charsets.UTF_8))
        val p = LinkParser.parseLink("vmess://$encoded")
        assertNotNull(p)
        p!!
        assertEquals("vmess", p.protocol)
        assertEquals("vm.example.com", p.address)
        assertEquals(10086, p.port)
        assertEquals("uuid-value", p.credential)
        assertEquals("grpc", p.network)
        assertEquals("svc", p.path)
        assertEquals("tls", p.security)
        assertEquals("sni.example.com", p.sni)
        assertEquals("my server", p.name)
    }

    @Test
    fun shadowsocksAndWireguardLinksAreParsed() {
        val ssUser = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("aes-256-gcm:secret".toByteArray(Charsets.UTF_8))
        val ss = LinkParser.parseLink("ss://$ssUser@ss.example.com:8388#SS")!!
        assertEquals("ss", ss.protocol)
        assertEquals("aes-256-gcm", ss.method)
        assertEquals("secret", ss.credential)
        assertEquals(8388, ss.port)
        assertEquals("SS", ss.name)

        val wg = LinkParser.parseLink(
            "wg://privkey@wg.example.com:51820?publickey=peerkey&address=10.0.0.2&mtu=1420#WG"
        )!!
        assertEquals("wireguard", wg.protocol)
        assertEquals("privkey", wg.wgPrivateKey)
        assertEquals("peerkey", wg.wgPeerPublicKey)
        assertEquals("10.0.0.2/32", wg.wgAddress)
        assertEquals(1420, wg.wgMtu)
    }

    @Test
    fun socksWithoutCredentialsIsParsed() {
        val p = LinkParser.parseLink("socks5://127.0.0.1:1080#local")
        assertNotNull(p)
        assertEquals("socks", p!!.protocol)
        assertEquals("127.0.0.1", p.address)
        assertEquals(1080, p.port)
        assertEquals("", p.credential)
    }

    @Test
    fun subscriptionBase64IsDecoded() {
        val links = "vless://id@a.example.com:443?security=tls#one\ntrojan://pw@b.example.com:443#two"
        val encoded = Base64.getEncoder().encodeToString(links.toByteArray(Charsets.UTF_8))
        val list = LinkParser.parse(encoded)
        assertEquals(2, list.size)
        assertEquals("vless", list[0].protocol)
        assertEquals("trojan", list[1].protocol)
        assertEquals("pw", list[1].credential)
    }

    @Test
    fun shareLinkRoundTripsVlessReality() {
        val server = ServerProfile(
            name = "سرور من", protocol = "vless", address = "edge.example.com", port = 443,
            credential = "11111111-2222-3333-4444-555555555555", flow = "xtls-rprx-vision",
            network = "tcp", security = "reality", sni = "cdn.example.com",
            fingerprint = "chrome", publicKey = "PUB", shortId = "12ab", spiderX = "/",
        )
        val parsed = LinkParser.parseLink(ShareLink.encode(server))
        assertNotNull(parsed)
        parsed!!
        assertEquals(server.protocol, parsed.protocol)
        assertEquals(server.address, parsed.address)
        assertEquals(server.port, parsed.port)
        assertEquals(server.credential, parsed.credential)
        assertEquals(server.security, parsed.security)
        assertEquals(server.publicKey, parsed.publicKey)
        assertEquals(server.shortId, parsed.shortId)
        assertEquals(server.flow, parsed.flow)
        assertEquals(server.sni, parsed.sni)
        assertEquals(server.name, parsed.name)
    }

    @Test
    fun shareLinkRoundTripsVmessAndSs() {
        val vmess = ServerProfile(
            name = "vm", protocol = "vmess", address = "vm.example.com", port = 8080,
            credential = "uuid", method = "auto", network = "ws", security = "tls",
            sni = "sni.example.com", path = "/p", host = "cdn.example.com",
        )
        val back = LinkParser.parseLink(ShareLink.encode(vmess))!!
        assertEquals(vmess.address, back.address)
        assertEquals(vmess.port, back.port)
        assertEquals(vmess.credential, back.credential)
        assertEquals(vmess.network, back.network)
        assertEquals(vmess.path, back.path)
        assertEquals(vmess.host, back.host)
        assertEquals(vmess.security, back.security)

        val ss = ServerProfile(
            name = "ss", protocol = "ss", address = "ss.example.com", port = 8388,
            method = "aes-256-gcm", credential = "pass",
        )
        val ssBack = LinkParser.parseLink(ShareLink.encode(ss))!!
        assertEquals(ss.method, ssBack.method)
        assertEquals(ss.credential, ssBack.credential)
        assertEquals(ss.address, ssBack.address)
        assertEquals(ss.port, ssBack.port)
        assertFalse(ShareLink.encode(ss).contains(" "))
    }

    @Test
    fun unsupportedAndBrokenLinksReturnNull() {
        assertNull(LinkParser.parseLink(""))
        assertNull(LinkParser.parseLink("not-a-link"))
        assertNull(LinkParser.parseLink("vless://id@:443"))
        assertNull(LinkParser.parseLink("vless://id@host:99999"))
        assertTrue(LinkParser.parse("hello world").isEmpty())
    }
}

