package ir.kaveh.browser.data

import ir.kaveh.browser.ui.i18n.tr
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based encryption for local backups. The backup never leaves the device unless the
 * user shares the encrypted file; the password is never stored.
 */
object BackupCodec {

    private const val PREFIX = "KVB1:"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 120_000

    fun encrypt(plain: String, password: String): String {
        require(password.length >= 6) { tr("گذرواژه باید حداقل ۶ نویسه باشد.", "The password must be at least 6 characters.") }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = salt + iv + encrypted
        return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(combined)
    }

    fun decrypt(payload: String, password: String): String {
        require(payload.startsWith(PREFIX)) { tr("فایل پشتیبان معتبر نیست.", "The backup file is not valid.") }
        val combined = Base64.getDecoder().decode(payload.removePrefix(PREFIX))
        require(combined.size > SALT_BYTES + IV_BYTES) { tr("فایل پشتیبان ناقص است.", "The backup file is incomplete.") }
        val salt = combined.copyOfRange(0, SALT_BYTES)
        val iv = combined.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val encrypted = combined.copyOfRange(SALT_BYTES + IV_BYTES, combined.size)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val plain = cipher.doFinal(encrypted)
        return String(plain, Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}
