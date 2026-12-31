package ir.kaveh.browser.proxy

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the server list (which contains credentials) at rest with a key that never leaves
 * the Android Keystore. The app has android:allowBackup="false", so the ciphertext is never
 * copied off the device either. If the Keystore is unavailable the data is kept in memory only
 * and is not written in plain text.
 */
object ProxyStore {
    private const val TAG = "KavehProxyStore"
    private const val PREFS = "kaveh_proxy_secure"
    private const val KEY_ALIAS = "kaveh_proxy_store_key"
    private const val FIELD_IV = "iv"
    private const val FIELD_DATA = "data"
    private const val GCM_TAG_BITS = 128

    data class Stored(
        val servers: List<ServerProfile>,
        val selectedId: String,
        val options: ProxyOptions,
    )

    fun load(context: Context): Stored? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ivText = prefs.getString(FIELD_IV, null) ?: return null
        val dataText = prefs.getString(FIELD_DATA, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey() ?: return null, GCMParameterSpec(GCM_TAG_BITS, Base64.decode(ivText, Base64.NO_WRAP)))
            val plain = cipher.doFinal(Base64.decode(dataText, Base64.NO_WRAP)).toString(Charsets.UTF_8)
            decode(plain)
        }.onFailure { Log.w(TAG, "Could not read encrypted proxy data", it) }.getOrNull()
    }

    fun save(context: Context, servers: List<ServerProfile>, selectedId: String, options: ProxyOptions): Boolean {
        return runCatching {
            val key = secretKey() ?: return false
            val plain = encode(servers, selectedId, options)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val bytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(FIELD_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(FIELD_DATA, Base64.encodeToString(bytes, Base64.NO_WRAP))
                .apply()
            true
        }.onFailure { Log.w(TAG, "Could not save encrypted proxy data", it) }.getOrDefault(false)
    }

    fun clear(context: Context) {
        runCatching { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply() }
    }

    private fun secretKey(): SecretKey? {
        return runCatching {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@runCatching it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
            generator.generateKey()
        }.onFailure { Log.w(TAG, "AndroidKeyStore unavailable", it) }.getOrNull()
    }

    fun encode(servers: List<ServerProfile>, selectedId: String, options: ProxyOptions): String {
        val root = Json.obj(
            "version" to 1,
            "selectedId" to selectedId,
            "servers" to Json.arr(servers.map { it.toJson() }),
            "options" to options.toJson(),
        )
        return Json.stringify(root)
    }

    fun decode(text: String): Stored? {
        val root = Json.parse(text) as? JsonValue.Obj ?: return null
        val servers = root.arr("servers")?.items?.mapNotNull { (it as? JsonValue.Obj)?.let(ServerProfile::fromJson) }.orEmpty()
        val opt = root.obj("options")
        val options = ProxyOptions(
            routing = opt?.str("routing")?.takeIf { it.isNotBlank() } ?: "all",
            remoteDns = opt?.boolean("remoteDns") ?: true,
            uTlsFingerprint = opt?.str("uTlsFingerprint")?.takeIf { it.isNotBlank() } ?: "chrome",
            killSwitch = opt?.boolean("killSwitch") ?: true,
            blockQuic = opt?.boolean("blockQuic") ?: false,
        )
        return Stored(servers, root.str("selectedId").orEmpty(), options)
    }
}