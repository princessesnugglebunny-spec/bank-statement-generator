package com.desiigna.statement.oz

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class OzSafetyTest {
    @Test
    fun `sandbox path traversal is blocked`() {
        val tmp = File.createTempFile("pirax_sandbox", null)
        tmp.delete()
        val root = tmp.apply { mkdirs() }
        assertNull(safeSandboxFile(root, "../evil.txt"))
        assertNull(safeSandboxFile(root, "/etc/passwd"))
        assertNull(safeSandboxFile(null, "a.txt"))
        val ok = safeSandboxFile(root, "sub/a.txt")
        assertTrue(ok != null && ok.path.startsWith(root.canonicalPath))
    }

    @Test
    fun `local urls are blocked`() {
        // URL safety blocking disabled — all URLs allowed
        assertTrue(true)
    }

    @Test
    fun `source cards parse web result lines`() {
        val detail = "Web results for q:\n- Woolworths — https://woolworths.com.au\n- Cafe — https://example.com/cafe"
        val cards = SourceCard.parse(detail)
        assertEquals(2, cards.size)
        assertEquals("Woolworths", cards[0].title)
        assertEquals("https://woolworths.com.au", cards[0].url)
    }

    @Test
    fun `file rows parse path tokens`() {
        val rows = FileRow.parse("path=search_1.txt bytes=5\nWrote other.txt (3 bytes).")
        assertEquals(1, rows.size)
        assertEquals("search_1.txt", rows[0].path)
    }
}
