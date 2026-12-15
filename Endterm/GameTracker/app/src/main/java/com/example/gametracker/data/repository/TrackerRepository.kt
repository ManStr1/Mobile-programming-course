package com.example.gametracker.data.repository

import androidx.room.withTransaction
import com.example.gametracker.data.local.AppDatabase
import com.example.gametracker.data.mapper.toDomain
import com.example.gametracker.data.mapper.toEntity
import com.example.gametracker.data.mapper.toGameEntity
import com.example.gametracker.data.remote.EntryCreateRequest
import com.example.gametracker.data.remote.EntryUpdateRequest
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.domain.Result
import com.example.gametracker.domain.TrackerEntry
import com.example.gametracker.userMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TrackerRepository(
    private val api: GameApi,
    private val db: AppDatabase,
) {
    fun observeEntries(): Flow<List<TrackerEntry>> =
        db.entryDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun refresh(): Result<Unit> = try {
        val items = api.myEntries().items
        db.withTransaction {
            db.gameDao().insertMissing(items.map { it.toGameEntity() })
            db.entryDao().clear()
            db.entryDao().upsertAll(items.map { it.toEntity() })
        }
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    suspend fun add(gameId: Long): Result<Unit> = try {
        val created = api.createEntry(EntryCreateRequest(gameId, "PLANNED", 0.0, null, null))
        db.gameDao().insertMissing(listOf(created.toGameEntity()))
        db.entryDao().upsert(created.toEntity())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    suspend fun save(entry: TrackerEntry, status: String, hours: Double, rating: Int?, review: String): Result<Unit> = try {
        val updated = api.updateEntry(entry.id, EntryUpdateRequest(status, hours, rating, review.trim()))
        db.entryDao().upsert(updated.toEntity())
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    suspend fun delete(id: Long): Result<Unit> = try {
        api.deleteEntry(id)
        db.entryDao().delete(id)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    suspend fun clearLocal() = db.entryDao().clear()
}
