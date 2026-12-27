package com.desiigna.statement.data

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import javax.crypto.spec.GCMParameterSpec

/**
 * Backup payload encryption: AES-GCM with a user passphrase (salted key
 * derivation). The ciphertext envelope also carries a SHA-256 hash of the
 * plaintext so a restore can verify integrity before importing.
 */
object BackupCrypto {
    fun encrypt(plain: String, passphrase: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        val key = SecretKeySpec(deriveKey(passphrase, salt), "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val data = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
        val out = JSONObject()
        out.put("v", 2)
        out.put("salt", Base64.getEncoder().encodeToString(salt))
        out.put("iv", Base64.getEncoder().encodeToString(iv))
        out.put("data", Base64.getEncoder().encodeToString(data))
        out.put("hash", sha256Hex(plain))
        return out.toString(2)
    }

    fun isEncrypted(raw: String): Boolean {
        return try {
            val o = JSONObject(raw)
            o.has("salt") && o.has("iv") && o.has("data") && o.has("hash")
        } catch (e: Exception) {
            false
        }
    }

    fun decrypt(raw: String, passphrase: String): String {
        val o = JSONObject(raw)
        require(o.has("salt") && o.has("iv") && o.has("data") && o.has("hash")) { "Not a BackupCrypto envelope" }
        val salt = Base64.getDecoder().decode(o.getString("salt"))
        val iv = Base64.getDecoder().decode(o.getString("iv"))
        val data = Base64.getDecoder().decode(o.getString("data"))
        val key = SecretKeySpec(deriveKey(passphrase, salt), "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        val plain = cipher.doFinal(data)
        val text = String(plain, StandardCharsets.UTF_8)
        check(sha256Hex(text) == o.getString("hash")) { "Backup integrity check failed" }
        return text
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(passphrase.toByteArray(StandardCharsets.UTF_8) + salt)
    }

    fun sha256Hex(text: String): String {
        val d = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(StandardCharsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }
}
