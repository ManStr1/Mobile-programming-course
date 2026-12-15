package com.example.gametracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE title LIKE :pattern ESCAPE '\\' ORDER BY title LIMIT 200")
    fun observeByTitle(pattern: String): Flow<List<GameEntity>>

    @Query("SELECT COUNT(*) FROM games")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(games: List<GameEntity>)
}

@Dao
interface EntryDao {
    @Transaction
    @Query("SELECT * FROM entries ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<EntryWithGame>>

    @Upsert
    suspend fun upsert(entry: EntryEntity)

    @Upsert
    suspend fun upsertAll(entries: List<EntryEntity>)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM entries")
    suspend fun clear()
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE gameId = :gameId ORDER BY score DESC, updatedAt DESC")
    fun observeForGame(gameId: Long): Flow<List<ReviewEntity>>

    @Query("DELETE FROM reviews WHERE gameId = :gameId")
    suspend fun clearForGame(gameId: Long)

    @Upsert
    suspend fun upsertAll(reviews: List<ReviewEntity>)

    @Query("UPDATE reviews SET score = :score, myVote = :myVote WHERE id = :id")
    suspend fun updateVote(id: Long, score: Int, myVote: Int)
}
