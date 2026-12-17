package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM paired_devices ORDER BY pairedAtMs DESC")
    fun observeAll(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM paired_devices WHERE id = :deviceId LIMIT 1")
    suspend fun getById(deviceId: String): DeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceEntity)

    @Query("UPDATE paired_devices SET displayName = :newName WHERE id = :deviceId")
    suspend fun rename(deviceId: String, newName: String)

    @Query("UPDATE paired_devices SET autoReconnect = :enabled WHERE id = :deviceId")
    suspend fun updateAutoReconnect(deviceId: String, enabled: Boolean)

    @Query("DELETE FROM paired_devices WHERE id = :deviceId")
    suspend fun deleteById(deviceId: String)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity_events ORDER BY timestampMs DESC LIMIT 200")
    fun observeRecent(): Flow<List<ActivityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: ActivityEventEntity)

    @Query("DELETE FROM activity_events")
    suspend fun clearAll()
}

@Dao
interface AiHistoryDao {
    @Query("SELECT * FROM ai_messages ORDER BY timestampMs ASC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: AiMessageEntity)

    @Query("UPDATE ai_messages SET proposalExecuted = :executed WHERE id = :messageId")
    suspend fun updateProposalExecuted(messageId: String, executed: Boolean)

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM file_transfers ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<TransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transfer: TransferEntity)

    @Query("DELETE FROM file_transfers WHERE status = 'COMPLETED'")
    suspend fun deleteCompleted()
}
