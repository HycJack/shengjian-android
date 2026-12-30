package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Persists ONLY finalized text transcripts and minimal metadata when user enables history.
 * Strictly forbids storing audio, PCM, raw SSE events, reasoning fields, control tags, or API keys.
 */
@Entity(
    tableName = "chat_sessions",
    indices = [Index(value = ["configKey", "updatedAtMs"])]
)
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val configKey: String,
    val scenario: String,
    val language: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId", "createdAtMs"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String, // "user" | "assistant" | "system_note"
    val text: String,
    val scenario: String,
    val language: String,
    val configKey: String,
    val unclear: Boolean,
    val statusNote: String,
    val createdAtMs: Long
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAtMs DESC")
    fun observeAllSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE configKey = :configKey ORDER BY updatedAtMs DESC")
    fun observeSessionsForConfig(configKey: String): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAtMs ASC")
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND configKey = :configKey ORDER BY createdAtMs ASC")
    suspend fun getMessagesForSession(sessionId: String, configKey: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ChatSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM chat_sessions")
    suspend fun clearAllSessions()
}

@Database(
    entities = [ChatSessionEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: HistoryDatabase? = null

        fun getInstance(context: Context): HistoryDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HistoryDatabase::class.java,
                    "shengjian_history.db"
                ).build().also { INSTANCE = it }
            }
    }
}
