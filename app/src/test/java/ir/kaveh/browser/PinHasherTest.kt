package ir.kaveh.browser

import ir.kaveh.browser.security.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun persianAndArabicDigitsAreNormalized() {
        assertEquals("1234", PinHasher.normalize("۱۲۳۴"))
        assertEquals("5678", PinHasher.normalize("٥٦٧٨"))
        assertEquals("1402", PinHasher.normalize(" ۱۴۰۲ "))
    }

    @Test
    fun normalizeOrNullValidatesLengthAndKeepsEveryCharacter() {
        assertEquals("1234", PinHasher.normalizeOrNull("1234"))
        assertEquals("12345678", PinHasher.normalizeOrNull("12345678"))
        assertEquals("12ab", PinHasher.normalizeOrNull("12ab"))
        assertEquals("کاوه!@#", PinHasher.normalizeOrNull(" کاوه!@# "))
        assertEquals("1402", PinHasher.normalizeOrNull("۱۴۰۲"))
        assertEquals("1402", PinHasher.normalizeOrNull("1402"))
        assertEquals("a1b2c3d4e5", PinHasher.normalizeOrNull("a1b2c3d4e5"))
        assertEquals(64, PinHasher.normalizeOrNull("x".repeat(64))?.length)
        assertNull(PinHasher.normalizeOrNull("123")) // too short
        assertNull(PinHasher.normalizeOrNull("x".repeat(65))) // too long
        assertNull(PinHasher.normalizeOrNull(""))
        assertNull(PinHasher.normalizeOrNull("   "))
    }

    @Test
    fun numericOnlyDetectsDigitsAfterMapping() {
        assertTrue(PinHasher.isNumericOnly("۱۴۰۲"))
        assertFalse(PinHasher.isNumericOnly("1402a"))
        assertFalse(PinHasher.isNumericOnly("کاوه"))
        assertFalse(PinHasher.isNumericOnly(""))
    }

    @Test
    fun hashVerifiesCorrectPinAndRejectsWrongPin() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash("1402", salt)
        assertEquals(64, hash.length) // 32-byte SHA-256 hash as hex
        assertTrue(PinHasher.verify("1402", salt, hash))
        assertTrue(PinHasher.verify("۱۴۰۲", salt, hash))
        assertFalse(PinHasher.verify("1403", salt, hash))
    }

    @Test
    fun lettersSymbolsAndPersianPasswordsAreSupported() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash("Kaveh@۱۴۰۲!", salt)
        assertTrue(PinHasher.verify("Kaveh@1402!", salt, hash))
        assertFalse(PinHasher.verify("kaveh@1402!", salt, hash))
        assertFalse(PinHasher.verify("Kaveh@1402", salt, hash))
    }

    @Test
    fun samePinWithDifferentSaltsProducesDifferentHashes() {
        val saltA = PinHasher.generateSalt()
        val saltB = PinHasher.generateSalt()
        assertNotEquals(saltA, saltB)
        assertNotEquals(PinHasher.hash("1234", saltA), PinHasher.hash("1234", saltB))
        assertNotNull(PinHasher.hash("1234", saltA))
    }

    @Test
    fun emptyStoredValuesNeverVerify() {
        assertFalse(PinHasher.verify("1234", "", ""))
        assertFalse(PinHasher.verify("1234", "abcd", ""))
        assertFalse(PinHasher.verify("1234", "", "abcd"))
    }
}
