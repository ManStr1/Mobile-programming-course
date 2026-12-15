package com.example.gametracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [GameEntity::class, EntryEntity::class, ReviewEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun entryDao(): EntryDao
    abstract fun reviewDao(): ReviewDao
}
