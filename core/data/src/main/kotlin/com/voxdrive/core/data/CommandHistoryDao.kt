package com.voxdrive.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandHistoryDao {
    @Insert
    suspend fun insert(entry: CommandHistoryEntity)

    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<CommandHistoryEntity>>

    @Query("DELETE FROM command_history")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM command_history")
    suspend fun count(): Int
}
