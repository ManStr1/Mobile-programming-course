package com.example.gametracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gametracker.data.remote.EntryCreateRequest
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.data.remote.GameDetailDto
import com.example.gametracker.data.repository.ReviewRepository
import com.example.gametracker.domain.Result
import com.example.gametracker.domain.Review
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameDetailUiState(
    val loading: Boolean = true,
    val detail: GameDetailDto? = null,
    val reviews: List<Review> = emptyList(),
    val saving: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class GameDetailViewModel(
    private val api: GameApi,
    private val reviewRepository: ReviewRepository,
    private val gameId: Long,
) : ViewModel() {
    private val _state = MutableStateFlow(GameDetailUiState())
    val state: StateFlow<GameDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            reviewRepository.observeReviews(gameId).collect { list -> _state.update { it.copy(reviews = list) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val detail = api.gameDetail(gameId)
                _state.update { it.copy(loading = false, detail = detail) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.userMessage()) }
            }
            val refreshed = reviewRepository.refresh(gameId)
            if (refreshed is Result.Failure) {
                _state.update { it.copy(error = "Обзоры не обновлены: ${refreshed.message}") }
            }
        }
    }

    fun addToTracker() {
        viewModelScope.launch {
            _state.update { it.copy(saving = true, message = null) }
            try {
                api.createEntry(EntryCreateRequest(gameId, "PLANNED", 0.0, null, null))
                _state.update { it.copy(saving = false, message = "Игра добавлена в трекер") }
                load()
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, message = e.userMessage()) }
            }
        }
    }

    fun vote(review: Review, value: Int) {
        viewModelScope.launch {
            val result = reviewRepository.vote(review, value)
            if (result is Result.Failure) {
                _state.update { it.copy(message = result.message) }
            }
        }
    }
}
