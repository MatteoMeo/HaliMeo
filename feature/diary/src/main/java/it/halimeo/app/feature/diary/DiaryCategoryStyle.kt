package it.halimeo.app.feature.diary

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
internal fun diaryCategoryAccent(category: String, memorySeed: String = category, dark: Boolean): Color {
    // Stable per-memory palette: visually varied, but never changes during recomposition.
    val memoryPalette = if (dark) listOf(
        Color(0xFF83C9FF), Color(0xFFFF9FBD), Color(0xFFFFC878),
        Color(0xFFB9A5FF), Color(0xFF8DE0C1), Color(0xFF7FE1E8),
        Color(0xFFFFA98F), Color(0xFFD5A6FF), Color(0xFFA9D77D),
        Color(0xFFCE93D8), Color(0xFF80CBC4), Color(0xFFDCE775),
        Color(0xFFFFD54F), Color(0xFF90CAF9), Color(0xFFFFAB91),
        Color(0xFFF48FB1), Color(0xFFB0BEC5), Color(0xFF80DEEA),
        Color(0xFFC5E1A5), Color(0xFFB39DDB), Color(0xFFFFCC80)
    ) else listOf(
        Color(0xFF175E91), Color(0xFF9C3155), Color(0xFF855000),
        Color(0xFF5D42A3), Color(0xFF17694F), Color(0xFF126B73),
        Color(0xFF9A4933), Color(0xFF7545A0), Color(0xFF4B6F24),
        Color(0xFF7B3F8C), Color(0xFF087F75), Color(0xFF617D16),
        Color(0xFF8A6500), Color(0xFF315A9B), Color(0xFFB85D35),
        Color(0xFFAD456B), Color(0xFF546E7A), Color(0xFF007C91),
        Color(0xFF527A32), Color(0xFF6650A4), Color(0xFF9A5A00)
    )
    return memoryPalette[(memorySeed.hashCode() and Int.MAX_VALUE) % memoryPalette.size]
}

internal fun diaryCategoryIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    val normalized = category.trim().lowercase()
    return when {
        listOf("viagg", "vacanz", "gita", "monaco", "avventura").any(normalized::contains) -> Icons.Default.FlightTakeoff
        listOf("compleanno", "anniversario", "festa", "regalo").any(normalized::contains) -> Icons.Default.Celebration
        listOf("cena", "ristorante", "cibo", "pranzo", "aperitivo").any(normalized::contains) -> Icons.Default.Restaurant
        listOf("foto", "fotografia", "immagine").any(normalized::contains) -> Icons.Default.PhotoCamera
        else -> Icons.Default.AutoAwesome
    }
}
