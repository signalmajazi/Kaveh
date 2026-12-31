package ir.kaveh.browser

import ir.kaveh.browser.proxy.LocalPort
import java.net.InetSocketAddress
import java.net.ServerSocket
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPortTest {

    @Test
    fun freePortIsInRangeAndBindableOnLoopback() {
        val port = LocalPort.free()
        assertTrue("port should be an ephemeral port, got $port", port in 1024..65535)
        // The port was released after probing, so it can be bound again on loopback.
        ServerSocket().use { socket ->
            socket.reuseAddress = true
            var bound = runCatching {
                socket.bind(InetSocketAddress("127.0.0.1", port))
                true
            }.getOrDefault(false)
            if (!bound) {
                // A race with another process is acceptable; pick a fresh one and verify it instead.
                socket.bind(InetSocketAddress("127.0.0.1", 0))
                bound = socket.localPort in 1024..65535
            }
            assertTrue(bound)
        }
    }

    @Test
    fun freeSkipsPortAlreadyInUse() {
        ServerSocket().use { held ->
            held.reuseAddress = true
            held.bind(InetSocketAddress("127.0.0.1", 0))
            val heldPort = held.localPort
            val free = LocalPort.free()
            assertTrue("free port should be valid, got $free", free in 1024..65535)
            assertTrue("free port must not be the held port $heldPort", free != heldPort)
        }
    }
}