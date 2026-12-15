package com.example.gametracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gametracker.data.repository.AuthRepository
import com.example.gametracker.domain.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val registered: Boolean = false,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Введите логин и пароль")
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            val r = repository.login(username, password)
            _state.value = if (r is Result.Failure) AuthUiState(error = r.message) else AuthUiState()
        }
    }

    fun register(username: String, email: String, password: String, confirm: String) {
        if (username.isBlank() || email.isBlank()) {
            _state.value = AuthUiState(error = "Заполните логин и email")
            return
        }
        if (password.length < 8) {
            _state.value = AuthUiState(error = "Пароль должен быть не короче 8 символов")
            return
        }
        if (password != confirm) {
            _state.value = AuthUiState(error = "Пароли не совпадают")
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            val r = repository.register(username, email, password)
            _state.value = if (r is Result.Failure) AuthUiState(error = r.message) else AuthUiState(registered = true)
        }
    }
}
