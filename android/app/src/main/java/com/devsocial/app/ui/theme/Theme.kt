package com.devsocial.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    secondary = Color(0xFFB7C8E8),
    background = Color(0xFF10131A),
    surface = Color(0xFF191E28)
)
private val LightColors = lightColorScheme(
    primary = Color(0xFF245DB5),
    secondary = Color(0xFF526783),
    background = Color(0xFFF6F8FC),
    surface = Color(0xFFFFFFFF)
)

@Composable
fun DevSocialTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
