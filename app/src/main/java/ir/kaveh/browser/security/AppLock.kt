package ir.kaveh.browser.security

import ir.kaveh.browser.ui.i18n.tr
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure-JVM PIN helpers so the lock can be unit-tested without Android. Only a salted PBKDF2
 * hash is stored; the PIN itself is never kept on disk.
 */
object PinHasher {

    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hash(pin: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val spec = PBEKeySpec(normalize(pin).toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return hash.toHex()
    }

    fun verify(pin: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        return runCatching {
            constantTimeEquals(hash(pin, saltHex), expectedHashHex.lowercase())
        }.getOrDefault(false)
    }

    /**
     * Converts Persian/Arabic digits to Latin and trims; returns null when the length is outside
     * [MIN_LENGTH]..[MAX_LENGTH]. Any character is allowed (letters, digits, symbols, Persian or
     * Latin), so the user can pick a real password and not only a numeric PIN.
     */
    fun normalizeOrNull(raw: String): String? {
        val normalized = normalize(raw)
        if (normalized.length !in MIN_LENGTH..MAX_LENGTH) return null
        return normalized
    }

    /** True when the raw secret contains only digits (after mapping Persian/Arabic digits). */
    fun isNumericOnly(raw: String): Boolean {
        val normalized = normalize(raw)
        return normalized.isNotEmpty() && normalized.all { it in '0'..'9' }
    }

    /**
     * Trims and maps Persian/Arabic digits to Latin. Every other character is kept as typed, so
     * hashes created by older app versions (which only kept digits) stay valid for numeric PINs.
     */
    fun normalize(raw: String): String {
        val out = StringBuilder()
        for (ch in raw.trim()) {
            val mapped = when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
            out.append(mapped)
        }
        return out.toString()
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val clean = trim()
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return out
    }

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 64

    /** The numeric keypad stays comfortable for classic PINs; longer passwords use text input. */
    const val KEYPAD_MAX_LENGTH = 8
}

/** Session-only unlock state. Locking is a no-op when the user has not enabled the lock. */
object AppLockState {

    var unlocked by mutableStateOf(false)

    var privateUnlocked by mutableStateOf(false)

    fun lock() {
        unlocked = false
        privateUnlocked = false
    }

    fun unlock() {
        unlocked = true
    }

    fun unlockPrivate() {
        privateUnlocked = true
    }

    fun resetPrivate() {
        privateUnlocked = false
    }
}

/** Wrapper around AndroidX BiometricPrompt for fingerprint/face unlock with PIN fallback. */
object BiometricAuth {

    fun canAuthenticate(context: Context): Boolean = runCatching {
        val manager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeLabel: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!canAuthenticate(activity)) {
            onError(tr("اثر انگشت روی این دستگاه در دسترس نیست؛ از رمز استفاده کنید.", "Fingerprint is not available on this device; use your password."))
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeLabel)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK,
            )
            .setConfirmationRequired(false)
            .build()
        runCatching { prompt.authenticate(info) }
            .onFailure { onError(tr("نمایش پنجرهٔ اثر انگشت ممکن نشد؛ از رمز استفاده کنید.", "Could not show the fingerprint prompt; use your password.")) }
    }
}
