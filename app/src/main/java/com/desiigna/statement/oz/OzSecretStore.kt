package com.desiigna.statement.oz

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Keystore-backed storage for the Oz API key. Never exported in backups. */
class OzSecretStore(context: Context) {
    private val prefs = context.getSharedPreferences("oz_secrets", Context.MODE_PRIVATE)
    private val alias = "pirax_oz_key"

    fun saveApiKey(value: String) {
        if (value.isBlank()) { clear(); return }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val enc = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString("api_key_iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .putString("api_key_enc", Base64.encodeToString(enc, Base64.NO_WRAP)).apply()
    }

    fun loadApiKey(): String {
        val iv = prefs.getString("api_key_iv", null)
        val enc = prefs.getString("api_key_enc", null)
        if (iv == null || enc == null) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(enc, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun clear() { prefs.edit().remove("api_key_iv").remove("api_key_enc").apply() }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return kg.generateKey()
    }

    companion object {
        private const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
