package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.models.ModelSourceType
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts opt-in credentials with Android Keystore AES-256-GCM.
 * Default behavior is memory-only; persistence happens ONLY when user explicitly checks Save.
 * LLM API Key and Hub Access Tokens are stored under strictly separated keys and never mixed.
 */
class SecureCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("shengjian_secure_prefs", Context.MODE_PRIVATE)

    @Volatile
    private var memoryLlmApiKey: String = ""

    private val memoryHubTokens = mutableMapOf<ModelSourceType, String>()

    fun getLlmApiKey(): String {
        if (memoryLlmApiKey.isNotEmpty()) return memoryLlmApiKey
        return decryptFromPrefs(KEY_LLM_API_KEY).orEmpty()
    }

    fun hasSavedLlmApiKey(): Boolean = prefs.contains(KEY_LLM_API_KEY)

    fun setLlmApiKey(key: String, persistToKeystore: Boolean) {
        memoryLlmApiKey = key.trim()
        if (persistToKeystore && memoryLlmApiKey.isNotEmpty()) {
            encryptToPrefs(KEY_LLM_API_KEY, memoryLlmApiKey)
        } else {
            prefs.edit().remove(KEY_LLM_API_KEY).apply()
        }
    }

    fun clearLlmApiKey() {
        memoryLlmApiKey = ""
        prefs.edit().remove(KEY_LLM_API_KEY).apply()
    }

    fun getHubToken(source: ModelSourceType): String {
        if (source == ModelSourceType.AUTO) return ""
        val inMemory = memoryHubTokens[source]
        if (!inMemory.isNullOrEmpty()) return inMemory
        return decryptFromPrefs(hubPrefKey(source)).orEmpty()
    }

    fun hasSavedHubToken(source: ModelSourceType): Boolean {
        if (source == ModelSourceType.AUTO) return false
        return prefs.contains(hubPrefKey(source))
    }

    fun setHubToken(source: ModelSourceType, token: String, persistToKeystore: Boolean) {
        if (source == ModelSourceType.AUTO) return
        val clean = token.trim()
        memoryHubTokens[source] = clean
        if (persistToKeystore && clean.isNotEmpty()) {
            encryptToPrefs(hubPrefKey(source), clean)
        } else {
            prefs.edit().remove(hubPrefKey(source)).apply()
        }
    }

    fun clearHubToken(source: ModelSourceType) {
        if (source == ModelSourceType.AUTO) return
        memoryHubTokens.remove(source)
        prefs.edit().remove(hubPrefKey(source)).apply()
    }

    private fun hubPrefKey(source: ModelSourceType): String = "hub_token_${source.wireName}"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encryptToPrefs(prefKey: String, plaintext: String) {
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + cipherText.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherText, 0, combined, 1 + iv.size, cipherText.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(prefKey, encoded).apply()
        }
    }

    private fun decryptFromPrefs(prefKey: String): String? = runCatching {
        val encoded = prefs.getString(prefKey, null) ?: return null
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "shengjian_aes_gcm_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_LLM_API_KEY = "llm_api_key_enc"
    }
}
