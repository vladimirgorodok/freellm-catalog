package co.freellm.freeaikeys.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts a small document with a hardware-backed AES-256-GCM key stored in the
 * Android Keystore. The ciphertext lives in the app's private files directory.
 */
class SecureStore(private val file: File) {
    private val alias = "faikeys_master_v1"
    private val transformation = "AES/GCM/NoPadding"
    private val gcmTagBits = 128

    private fun keyStore(): KeyStore =
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun secretKey(): SecretKey {
        val ks = keyStore()
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    fun write(plain: String) {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val out = ByteArray(1 + iv.size + ct.size)
        out[0] = iv.size.toByte()
        System.arraycopy(iv, 0, out, 1, iv.size)
        System.arraycopy(ct, 0, out, 1 + iv.size, ct.size)
        file.parentFile?.mkdirs()
        file.writeBytes(out)
    }

    fun read(): String? {
        if (!file.exists()) return null
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.size < 2) return null
            val ivLen = bytes[0].toInt()
            val iv = bytes.copyOfRange(1, 1 + ivLen)
            val ct = bytes.copyOfRange(1 + ivLen, bytes.size)
            val cipher = Cipher.getInstance(transformation)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(gcmTagBits, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrNull()
    }
}

class LocalStore(context: Context, private val json: kotlinx.serialization.json.Json) {
    private val vault = SecureStore(File(context.filesDir, "vault.enc"))
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    @kotlinx.serialization.Serializable
    private data class Vault(
        val keys: List<SavedKey> = emptyList(),
        val customProviders: List<Provider> = emptyList(),
    )

    private fun readVault(): Vault {
        val raw = vault.read() ?: return Vault()
        return runCatching { json.decodeFromString<Vault>(raw) }.getOrDefault(Vault())
    }

    private fun writeVault(v: Vault) {
        runCatching { vault.write(json.encodeToString(Vault.serializer(), v)) }
    }

    fun loadKeys(): List<SavedKey> = readVault().keys
    fun saveKeys(keys: List<SavedKey>) = writeVault(readVault().copy(keys = keys))

    fun loadCustomProviders(): List<Provider> = readVault().customProviders
    fun saveCustomProviders(list: List<Provider>) = writeVault(readVault().copy(customProviders = list))

    // --- settings ---
    var themeMode: String
        get() = prefs.getString("themeMode", "system") ?: "system"
        set(v) = prefs.edit().putString("themeMode", v).apply()

    var autoCheckUpdates: Boolean
        get() = prefs.getBoolean("autoCheckUpdates", true)
        set(v) = prefs.edit().putBoolean("autoCheckUpdates", v).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong("lastUpdateCheck", 0L)
        set(v) = prefs.edit().putLong("lastUpdateCheck", v).apply()

    var dismissedVersion: String
        get() = prefs.getString("dismissedVersion", "") ?: ""
        set(v) = prefs.edit().putString("dismissedVersion", v).apply()

    var lastCatalogVersion: String
        get() = prefs.getString("lastCatalogVersion", "") ?: ""
        set(v) = prefs.edit().putString("lastCatalogVersion", v).apply()

    var catalogVersion: Int
        get() = prefs.getInt("catalogVersion", 1)
        set(v) = prefs.edit().putInt("catalogVersion", v).apply()

    var lastCatalogCheck: Long
        get() = prefs.getLong("lastCatalogCheck", 0L)
        set(v) = prefs.edit().putLong("lastCatalogCheck", v).apply()
}
