package it.halimeo.app.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Theme-reactive login satin glass. The selected accent subtly colours the
 * translucent slate base, while the secondary tone adds depth without flooding it.
 */
@Composable
internal fun settingsGlassBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val secondary = scheme.secondary
    val top = accent.copy(alpha = 0.24f).compositeOver(Color(0xFF536681))
    val middle = secondary.copy(alpha = 0.16f).compositeOver(
        accent.copy(alpha = 0.18f).compositeOver(Color(0xFF344762))
    )
    val bottom = accent.copy(alpha = 0.12f).compositeOver(
        secondary.copy(alpha = 0.10f).compositeOver(Color(0xFF202F49))
    )
    return Brush.verticalGradient(listOf(top.copy(alpha = 0.34f), middle.copy(alpha = 0.48f), bottom.copy(alpha = 0.62f)))
}

@Composable
internal fun settingsGlassEdgeColor(): Color {
    val accent = MaterialTheme.colorScheme.primary
    return Color(0xFFB9C8E2).copy(alpha = 0.18f)
        .compositeOver(accent.copy(alpha = 0.16f))
}
