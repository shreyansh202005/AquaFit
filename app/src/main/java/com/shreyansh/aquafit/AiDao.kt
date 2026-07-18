package com.shreyansh.aquafit

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Insert
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()

    @Query("SELECT * FROM ai_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<AiReport>>

    @Insert
    suspend fun insertReport(report: AiReport)
}
