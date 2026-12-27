package com.desiigna.statement.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BackupCryptoTest {
    @Test
    fun `round trip preserves payload`() {
        val plain = """{"statements":[],"ids":[]}"""
        val enc = BackupCrypto.encrypt(plain, "hunter2")
        assertTrue(BackupCrypto.isEncrypted(enc))
        val dec = BackupCrypto.decrypt(enc, "hunter2")
        assertEquals(plain, dec)
    }

    @Test
    fun `wrong passphrase fails`() {
        val enc = BackupCrypto.encrypt("payload", "right")
        var failed = false
        try {
            BackupCrypto.decrypt(enc, "wrong")
        } catch (e: Exception) {
            failed = true
        }
        assertTrue(failed)
    }

    @Test
    fun `tampered payload fails integrity check`() {
        val plain = "hello"
        val enc = BackupCrypto.encrypt(plain, "pw")
        val o = org.json.JSONObject(enc)
        o.put("data", "bm90LWpzb24")
        val bad = o.toString()
        val failed = runCatching { BackupCrypto.decrypt(bad, "pw") }.isFailure
        assertTrue(failed)
    }

    @Test
    fun `plain json is not treated as encrypted`() {
        assertFalse(BackupCrypto.isEncrypted("{\"statements\":[]}"))
    }
}
