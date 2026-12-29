package com.desiigna.statement.oz

/** UI snapshot for the Oz agent screen. */
data class OzUiState(
    val config: OzConfig = OzConfig(),
    val apiKeyMasked: String = "",
    val facts: List<MemoryFact> = emptyList(),
    val corpus: List<Business> = emptyList(),
    val candidates: List<Business> = emptyList(),
    val snapshots: List<CorpusSnapshot> = emptyList(),
    val log: List<AgentLogEntry> = emptyList(),
    val threads: List<OzThread> = emptyList(),
    val activeThreadId: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val status: String = "Oz is off.",
    val phase: String = "",
    val busy: Boolean = false,
    val lastCenter: String = "",
    val lastUserText: String = "",
    val lastErrorKind: OzErrorKind? = null,
) {
    val liveLabel: String
        get() = when {
            busy && phase.isNotBlank() -> phase
            busy -> "Working"
            config.enabled -> "Ready"
            else -> "Off"
        }
}

internal fun describeTool(call: OzToolCall): String {
    val label = when (call.name) {
        OzToolNames.MEMORY_SET -> "Remember a fact"
        OzToolNames.PLACES_SCAN -> "Scout · scan nearby places"
        OzToolNames.MEMORY_GET -> "Keeper · read memory"
        OzToolNames.CORPUS_SEARCH -> "Keeper · search corpus"
        OzToolNames.SNAPSHOT_CREATE -> "Keeper · save snapshot"
        OzToolNames.SETTINGS_TEST -> "Test connection"
        OzToolNames.AUDIT_LIST -> "Keeper · read audit log"
        else -> call.name
    }
    val needs = if (call.name in OzToolNames.requiresConfirmation) " — needs your approval" else ""
    return "$label$needs"
}

internal fun maskApiKey(key: String): String =
    if (key.length <= 8) if (key.isEmpty()) "" else "••••" else "••••${key.takeLast(4)}"
