package ir.kaveh.browser

import ir.kaveh.browser.data.BackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    @Test
    fun encryptsAndDecryptsRoundTrip() {
        val plain = """{"bookmarks":[{"title":"کاوه","url":"https://example.com"}]}"""
        val encrypted = BackupCodec.encrypt(plain, "secret-pass")
        assertEquals(plain, BackupCodec.decrypt(encrypted, "secret-pass"))
    }

    @Test
    fun samePlainProducesDifferentCiphertext() {
        val a = BackupCodec.encrypt("hello", "secret-pass")
        val b = BackupCodec.encrypt("hello", "secret-pass")
        assertNotEquals(a, b)
    }

    @Test
    fun wrongPasswordFails() {
        val encrypted = BackupCodec.encrypt("hello", "secret-pass")
        assertThrows(Exception::class.java) {
            BackupCodec.decrypt(encrypted, "wrong-pass")
        }
    }

    @Test
    fun shortPasswordIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.encrypt("hello", "123")
        }
    }
}
