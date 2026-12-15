package com.example.gametracker

import com.example.gametracker.data.remote.ErrorDto
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

fun Exception.userMessage(): String = when (this) {
    is HttpException -> {
        val server = try {
            Gson().fromJson(response()?.errorBody()?.string(), ErrorDto::class.java)?.error
        } catch (_: Exception) {
            null
        }
        server ?: "Ошибка сервера (${code()})"
    }
    is IOException -> "Нет связи с сервером. Проверьте подключение"
    else -> "Неизвестная ошибка"
}
