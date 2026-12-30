package com.example.data

import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.util.UUID

/**
 * Coordinates memory-only sessions (when history toggle is OFF) vs Room-persisted sessions
 * (when history toggle is ON). Disabling the toggle stops new writes without deleting existing rows.
 */
class HistoryRepository(private val dao: HistoryDao) {
    fun observeAllSessions(): Flow<List<ChatSessionEntity>> = dao.observeAllSessions()

    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> = dao.observeMessages(sessionId)

    suspend fun recordMessage(
        persistEnabled: Boolean,
        sessionId: String,
        sessionTitle: String,
        role: String,
        text: String,
        scenario: String,
        language: String,
        configKey: String,
        unclear: Boolean = false,
        statusNote: String = "",
        nowMs: Long = System.currentTimeMillis()
    ): ChatMessageEntity {
        val message = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = role,
            text = text,
            scenario = scenario,
            language = language,
            configKey = configKey,
            unclear = unclear,
            statusNote = statusNote,
            createdAtMs = nowMs
        )
        if (persistEnabled) {
            dao.upsertSession(
                ChatSessionEntity(
                    id = sessionId,
                    title = sessionTitle.take(36).ifBlank { "口语练习" },
                    configKey = configKey,
                    scenario = scenario,
                    language = language,
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
            )
            dao.upsertMessage(message)
        }
        return message
    }

    suspend fun loadIsolatedContext(sessionId: String, configKey: String): List<ChatMessageEntity> =
        dao.getMessagesForSession(sessionId, configKey)

    suspend fun deleteSession(sessionId: String) {
        dao.deleteSession(sessionId)
    }

    suspend fun clearAll() {
        dao.clearAllSessions()
    }

    companion object {
        /**
         * Generates a stable, non-reversible isolation key for Base URL + Model name without storing secrets.
         */
        fun computeConfigKey(normalizedBaseUrl: String, modelName: String): String {
            val raw = "${normalizedBaseUrl.trim().lowercase()}|${modelName.trim()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(8).joinToString("") { "%02x".format(it) }
        }
    }
}
