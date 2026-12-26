package com.desiigna.statement.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.desiigna.statement.core.AndroidStorage
import com.desiigna.statement.core.LocalJsonStore
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted-at-rest profile store. AES-GCM with an Android Keystore key;
 * the stored record contains only ciphertext (iv:ciphertext, base64).
 * Deliberately excluded from backup export/import.
 */
class ProfileVaultStore(context: Context) {
    private val store = LocalJsonStore(AndroidStorage(context, "pirax_vault"), "vault_v1", version = 1, maxRecords = 1)
    private val cipherBox = VaultCipher()

    fun load(): ProfileVault? {
        val encrypted = store.load().firstOrNull()?.optString("enc").orEmpty()
        if (encrypted.isBlank()) return null
        return runCatching {
            val plain = cipherBox.decrypt(encrypted)
            ProfileVault.fromJson(JSONObject(plain))
        }.getOrNull()
    }

    fun save(vault: ProfileVault) {
        val encrypted = cipherBox.encrypt(vault.toJson().toString())
        store.save(listOf(JSONObject().put("enc", encrypted)))
    }

    fun clear() = store.clear()

    private class VaultCipher {
        fun encrypt(plain: String): String {
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val body = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            return "$iv:$body"
        }

        fun decrypt(payload: String): String {
            val parts = payload.split(":", limit = 2)
            val cipher = Cipher.getInstance(TRANSFORM)
            val spec = GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP))
            cipher.init(Cipher.DECRYPT_MODE, key(), spec)
            return String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
        }

        private fun key(): SecretKey {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
            return generator.generateKey()
        }

        companion object {
            private const val TRANSFORM = "AES/GCM/NoPadding"
            private const val ALIAS = "pirax_profile_vault"
        }
    }
}
