package com.example.gametracker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.gametracker.domain.TrackerEntry

@Composable
fun TrackerScreen(onGameClick: (Long) -> Unit) {
    val vm: TrackerViewModel = viewModel(factory = appVmFactory { TrackerViewModel(it.trackerRepository) })
    val state by vm.state.collectAsState()
    var editing by remember { mutableStateOf<TrackerEntry?>(null) }
    LaunchedEffect(Unit) { vm.refresh() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Мой трекер", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = { vm.refresh() }, enabled = !state.loading) { Text("Обновить") }
        }
        if (state.loading) CircularProgressIndicator()
        state.error?.let {
            Text("Не удалось обновить, показаны сохранённые данные: $it", color = MaterialTheme.colorScheme.error)
        }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (!state.loading && state.items.isEmpty()) {
            Text("Пока пусто. Найдите игру в каталоге и добавьте её.")
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.items, key = { it.id }) { entry ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    AsyncImage(
                        model = entry.thumbnail,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 80.dp, height = 45.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onGameClick(entry.gameId) },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.clickable { onGameClick(entry.gameId) },
                        )
                        Text(
                            "${statusLabel(entry.status)} · ${entry.hours} ч" +
                                (entry.rating?.let { " · оценка $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        entry.review?.takeIf { it.isNotBlank() }?.let {
                            Text(it, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row {
                            TextButton(onClick = { editing = entry }) {
                                Text(if (entry.review.isNullOrBlank()) "Добавить обзор" else "Изменить обзор")
                            }
                            TextButton(onClick = { vm.delete(entry.id) }) { Text("Удалить") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { entry ->
        EntryEditDialog(
            entry = entry,
            onDismiss = { editing = null },
            onSave = { status, hours, rating, review ->
                vm.saveEntry(entry, status, hours, rating, review)
                editing = null
            },
        )
    }
}
