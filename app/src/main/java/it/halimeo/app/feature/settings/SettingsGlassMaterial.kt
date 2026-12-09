package it.halimeo.app.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import it.halimeo.app.frostedSurfaceColor
import it.halimeo.app.frostedEdgeColor

/** Theme-aware neutral satin glass: the page backdrop supplies its perceived colour. */
@Composable
internal fun settingsGlassBrush(): Brush {
    val surface = frostedSurfaceColor()
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f)
    return Brush.verticalGradient(
        colors = listOf(
            highlight,
            surface,
            surface.copy(alpha = (surface.alpha * 0.94f).coerceIn(0f, 1f))
        )
    )
}
