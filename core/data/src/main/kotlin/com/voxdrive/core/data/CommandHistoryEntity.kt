package com.voxdrive.core.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "utterance") val utterance: String,
    @ColumnInfo(name = "intent_name") val intentName: String,
    @ColumnInfo(name = "outcome") val outcome: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
)
