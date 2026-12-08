package it.halimeo.app.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.MaterialTheme
import it.halimeo.app.ui.backgrounds.haliMeoAnimatedAtmosphere

@Composable
internal fun haliMeoAuthBackdrop(backgroundChoice: String, reduceAnimations: Boolean, dark: Boolean): Brush {
    val colors = MaterialTheme.colorScheme
    val atmosphere = haliMeoAnimatedAtmosphere(backgroundChoice, reduceAnimations)
    val accent = atmosphere?.primary ?: colors.primary
    val secondary = atmosphere?.secondary ?: colors.secondary
    return if (dark) {
        val top = atmosphere?.top ?: Color(0xFF080D19)
        val bottom = atmosphere?.bottom ?: Color(0xFF080D17)
        Brush.linearGradient(
            0f to top,
            0.24f to accent.copy(alpha = 0.30f).compositeOver(top),
            0.52f to secondary.copy(alpha = 0.26f).compositeOver(top),
            0.76f to accent.copy(alpha = 0.22f).compositeOver(bottom),
            1f to bottom
        )
    } else {
        Brush.linearGradient(
            0f to accent.copy(alpha = 0.18f).compositeOver(Color(0xFFF0F2FA)),
            0.48f to secondary.copy(alpha = 0.16f).compositeOver(Color(0xFFE8ECF7)),
            1f to Color(0xFFF8F8FC)
        )
    }
}
