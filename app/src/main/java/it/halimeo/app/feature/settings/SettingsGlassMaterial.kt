package it.halimeo.app.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import it.halimeo.app.frostedSurfaceColor

/** The same blue-slate satin tint used by the login card; the live backdrop supplies the colour beneath it. */
@Composable
internal fun settingsGlassBrush(): Brush {
    val surface = frostedSurfaceColor()
    return Brush.verticalGradient(
        colors = listOf(
            Color(0xFF536681).copy(alpha = 0.34f),
            Color(0xFF344762).copy(alpha = 0.48f),
            Color(0xFF202F49).copy(alpha = 0.62f)
        )
    )
}
