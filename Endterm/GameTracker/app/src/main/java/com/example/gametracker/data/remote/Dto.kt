package com.example.gametracker.data.remote

data class UserDto(val id: Long, val username: String, val email: String, val role: String)
data class AuthResponse(val token: String, val user: UserDto)
data class LoginRequest(val username: String, val password: String)
data class RegisterRequest(val username: String, val email: String, val password: String)

data class MeStatsDto(val entries: Int, val completed: Int, val totalHours: Double)
data class MeResponse(val user: UserDto, val stats: MeStatsDto)

data class GameSummaryDto(val id: Long, val title: String, val genre: String?, val platform: String?, val thumbnail: String?)
data class GameListDto(val total: Int, val items: List<GameSummaryDto>)

data class GameDetailDto(
    val game: GameDetailGameDto,
    val stats: GameStatsDto,
    val myEntry: EntryDto?,
)
data class GameDetailGameDto(
    val id: Long, val title: String, val genre: String?, val platform: String?,
    val publisher: String?, val developer: String?, val releaseDate: String?,
    val thumbnail: String?, val description: String?,
)
data class GameStatsDto(val players: Int, val avgHours: Double?, val avgRating: Double?, val reviews: Int)

data class EntryDto(
    val id: Long, val gameId: Long, val title: String, val genre: String?, val thumbnail: String?,
    val status: String, val hours: Double, val rating: Int?, val review: String?, val score: Int,
    val createdAt: Long, val updatedAt: Long,
)
data class EntryListDto(val items: List<EntryDto>)
data class EntryCreateRequest(val gameId: Long, val status: String, val hours: Double, val rating: Int?, val review: String?)
data class EntryUpdateRequest(val status: String? = null, val hours: Double? = null, val rating: Int? = null, val review: String? = null)

data class ReviewDto(
    val id: Long, val gameId: Long, val author: String, val status: String, val hours: Double,
    val rating: Int?, val review: String, val score: Int, val myVote: Int, val updatedAt: Long,
)
data class ReviewListDto(val total: Int, val items: List<ReviewDto>)
data class VoteRequest(val value: Int)
data class VoteResponse(val score: Int, val myVote: Int)

data class ImportResultDto(val received: Int, val saved: Int)
data class ErrorDto(val error: String)
