package ir.kaveh.browser.proxy

import java.net.InetSocketAddress
import java.net.ServerSocket

/**
 * Picks a currently free loopback TCP port for the local mixed inbound.
 *
 * `ServerSocket(0)` already binds the socket, so calling bind() on it a second time throws and
 * used to leave the controller with port 0 ("no_port"). Here an unbound socket is created and
 * bound once to 127.0.0.1:0; the kernel picks the free port.
 */
object LocalPort {
    fun free(): Int = runCatching {
        ServerSocket().use { socket ->
            socket.reuseAddress = true
            socket.bind(InetSocketAddress("127.0.0.1", 0))
            socket.localPort
        }
    }.getOrDefault(0)
}