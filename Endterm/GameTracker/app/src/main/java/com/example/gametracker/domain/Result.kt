package com.example.gametracker.domain

sealed interface Result<out T> {
    data class Success<T>(val data: T) : Result<T>
    data class Failure(val message: String, val unauthorized: Boolean = false) : Result<Nothing>
}
