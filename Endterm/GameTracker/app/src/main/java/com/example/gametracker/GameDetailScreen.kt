package com.example.gametracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.gametracker.domain.Review

@Composable
fun GameDetailScreen(gameId: Long, guest: Boolean, onLoginRequested: () -> Unit, onBack: () -> Unit) {
    val vm: GameDetailViewModel = viewModel(
        key = "game-$gameId",
        factory = appVmFactory { GameDetailViewModel(it.api, it.reviewRepository, gameId) },
    )
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Назад")
            }
        }
        state.message?.let { m -> item { Text(m, color = MaterialTheme.colorScheme.primary) } }
        if (state.loading) item { CircularProgressIndicator() }
        state.error?.let { err -> item { Text(err, color = MaterialTheme.colorScheme.error) } }

        state.detail?.let { d ->
            item {
                AsyncImage(
                    model = d.game.thumbnail,
                    contentDescription = d.game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
            item { Text(d.game.title, style = MaterialTheme.typography.headlineSmall) }
            item {
                Text(
                    listOfNotNull(d.game.genre, d.game.platform, d.game.developer).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            item {
                Text("Игроков в трекере: ${d.stats.players}")
                Text("Среднее время прохождения: ${d.stats.avgHours?.let { "$it ч" } ?: "нет данных"}")
                Text("Средняя оценка: ${d.stats.avgRating ?: "нет данных"}")
            }

            item { Text("Обзоры", style = MaterialTheme.typography.titleMedium) }
            if (state.reviews.isEmpty()) item { Text("Пока нет обзоров") }
            items(state.reviews, key = { it.id }) { review ->
                ReviewItem(review) { value -> if (guest) onLoginRequested() else vm.vote(review, value) }
            }

            item {
                val mine = d.myEntry
                if (guest) {
                    Button(onClick = onLoginRequested, modifier = Modifier.fillMaxWidth()) {
                        Text("Войдите, чтобы добавить в трекер")
                    }
                } else if (mine == null) {
                    Button(
                        enabled = !state.saving,
                        onClick = { vm.addToTracker() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.saving) "Добавляем..." else "Добавить в трекер")
                    }
                } else {
                    Text("Уже в трекере: ${statusLabel(mine.status)}. Обзор пишется во вкладке «Трекер».")
                }
            }
        }

    }
}

private val VoteGray = Color(0xFF9E9E9E)
private val VoteGreen = Color(0xFF2E7D32)
private val VoteRed = Color(0xFFC62828)
private val StatusPlayingColor = Color(0xFFF9A825)
private val StatusCompletedColor = Color(0xFF2E7D32)
private val StarColor = Color(0xFFFFB300)

@Composable
private fun ReviewItem(review: Review, onVote: (Int) -> Unit) {
    val statusColor = when (review.status) {
        "PLAYING" -> StatusPlayingColor
        "COMPLETED" -> StatusCompletedColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(review.author, style = MaterialTheme.typography.titleLarge)
        Text(
            "${statusLabel(review.status)} · ${review.hours} ч",
            style = MaterialTheme.typography.bodyMedium,
            color = statusColor,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = StarColor)
            Spacer(Modifier.width(4.dp))
            Text("Оценка игрока: ${review.rating ?: "—"}", style = MaterialTheme.typography.titleSmall)
        }
        Text(review.review, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onVote(1) }) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Согласен",
                    tint = if (review.myVote == 1) VoteGreen else VoteGray,
                )
            }
            Text("${review.score}", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onVote(-1) }) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = "Не согласен",
                    tint = if (review.myVote == -1) VoteRed else VoteGray,
                )
            }
        }
    }
}
