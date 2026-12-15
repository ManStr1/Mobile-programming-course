package com.example.gametracker.data.repository

import androidx.room.withTransaction
import com.example.gametracker.data.local.AppDatabase
import com.example.gametracker.data.mapper.toDomain
import com.example.gametracker.data.mapper.toEntity
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.data.remote.VoteRequest
import com.example.gametracker.domain.Result
import com.example.gametracker.domain.Review
import com.example.gametracker.userMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReviewRepository(
    private val api: GameApi,
    private val db: AppDatabase,
) {
    fun observeReviews(gameId: Long): Flow<List<Review>> =
        db.reviewDao().observeForGame(gameId).map { list -> list.map { it.toDomain() } }

    suspend fun refresh(gameId: Long): Result<Unit> = try {
        val items = api.reviews(gameId, "top").items
        db.withTransaction {
            db.reviewDao().clearForGame(gameId)
            db.reviewDao().upsertAll(items.map { it.toEntity() })
        }
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }

    suspend fun vote(review: Review, value: Int): Result<Unit> = try {
        val newValue = if (review.myVote == value) 0 else value
        val result = api.vote(review.id, VoteRequest(newValue))
        db.reviewDao().updateVote(review.id, result.score, result.myVote)
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Failure(e.userMessage())
    }
}
