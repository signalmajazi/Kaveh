package ir.kaveh.browser

import ir.kaveh.browser.browser.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {

    private val google = "https://www.google.com/search?q=%s"

    @Test
    fun normalizeAddsHttpsToDomain() {
        assertEquals("https://example.com", UrlUtils.normalize("example.com", google))
        assertEquals("https://example.com/path?x=1", UrlUtils.normalize("example.com/path?x=1", google))
        assertEquals("https://sub.example.co.uk/a", UrlUtils.normalize("sub.example.co.uk/a", google))
    }

    @Test
    fun normalizeKeepsExistingScheme() {
        assertEquals("http://localhost:8080", UrlUtils.normalize("http://localhost:8080", google))
        assertEquals("about:blank", UrlUtils.normalize("about:blank", google))
        assertEquals("https://example.com", UrlUtils.normalize("  https://example.com  ", google))
    }

    @Test
    fun normalizeUsesHttpForOnion() {
        assertEquals("http://abc.onion", UrlUtils.normalize("abc.onion", google))
    }

    @Test
    fun normalizeSearchesPlainText() {
        val result = UrlUtils.normalize("hello world", google)
        assertTrue(result.startsWith("https://www.google.com/search?q="))
        assertTrue(result.contains("hello+world"))
    }

    @Test
    fun normalizePersianTextSearches() {
        val result = UrlUtils.normalize("سلام دنیا", google)
        assertTrue(result.startsWith("https://www.google.com/search?q="))
        assertFalse(result.contains(" "))
    }

    @Test
    fun hostAndOnionDetection() {
        assertEquals("example.com", UrlUtils.hostOf("https://Example.COM/path"))
        assertEquals("abc.onion", UrlUtils.hostOf("http://abc.onion/"))
        assertTrue(UrlUtils.isOnion("http://abc.onion/page"))
        assertTrue(UrlUtils.isOnion("https://sub.xyz.onion"))
        assertFalse(UrlUtils.isOnion("https://example.com/onion"))
        assertFalse(UrlUtils.isOnion("https://example.com"))
    }

    @Test
    fun blankInputReturnsEmpty() {
        assertEquals("", UrlUtils.normalize("   ", google))
    }
}
