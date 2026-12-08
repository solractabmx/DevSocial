package com.devsocial.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class DemoPost(val author: String, val time: String, val message: String)

@Composable
fun HomeScreen() {
    val posts = listOf(
        DemoPost("Equipo DevSocial", "Ahora", "¡Bienvenido a DevSocial! Estamos construyendo una comunidad nueva."),
        DemoPost("DevSocial", "Hace un momento", "Comparte tus ideas, conecta con amigos y descubre nuevas comunidades.")
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("DevSocial", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Conecta con tu mundo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("¿Qué estás pensando?", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Próximamente podrás crear publicaciones con fotos y videos.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(posts) { post ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(post.author, style = MaterialTheme.typography.titleMedium)
                    Text(post.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text(post.message, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {}) { Text("♡ Me gusta") }
                        TextButton(onClick = {}) { Text("Comentar") }
                        TextButton(onClick = {}) { Text("Compartir") }
                    }
                }
            }
        }
    }
}
