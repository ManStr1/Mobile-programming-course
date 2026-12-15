package com.example.gametracker.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val genre: String?,
    val platform: String?,
    val thumbnail: String?,
)

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("gameId", unique = true)],
)
data class EntryEntity(
    @PrimaryKey val id: Long,
    val gameId: Long,
    val status: String,
    val hours: Double,
    val rating: Int?,
    val review: String?,
    val score: Int,
    val updatedAt: Long,
)

@Entity(tableName = "reviews", indices = [Index("gameId")])
data class ReviewEntity(
    @PrimaryKey val id: Long,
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

data class EntryWithGame(
    @Embedded val entry: EntryEntity,
    @Relation(parentColumn = "gameId", entityColumn = "id")
    val game: GameEntity,
)
