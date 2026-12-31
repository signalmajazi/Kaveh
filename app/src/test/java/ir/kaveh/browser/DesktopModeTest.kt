package ir.kaveh.browser

import ir.kaveh.browser.browser.DesktopMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopModeTest {
    private val androidUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP2A; wv) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"

    @Test
    fun desktopUaKeepsRealChromeVersion() {
        val ua = DesktopMode.userAgent(androidUa)
        assertTrue(ua.contains("Chrome/131.0.6778.135"))
        assertFalse(ua.contains("Mobile"))
        assertFalse(ua.contains("Android"))
    }

    @Test
    fun desktopUaFallsBackWhenVersionMissing() {
        val ua = DesktopMode.userAgent("Mozilla/5.0 Android")
        assertTrue(ua.contains("Chrome/"))
        assertTrue(DesktopMode.isDesktop(ua))
        assertFalse(DesktopMode.isDesktop(androidUa))
    }

    @Test
    fun viewportWidthIsDesktopWidthLikeChrome() {
        assertEquals(980, DesktopMode.VIEWPORT_WIDTH)
    }
}