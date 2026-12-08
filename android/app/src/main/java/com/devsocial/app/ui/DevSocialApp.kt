package com.devsocial.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.devsocial.app.ui.screens.HomeScreen
import com.devsocial.app.ui.screens.PlaceholderScreen

private data class TabItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun DevSocialApp() {
    val tabs = listOf(
        TabItem("Inicio", Icons.Default.Home),
        TabItem("Amigos", Icons.Default.People),
        TabItem("Crear", Icons.Default.AddCircle),
        TabItem("Chat", Icons.Default.ChatBubble),
        TabItem("Perfil", Icons.Default.Person)
    )
    var selected by remember { mutableIntStateOf(0) }
    Scaffold(bottomBar = {
        NavigationBar {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(selected == index, { selected = index },
                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                    label = { Text(tab.title) })
            }
        }
    }) { padding ->
        Box(Modifier.padding(padding)) {
            when (selected) {
                0 -> HomeScreen()
                1 -> PlaceholderScreen("Amigos", "Encuentra personas y conecta con ellas.")
                2 -> PlaceholderScreen("Crear publicación", "Aquí podrás compartir texto, fotos y videos.")
                3 -> PlaceholderScreen("Mensajes", "Tus conversaciones aparecerán aquí.")
                else -> PlaceholderScreen("Tu perfil", "Tu información y publicaciones estarán aquí.")
            }
        }
    }
}
