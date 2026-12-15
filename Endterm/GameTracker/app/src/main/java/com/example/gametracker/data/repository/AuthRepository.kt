package com.example.gametracker.data.repository

import com.example.gametracker.data.remote.AuthResponse
import com.example.gametracker.data.remote.ErrorDto
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.data.remote.LoginRequest
import com.example.gametracker.data.remote.RegisterRequest
import com.example.gametracker.data.session.SessionStore
import com.example.gametracker.domain.Result
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

class AuthRepository(
    private val api: GameApi,
    private val session: SessionStore,
) {
    val token: Flow<String?> = session.token

    suspend fun login(username: String, password: String): Result<Unit> = try {
        val response = api.login(LoginRequest(username.trim(), password))
        session.saveToken(response.token)
        Result.Success(Unit)
    } catch (e: Exception) {
        toFailure(e)
    }

    suspend fun register(username: String, email: String, password: String): Result<Unit> = try {
        api.register(RegisterRequest(username.trim(), email.trim(), password))
        Result.Success(Unit)
    } catch (e: Exception) {
        toFailure(e)
    }

    suspend fun logout() = session.clear()

    private fun toFailure(e: Exception): Result.Failure = when (e) {
        is HttpException -> {
            val serverMessage = try {
                Gson().fromJson(e.response()?.errorBody()?.string(), ErrorDto::class.java)?.error
            } catch (_: Exception) {
                null
            }
            val message = serverMessage ?: when (e.code()) {
                401 -> "Неверный логин или пароль"
                409 -> "Логин или email уже заняты"
                400 -> "Проверьте введённые данные"
                else -> "Ошибка сервера (${e.code()})"
            }
            Result.Failure(message, unauthorized = e.code() == 401)
        }
        is IOException -> Result.Failure("Нет связи с сервером. Проверьте подключение и адрес бэкенда")
        else -> Result.Failure("Неизвестная ошибка")
    }
}
