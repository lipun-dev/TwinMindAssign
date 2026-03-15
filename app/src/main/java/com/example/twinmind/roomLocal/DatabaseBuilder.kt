package com.example.twinmind.roomLocal

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.twinmind.model.local.MeetingEntity
import com.example.twinmind.model.local.AudioChunkEntity
@Database(entities = [MeetingEntity::class, AudioChunkEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun twinMindDao(): TwinMindDao
}


