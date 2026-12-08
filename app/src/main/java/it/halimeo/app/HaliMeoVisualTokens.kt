package it.halimeo.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Shared color roles for HaliMeo's Intelligent Glass surfaces.
 *
 * Keep the midnight base neutral: the selected accent is a light source and a
 * state color, not a tint that floods every surface.
 */
internal data class HaliMeoVisualTokens(
    val background: Color,
    val surface: Color,
    val strongSurface: Color,
    val elevatedSurface: Color,
    val outline: Color,
    val ambientAccent: Color,
    val ambientSecondary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color
) {
    companion object {
        fun create(
            accent: Color,
            dark: Boolean,
            reduceEffects: Boolean
        ): HaliMeoVisualTokens {
            if (!dark) {
                val base = Color(0xFFF4F3F9)
                val surfaceAlpha = if (reduceEffects) 0.045f else 0.075f
                return HaliMeoVisualTokens(
                    background = base,
                    surface = accent.copy(alpha = surfaceAlpha).compositeOver(Color(0xF7FFFFFF)),
                    strongSurface = accent.copy(alpha = if (reduceEffects) 0.07f else 0.11f).compositeOver(Color(0xFCFFFFFF)),
                    elevatedSurface = Color(0xFFFFFFFF),
                    outline = accent.copy(alpha = if (reduceEffects) 0.12f else 0.18f),
                    ambientAccent = accent.copy(alpha = if (reduceEffects) 0.10f else 0.16f),
                    ambientSecondary = accent.copy(alpha = if (reduceEffects) 0.045f else 0.075f),
                    onSurface = Color(0xFF252335),
                    onSurfaceVariant = Color(0xFF696579)
                )
            }

            val base = Color(0xFF090C12)
            // Glass is a material, not a theme-colored panel. Keep its body neutral
            // so violet/cyan/green accents remain readable as edge light and states.
            return HaliMeoVisualTokens(
                background = base,
                surface = if (reduceEffects) Color(0xA9161C27) else Color(0xB81A202B),
                strongSurface = if (reduceEffects) Color(0xC5161D2A) else Color(0xD91B2433),
                elevatedSurface = Color(0xF21A1D2C),
                outline = Color(0xFFB6C5D9).copy(alpha = if (reduceEffects) 0.16f else 0.27f),
                ambientAccent = accent.copy(alpha = if (reduceEffects) 0.20f else 0.42f),
                ambientSecondary = accent.copy(alpha = if (reduceEffects) 0.08f else 0.18f),
                onSurface = Color(0xFFF4F3FA),
                onSurfaceVariant = Color(0xFFC5C2D2)
            )
        }
    }
}
/** Resolves a named backdrop accent without coupling the theme to its UI state. */
internal fun backgroundAccentFor(name: String, fallback: Color): Color = when (name) {
    "blue" -> Color(0xFF3E91FF)
    "lavender" -> Color(0xFF8878FF)
    "mint" -> Color(0xFF2F9DAB)
    "rose" -> Color(0xFFD66A9B)
    "amber" -> Color(0xFFFFB547)
    "coral" -> Color(0xFFFF786B)
    "red" -> Color(0xFFFF525F)
    "orange" -> Color(0xFFFF8A35)
    "yellow" -> Color(0xFFE3C84B)
    "green" -> Color(0xFF58C98D)
    "teal" -> Color(0xFF31C7B3)
    "cyan" -> Color(0xFF45C8E8)
    "indigo" -> Color(0xFF6575F5)
    "violet" -> Color(0xFFB17CFF)
    "magenta" -> Color(0xFFE56CCB)
    "plum" -> Color(0xFF9B59B6)
    "turquoise" -> Color(0xFF20B8AA)
    "lime" -> Color(0xFF9ACD32)
    "gold" -> Color(0xFFD4A017)
    "navy" -> Color(0xFF315A9B)
    "sky" -> Color(0xFF62B6E8)
    "peach" -> Color(0xFFFFB38A)
    "fuchsia" -> Color(0xFFE84393)
    "slate" -> Color(0xFF78909C)
    else -> fallback
}
