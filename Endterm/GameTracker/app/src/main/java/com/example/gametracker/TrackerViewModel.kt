package com.example.gametracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gametracker.data.repository.TrackerRepository
import com.example.gametracker.domain.Result
import com.example.gametracker.domain.TrackerEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackerUiState(
    val loading: Boolean = false,
    val items: List<TrackerEntry> = emptyList(),
    val message: String? = null,
    val error: String? = null,
)

class TrackerViewModel(private val repository: TrackerRepository) : ViewModel() {
    private val _state = MutableStateFlow(TrackerUiState())
    val state: StateFlow<TrackerUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeEntries().collect { items -> _state.update { it.copy(items = items) } }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = repository.refresh()
            if (result is Result.Failure) {
                _state.update { it.copy(loading = false, error = result.message) }
            } else {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    fun saveEntry(entry: TrackerEntry, status: String, hours: Double, rating: Int?, review: String) {
        viewModelScope.launch {
            val result = repository.save(entry, status, hours, rating, review)
            val text = if (result is Result.Failure) result.message else "Сохранено"
            _state.update { it.copy(message = text) }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            val result = repository.delete(id)
            val text = if (result is Result.Failure) result.message else "Удалено"
            _state.update { it.copy(message = text) }
        }
    }
}
