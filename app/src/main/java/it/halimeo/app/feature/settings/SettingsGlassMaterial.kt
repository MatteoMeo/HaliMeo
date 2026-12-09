package it.halimeo.app.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Login-style satin glass whose actual body hue follows the selected theme.
 * The accent is mixed into a neutral charcoal base at every depth stop, so a
 * violet theme produces violet glass, green produces green glass, etc.
 */
@Composable
internal fun settingsGlassBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val secondary = scheme.secondary
    val topBase = Color(0xFF28242F)
    val middleBase = Color(0xFF1E1B25)
    val bottomBase = Color(0xFF15131B)

    val top = secondary.copy(alpha = 0.10f).compositeOver(
        accent.copy(alpha = 0.36f).compositeOver(topBase)
    )
    val middle = secondary.copy(alpha = 0.12f).compositeOver(
        accent.copy(alpha = 0.30f).compositeOver(middleBase)
    )
    val bottom = secondary.copy(alpha = 0.08f).compositeOver(
        accent.copy(alpha = 0.24f).compositeOver(bottomBase)
    )
    return Brush.verticalGradient(
        listOf(top.copy(alpha = 0.34f), middle.copy(alpha = 0.48f), bottom.copy(alpha = 0.62f))
    )
}

@Composable
internal fun settingsGlassEdgeColor(): Color {
    val accent = MaterialTheme.colorScheme.primary
    return Color(0xFFE0DCE8).copy(alpha = 0.14f)
        .compositeOver(accent.copy(alpha = 0.28f))
}
