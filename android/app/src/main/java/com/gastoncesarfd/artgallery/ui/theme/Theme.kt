package com.gastoncesarfd.artgallery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorScheme = lightColorScheme(
    primary = Color(0xFF5B3A29),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFB5651D),
    background = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFBF5),
    surfaceVariant = Color(0xFFF4E3C1),
    onSurfaceVariant = Color(0xFF5E5245),
)

@Composable
fun ArtGalleryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, content = content)
}
