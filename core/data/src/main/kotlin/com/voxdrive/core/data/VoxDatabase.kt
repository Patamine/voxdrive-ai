package com.voxdrive.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CommandHistoryEntity::class], version = 1, exportSchema = false)
abstract class VoxDatabase : RoomDatabase() {
    abstract fun commandHistoryDao(): CommandHistoryDao

    companion object {
        fun build(context: Context): VoxDatabase =
            Room.databaseBuilder(context, VoxDatabase::class.java, "voxdrive.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
