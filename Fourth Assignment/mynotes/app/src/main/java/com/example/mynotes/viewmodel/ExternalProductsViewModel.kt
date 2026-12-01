package com.example.mynotes.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mynotes.data.remote.RemoteApi
import com.example.mynotes.data.repo.ExternalProduct
import com.example.mynotes.data.repo.ExternalProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

sealed interface ApiUiState {
    object Loading : ApiUiState
    data class Success(val items: List<ExternalProduct>) : ApiUiState
    data class Error(val message: String) : ApiUiState
}

class ExternalProductsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ExternalProductRepository(RemoteApi.products)

    private val _state = MutableStateFlow<ApiUiState>(ApiUiState.Loading)
    val state: StateFlow<ApiUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }
    fun load() {
        loadJob?.cancel()
        _state.value = ApiUiState.Loading
        loadJob = viewModelScope.launch {
            repo.fetchProducts().fold(
                onSuccess = { _state.value = ApiUiState.Success(it) },
                onFailure = { _state.value = ApiUiState.Error(messageFor(it)) }
            )
        }
    }

    private fun messageFor(e: Throwable): String = when (e) {
        is IOException -> "Нет соединения с сервером. Проверьте интернет."
        is HttpException -> "Сервер ответил ошибкой ${e.code()}."
        else -> "Не удалось получить данные. Попробуйте ещё раз."
    }
}