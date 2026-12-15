package com.example.gametracker.data.repository

import com.example.gametracker.data.local.AppDatabase
import com.example.gametracker.data.mapper.toDomain
import com.example.gametracker.data.mapper.toEntity
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.domain.Game
import com.example.gametracker.domain.Result
import com.example.gametracker.userMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CatalogRepository(
    private val api: GameApi,
    private val db: AppDatabase,
) {
    fun observeGames(query: String): Flow<List<Game>> =
        db.gameDao().observeByTitle(likePattern(query)).map { list -> list.map { it.toDomain() } }

    suspend fun refreshGames(query: String): Result<Int> = try {
        val before = db.gameDao().count()
        val items = api.searchGames(query.trim(), limit = 50).items
        db.gameDao().upsertAll(items.map { it.toEntity() })
        Result.Success(db.gameDao().count() - before)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    private fun likePattern(query: String): String {
        val escaped = query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }
}
