package com.example.gametracker

val STATUS_LABELS: Map<String, String> = linkedMapOf(
    "PLANNED" to "Запланировано",
    "PLAYING" to "Играю",
    "COMPLETED" to "Пройдено",
    "DROPPED" to "Брошено",
)

fun statusLabel(status: String): String = STATUS_LABELS[status] ?: status
