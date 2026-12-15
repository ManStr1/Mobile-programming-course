package com.example.gametracker

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.gametracker.notifications.Notifications

enum class MainTab(val title: String, val icon: ImageVector) {
    CATALOG("Каталог", Icons.Filled.Search),
    TRACKER("Трекер", Icons.AutoMirrored.Filled.List),
    PROFILE("Профиль", Icons.Filled.Person),
}

@Composable
fun MainScreen(guest: Boolean, onLoginRequested: () -> Unit) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(guest) {
        if (!guest && !Notifications.hasPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var tab by rememberSaveable { mutableStateOf(MainTab.CATALOG) }
    var gameId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tab = item
                            gameId = null
                        },
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            val openGame = gameId
            when {
                openGame != null -> GameDetailScreen(
                    gameId = openGame,
                    guest = guest,
                    onLoginRequested = onLoginRequested,
                    onBack = { gameId = null },
                )
                tab == MainTab.CATALOG -> CatalogScreen { gameId = it }
                tab == MainTab.TRACKER -> if (guest) {
                    GuestPlaceholder("Трекер доступен после входа", onLoginRequested)
                } else {
                    TrackerScreen { id ->
                        gameId = id
                        tab = MainTab.CATALOG
                    }
                }
                else -> if (guest) {
                    GuestPlaceholder("Профиль доступен после входа", onLoginRequested)
                } else {
                    ProfileScreen()
                }
            }
        }
    }
}

@Composable
private fun GuestPlaceholder(text: String, onLogin: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onLogin) { Text("Войти или зарегистрироваться") }
    }
}
