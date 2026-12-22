package ir.kaveh.browser

import ir.kaveh.browser.data.CustomSearchEngines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomSearchEnginesTest {

    @Test
    fun keepsExplicitPlaceholder() {
        assertEquals(
            "https://search.example.com/find?q=%s",
            CustomSearchEngines.normalizeTemplate("https://search.example.com/find?q=%s"),
        )
    }

    @Test
    fun addsSchemeWhenMissing() {
        assertEquals(
            "https://example.com/search?q=%s",
            CustomSearchEngines.normalizeTemplate("example.com/search?q=%s"),
        )
    }

    @Test
    fun replacesNamedPlaceholders() {
        assertEquals(
            "https://example.com/search?query=%s",
            CustomSearchEngines.normalizeTemplate("https://example.com/search?query={query}"),
        )
    }

    @Test
    fun appendsParameterWhenNoPlaceholder() {
        assertEquals(
            "https://example.com/search?q=%s",
            CustomSearchEngines.normalizeTemplate("https://example.com/search"),
        )
        assertEquals(
            "https://example.com/search?q=%s",
            CustomSearchEngines.normalizeTemplate("https://example.com/search?q="),
        )
        assertEquals(
            "https://example.com/search?lang=fa&q=%s",
            CustomSearchEngines.normalizeTemplate("https://example.com/search?lang=fa"),
        )
    }

    @Test
    fun rejectsEmptyOrInvalidTemplates() {
        assertNull(CustomSearchEngines.normalizeTemplate("   "))
        assertNull(CustomSearchEngines.normalizeTemplate("not a url"))
        assertNull(CustomSearchEngines.normalizeTemplate("https://localhost/search?q=%s"))
    }

    @Test
    fun buildFallsBackToHostAsName() {
        val engine = CustomSearchEngines.build("custom-1", "  ", "https://example.com/search?q=%s")
        assertNotNull(engine)
        assertEquals("custom-1", engine!!.id)
        assertEquals("example.com", engine.name)
        assertEquals("https://example.com", engine.homeUrl)
        assertTrue(engine.searchUrl.contains("%s"))
    }

    @Test
    fun buildKeepsUserName() {
        val engine = CustomSearchEngines.build("custom-2", "جست‌وجوی من", "example.org/?s=%s")!!
        assertEquals("جست‌وجوی من", engine.name)
        assertEquals("example.org", engine.homeUrl.removePrefix("https://"))
    }
}
