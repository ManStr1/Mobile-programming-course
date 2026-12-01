package com.example.mynotes.ui.external

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.mynotes.data.repo.ExternalProduct
import com.example.mynotes.ui.common.EmptyState
import com.example.mynotes.viewmodel.ApiUiState
import com.example.mynotes.viewmodel.ExternalProductsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExternalProductsScreen(vm: ExternalProductsViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Товары из сети") },
                navigationIcon = { TextButton(onClick = onBack) { Text("←") } }
            )
        }
    ) { pad ->
        when (val s = state) {
            is ApiUiState.Loading -> Column(
                Modifier.fillMaxSize().padding(pad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Загрузка…")
            }

            is ApiUiState.Error -> Column(
                Modifier.fillMaxSize().padding(pad).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(s.message, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.load() }) { Text("Повторить") }
            }

            is ApiUiState.Success -> {
                if (s.items.isEmpty()) {
                    EmptyState("Сервер вернул пустой список", modifier = Modifier.padding(pad))
                } else {
                    LazyColumn(
                        Modifier.padding(pad).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(s.items, key = { it.id }) { product ->
                            ExternalProductCard(product)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalProductCard(p: ExternalProduct) {
    val ctx = LocalContext.current
    ElevatedCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(p.thumbnail).crossfade(true).build(),
                contentDescription = p.title,
                modifier = Modifier.size(72.dp),
                contentScale = ContentScale.Crop,
                error = painterResource(id = android.R.drawable.ic_delete)
            )
            Column(Modifier.weight(1f)) {
                Text(p.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("${p.brand} · ${p.category}", style = MaterialTheme.typography.bodySmall)
                Text("★ %.1f".format(p.rating), style = MaterialTheme.typography.bodySmall)
            }
            Text("$%.2f".format(p.price), style = MaterialTheme.typography.titleMedium)
        }
    }
}
