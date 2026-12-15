package com.example.gametracker.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

class SessionStore(private val context: Context) {
    private val tokenKey = stringPreferencesKey("token")

    val state: Flow<SessionState> = context.sessionDataStore.data
        .map<Preferences, SessionState> { SessionState.Ready(it[tokenKey]) }
        .onStart { emit(SessionState.Loading) }

    val token: Flow<String?> = context.sessionDataStore.data.map { it[tokenKey] }

    suspend fun saveToken(token: String) {
        context.sessionDataStore.edit { it[tokenKey] = token }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.remove(tokenKey) }
    }
}

sealed interface SessionState {
    data object Loading : SessionState
    data class Ready(val token: String?) : SessionState
}
