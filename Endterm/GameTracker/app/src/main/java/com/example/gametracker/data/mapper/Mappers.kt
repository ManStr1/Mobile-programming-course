package com.example.gametracker.data.mapper

import com.example.gametracker.data.local.EntryEntity
import com.example.gametracker.data.local.EntryWithGame
import com.example.gametracker.data.local.GameEntity
import com.example.gametracker.data.remote.EntryDto
import com.example.gametracker.data.remote.GameSummaryDto
import com.example.gametracker.domain.Game
import com.example.gametracker.domain.TrackerEntry

fun GameSummaryDto.toEntity() = GameEntity(id, title, genre, platform, thumbnail)

fun EntryDto.toGameEntity() = GameEntity(gameId, title, genre, null, thumbnail)

fun EntryDto.toEntity() = EntryEntity(id, gameId, status, hours, rating, review, score, updatedAt)

fun GameEntity.toDomain() = Game(id, title, genre, platform, thumbnail)

fun EntryWithGame.toDomain() = TrackerEntry(
    id = entry.id,
    gameId = entry.gameId,
    title = game.title,
    genre = game.genre,
    thumbnail = game.thumbnail,
    status = entry.status,
    hours = entry.hours,
    rating = entry.rating,
    review = entry.review,
    score = entry.score,
    updatedAt = entry.updatedAt,
)

fun com.example.gametracker.data.remote.ReviewDto.toEntity() = com.example.gametracker.data.local.ReviewEntity(
    id = id,
    gameId = gameId,
    author = author,
    status = status,
    hours = hours,
    rating = rating,
    review = review,
    score = score,
    myVote = myVote,
    updatedAt = updatedAt,
)

fun com.example.gametracker.data.local.ReviewEntity.toDomain() = com.example.gametracker.domain.Review(
    id = id,
    gameId = gameId,
    author = author,
    status = status,
    hours = hours,
    rating = rating,
    review = review,
    score = score,
    myVote = myVote,
    updatedAt = updatedAt,
)
