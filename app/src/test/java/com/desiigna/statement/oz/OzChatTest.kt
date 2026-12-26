package com.desiigna.statement.oz

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OzChatTest {
    @Test
    fun `chat message round trips json`() {
        val msg = ChatMessage(threadId = "t1", role = "assistant", kind = "tool", text = "Scout scan", toolName = "places_scan", toolStatus = "pending", toolDetail = "{}")
        val restored = ChatMessage.fromJson(msg.toJson())
        assertEquals(msg.id, restored.id)
        assertEquals("t1", restored.threadId)
        assertEquals("places_scan", restored.toolName)
        assertEquals("pending", restored.toolStatus)
    }

    @Test
    fun `thread round trips json and defaults title`() {
        val blank = org.json.JSONObject().put("id", "x").put("title", "")
        assertEquals("New conversation", OzThread.fromJson(blank).title)
        val thread = OzThread()
        val restored = OzThread.fromJson(thread.toJson())
        assertEquals(thread.id, restored.id)
    }

    @Test
    fun `classifier maps provider failures`() {
        assertEquals(OzErrorKind.CONTENT_FILTER, OzErrorClassifier.classify("HTTP 200 content_filter"))
        assertEquals(OzErrorKind.AUTH, OzErrorClassifier.classify("HTTP 401 INVALID_TOKEN"))
        assertEquals(OzErrorKind.RATE_LIMIT, OzErrorClassifier.classify("HTTP 429 rate limit exceeded"))
        assertEquals(OzErrorKind.NETWORK, OzErrorClassifier.classify("UnknownHostException connect timed out"))
        assertEquals(OzErrorKind.EMPTY, OzErrorClassifier.classify("Empty response"))
        assertEquals(OzErrorKind.UNKNOWN, OzErrorClassifier.classify("weird failure"))
    }

    @Test
    fun `tool definitions include confirmation-gated tools`() {
        val defs = ozToolDefinitions()
        val names = (0 until defs.length()).map { defs.optJSONObject(it)?.optJSONObject("function")?.optString("name").orEmpty() }
        assertTrue(names.containsAll(listOf("memory_get", "memory_set", "corpus_search", "places_scan", "snapshot_create", "settings_test", "audit_list", "bsb_validate", "bsb_lookup", "balance_check", "scam_check", "export_preview", "doctor_run", "research_payslip_credit", "budget_snapshot", "memory_curate", "audit_explain", "money_plan", "checklist_status", "checklist_set", "web_search", "web_fetch", "file_list", "file_read", "file_write", "file_delete", "file_download", "guides_list", "guide_read", "note_save", "undo_last_write", "export_redacted_preview", "receipt_draft_create", "income_draft_create", "payslip_draft_create", "ocr_extract_text", "undo_last_draft", "receipt_draft_preview", "income_draft_preview", "payslip_draft_preview", "action_timeline", "undo_last_sandbox", "pdf_render_page")))
        assertEquals(setOf("memory_set", "places_scan", "bsb_lookup", "research_payslip_credit", "checklist_set", "web_search", "web_fetch", "file_write", "file_delete", "file_download", "note_save", "undo_last_write", "receipt_draft_create", "income_draft_create", "payslip_draft_create", "ocr_extract_text", "undo_last_draft", "undo_last_sandbox", "pdf_render_page"), OzToolNames.requiresConfirmation)
    }

    @Test
    fun `error kinds carry plain guidance`() {
        OzErrorKind.entries.forEach { kind ->
            assertTrue(kind.title.isNotBlank())
            assertTrue(kind.guidance.isNotBlank())
        }
    }
}
