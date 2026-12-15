package com.example.gametracker.domain

data class Game(
    val id: Long,
    val title: String,
    val genre: String?,
    val platform: String?,
    val thumbnail: String?,
)

data class TrackerEntry(
    val id: Long,
    val gameId: Long,
    val title: String,
    val genre: String?,
    val thumbnail: String?,
    val status: String,
    val hours: Double,
    val rating: Int?,
    val review: String?,
    val score: Int,
    val updatedAt: Long,
)

data class Review(
    val id: Long,
    val gameId: Long,
    val author: String,
    val status: String,
    val hours: Double,
    val rating: Int?,
    val review: String,
    val score: Int,
    val myVote: Int,
    val updatedAt: Long,
)
