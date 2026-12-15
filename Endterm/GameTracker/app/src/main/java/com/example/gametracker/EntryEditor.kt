package com.example.gametracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.gametracker.domain.TrackerEntry

@Composable
fun EntryEditDialog(
    entry: TrackerEntry,
    onDismiss: () -> Unit,
    onSave: (String, Double, Int?, String) -> Unit,
) {
    var status by remember(entry.id, entry.updatedAt) { mutableStateOf(entry.status) }
    var hours by remember(entry.id, entry.updatedAt) { mutableStateOf(entry.hours.toString()) }
    var rating by remember(entry.id, entry.updatedAt) { mutableStateOf(entry.rating?.toString() ?: "") }
    var review by remember(entry.id, entry.updatedAt) { mutableStateOf(entry.review ?: "") }
    val title = if (entry.review.isNullOrBlank()) "Добавить обзор" else "Изменить обзор"

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 6.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(entry.title, style = MaterialTheme.typography.bodyMedium)

                Text("Статус", style = MaterialTheme.typography.titleSmall)
                STATUS_LABELS.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (key, label) ->
                            FilterChip(selected = status == key, onClick = { status = key }, label = { Text(label) })
                        }
                    }
                }

                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("Часов сыграно") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rating,
                    onValueChange = { rating = it },
                    label = { Text("Оценка 1–10") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = review,
                    onValueChange = { review = it },
                    label = { Text("Ваш обзор") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Button(
                        onClick = {
                            onSave(
                                status,
                                hours.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                rating.toIntOrNull(),
                                review,
                            )
                        },
                    ) {
                        Text("Сохранить")
                    }
                }
            }
        }
    }
}
