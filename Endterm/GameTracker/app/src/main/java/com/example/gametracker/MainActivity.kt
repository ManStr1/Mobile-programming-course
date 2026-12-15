package com.example.gametracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gametracker.data.session.SessionState

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels {
        appVmFactory { AuthViewModel(it.authRepository) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GameTrackerApp
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val session by app.session.state.collectAsState(initial = SessionState.Loading)
                    var authRequested by rememberSaveable { mutableStateOf(false) }

                    when (val s = session) {
                        SessionState.Loading -> Box(modifier = Modifier.fillMaxSize())
                        is SessionState.Ready -> {
                            val token = s.token
                            LaunchedEffect(token) {
                                if (token != null) authRequested = false
                            }
                            when {
                                token != null -> UserSession(token, this@MainActivity) {
                                    MainScreen(guest = false, onLoginRequested = {})
                                }
                                authRequested -> Box(modifier = Modifier.fillMaxSize()) {
                                    AuthScreen(authViewModel)
                                    TextButton(
                                        onClick = { authRequested = false },
                                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("В каталог")
                                    }
                                }
                                else -> UserSession("guest", this@MainActivity) {
                                    MainScreen(guest = true, onLoginRequested = { authRequested = true })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun UserSession(
    sessionKey: String,
    activity: androidx.activity.ComponentActivity,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    val owner = androidx.compose.runtime.remember(sessionKey) { SessionViewModelOwner(activity) }
    androidx.compose.runtime.DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides owner,
    ) {
        content()
    }
}

private class SessionViewModelOwner(
    private val activity: androidx.activity.ComponentActivity,
) : androidx.lifecycle.ViewModelStoreOwner, androidx.lifecycle.HasDefaultViewModelProviderFactory {
    override val viewModelStore = androidx.lifecycle.ViewModelStore()
    override val defaultViewModelProviderFactory: androidx.lifecycle.ViewModelProvider.Factory
        get() = activity.defaultViewModelProviderFactory
    override val defaultViewModelCreationExtras: androidx.lifecycle.viewmodel.CreationExtras
        get() = activity.defaultViewModelCreationExtras
}
