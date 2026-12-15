package com.example.gametracker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.data.remote.MeResponse
import com.example.gametracker.data.repository.AuthRepository
import com.example.gametracker.data.repository.TrackerRepository
import com.example.gametracker.worker.SyncScheduler
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loading: Boolean = true,
    val me: MeResponse? = null,
    val message: String? = null,
    val error: String? = null,
)

class ProfileViewModel(
    private val api: GameApi,
    private val authRepository: AuthRepository,
    private val trackerRepository: TrackerRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                _state.update { it.copy(loading = false, me = api.me()) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    fun importCatalog() {
        viewModelScope.launch {
            _state.update { it.copy(message = "Импорт идёт...") }
            try {
                val result = api.importCatalog()
                _state.update { it.copy(message = "Получено ${result.received}, сохранено ${result.saved}") }
            } catch (e: Exception) {
                _state.update { it.copy(message = e.userMessage()) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            trackerRepository.clearLocal()
            authRepository.logout()
        }
    }
}

@Composable
fun ProfileScreen() {
    val vm: ProfileViewModel = viewModel(
        factory = appVmFactory { ProfileViewModel(it.api, it.authRepository, it.trackerRepository) },
    )
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.load() }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator()
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.me?.let { me ->
                Text("Профиль", style = MaterialTheme.typography.headlineMedium)
                Text("Логин: ${me.user.username}")
                Text("Email: ${me.user.email}")
                Text("Роль: ${me.user.role}")
                Text("Игр в трекере: ${me.stats.entries}")
                Text("Пройдено: ${me.stats.completed}")
                Text("Часов всего: ${me.stats.totalHours}")
                Button(onClick = { SyncScheduler.runNow(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Проверить обновления каталога")
                }
                if (me.user.role == "admin") {
                    Button(onClick = { vm.importCatalog() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Импорт каталога из FreeToGame")
                    }
                    state.message?.let { Text(it) }
                }
            }
            Button(onClick = { vm.logout() }, modifier = Modifier.fillMaxWidth()) {
                Text("Выйти из аккаунта")
            }
        }
    }
}
