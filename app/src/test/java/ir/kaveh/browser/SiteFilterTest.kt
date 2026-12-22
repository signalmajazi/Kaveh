package ir.kaveh.browser

import ir.kaveh.browser.parental.SiteFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteFilterTest {

    @Test
    fun domainRuleBlocksHostAndSubdomains() {
        val rules = listOf("example.com")
        assertTrue(SiteFilter.isBlocked("https://example.com/page", rules))
        assertTrue(SiteFilter.isBlocked("https://www.example.com/page", rules))
        assertTrue(SiteFilter.isBlocked("https://cdn.example.com/x", rules))
        assertFalse(SiteFilter.isBlocked("https://notexample.com/", rules))
    }

    @Test
    fun ruleInputIsNormalized() {
        assertTrue(SiteFilter.isBlocked("https://example.com/a", listOf("  https://WWW.Example.com/path ")))
    }

    @Test
    fun keywordRuleMatchesWholeUrl() {
        val rules = listOf("gambling")
        assertTrue(SiteFilter.isBlocked("https://site.org/gambling/page", rules))
        assertFalse(SiteFilter.isBlocked("https://site.org/news", rules))
    }

    @Test
    fun blankRulesDoNotBlock() {
        assertFalse(SiteFilter.isBlocked("https://example.com", listOf("", "   ")))
    }

    @Test
    fun hostOfStripsWww() {
        assertTrue(SiteFilter.hostOf("https://WWW.Example.com/a") == "example.com")
    }
}
