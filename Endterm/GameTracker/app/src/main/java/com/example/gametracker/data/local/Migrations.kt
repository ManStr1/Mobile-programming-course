package com.example.gametracker.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS reviews (" +
                "id INTEGER NOT NULL PRIMARY KEY, " +
                "gameId INTEGER NOT NULL, " +
                "author TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "hours REAL NOT NULL, " +
                "rating INTEGER, " +
                "review TEXT NOT NULL, " +
                "score INTEGER NOT NULL, " +
                "myVote INTEGER NOT NULL, " +
                "updatedAt INTEGER NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_reviews_gameId ON reviews (gameId)")
    }
}
