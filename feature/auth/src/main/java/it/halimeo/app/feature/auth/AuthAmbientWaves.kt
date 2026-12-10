package it.halimeo.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import it.halimeo.app.ui.backgrounds.haliMeoAnimatedAtmosphere

/**
 * Decorative ambient waves used by the authentication backdrop.
 * Kept separate from the form so visual tuning stays isolated.
 */
@Composable
internal fun AuthAmbientWaves(
    backgroundChoice: String,
    reduceAnimations: Boolean,
    dark: Boolean,
    accent: Color
) {
    Box(Modifier.fillMaxSize()) {
        // Layered, theme-aware ambient waves inspired by the concept artwork.
        val atmosphere = haliMeoAnimatedAtmosphere(backgroundChoice, reduceAnimations)
        val waveA = atmosphere?.primary ?: accent
        val waveB = atmosphere?.secondary ?: MaterialTheme.colorScheme.secondary
        val waveC = MaterialTheme.colorScheme.tertiary
        if (dark) {
        // Static aurora composition: overlapping colour fields, long flowing
        // ribbons and fine luminous edges create motion without animation.
        Box(
        Modifier.align(Alignment.TopStart)
        .offset(x = (-190).dp, y = 35.dp)
        .size(500.dp, 470.dp)
        .background(
        Brush.radialGradient(
        0f to waveB.copy(alpha = 0.96f),
        0.42f to waveA.copy(alpha = 0.70f),
        1f to Color.Transparent
        ),
        CircleShape
        )
        .blur(42.dp)
        )
        Box(
        Modifier.align(Alignment.TopEnd)
        .offset(x = 190.dp, y = 165.dp)
        .size(460.dp, 560.dp)
        .background(
        Brush.radialGradient(
        0f to waveA.copy(alpha = 0.82f),
        0.48f to waveC.copy(alpha = 0.58f),
        1f to Color.Transparent
        ),
        CircleShape
        )
        .blur(44.dp)
        )
        Box(
        Modifier.align(Alignment.Center)
        .offset(x = 18.dp, y = -8.dp)
        .size(700.dp, 245.dp)
        .graphicsLayer { rotationZ = -17f }
        .background(
        Brush.horizontalGradient(
        0f to Color.Transparent,
        0.18f to waveB.copy(alpha = 0.28f),
        0.42f to waveA.copy(alpha = 0.76f),
        0.72f to waveC.copy(alpha = 0.66f),
        1f to Color.Transparent
        ),
        RoundedCornerShape(50)
        )
        .blur(20.dp)
        )
        Box(
        Modifier.align(Alignment.Center)
        .offset(x = (-28).dp, y = 48.dp)
        .size(650.dp, 112.dp)
        .graphicsLayer { rotationZ = -17f }
        .background(
        Brush.horizontalGradient(
        0f to Color.Transparent,
        0.28f to waveC.copy(alpha = 0.30f),
        0.52f to waveB.copy(alpha = 0.82f),
        0.78f to waveA.copy(alpha = 0.52f),
        1f to Color.Transparent
        ),
        RoundedCornerShape(50)
        )
        .blur(12.dp)
        )
        Box(
        Modifier.align(Alignment.CenterStart)
        .offset(x = (-190).dp, y = 205.dp)
        .size(390.dp, 260.dp)
        .background(
        Brush.radialGradient(
        listOf(waveC.copy(alpha = 0.72f), waveB.copy(alpha = 0.44f), Color.Transparent)
        ),
        CircleShape
        )
        .blur(38.dp)
        )
        Box(
        Modifier.align(Alignment.BottomEnd)
        .offset(x = 185.dp, y = 110.dp)
        .size(490.dp, 420.dp)
        .background(
        Brush.radialGradient(
        listOf(waveB.copy(alpha = 0.82f), waveA.copy(alpha = 0.52f), Color.Transparent)
        ),
        CircleShape
        )
        .blur(42.dp)
        )
        Box(
        Modifier.align(Alignment.BottomStart)
        .offset(x = (-100).dp, y = 165.dp)
        .size(620.dp, 125.dp)
        .graphicsLayer { rotationZ = -12f }
        .background(
        Brush.horizontalGradient(
        listOf(Color.Transparent, waveA.copy(alpha = 0.42f), waveC.copy(alpha = 0.56f), waveB.copy(alpha = 0.18f), Color.Transparent)
        ),
        RoundedCornerShape(50)
        )
        .blur(12.dp)
        )
        Box(
        Modifier.align(Alignment.Center)
        .offset(x = 10.dp, y = 10.dp)
        .size(720.dp, 3.dp)
        .graphicsLayer { rotationZ = -17f }
        .background(
        Brush.horizontalGradient(
        listOf(Color.Transparent, waveB.copy(alpha = 0.10f), waveA.copy(alpha = 0.94f), waveC.copy(alpha = 0.76f), Color.Transparent)
        ),
        RoundedCornerShape(50)
        )
        .blur(3.dp)
        )
        Box(
        Modifier.align(Alignment.BottomStart)
        .offset(x = (-80).dp, y = 155.dp)
        .size(660.dp, 2.dp)
        .graphicsLayer { rotationZ = -12f }
        .background(
        Brush.horizontalGradient(
        listOf(Color.Transparent, waveA.copy(alpha = 0.82f), waveC.copy(alpha = 0.92f), waveB.copy(alpha = 0.40f), Color.Transparent)
        ),
        RoundedCornerShape(50)
        )
        .blur(2.dp)
        )
        
        } else {
        // Light theme keeps the same flowing composition, with softer opacity.
        Box(
        Modifier.align(Alignment.TopStart)
        .offset(x = (-160).dp, y = 70.dp)
        .size(390.dp)
        .background(
        Brush.radialGradient(listOf(waveB.copy(alpha = 0.30f), waveA.copy(alpha = 0.16f), Color.Transparent)),
        CircleShape
        )
        .blur(54.dp)
        )
        Box(
        Modifier.align(Alignment.TopEnd)
        .offset(x = 150.dp, y = 210.dp)
        .size(380.dp, 470.dp)
        .background(
        Brush.radialGradient(listOf(waveA.copy(alpha = 0.24f), waveC.copy(alpha = 0.15f), Color.Transparent)),
        CircleShape
        )
        .blur(56.dp)
        )
        Box(
        Modifier.align(Alignment.Center)
        .offset(y = 12.dp)
        .size(640.dp, 190.dp)
        .graphicsLayer { rotationZ = -15f }
        .background(
        Brush.horizontalGradient(listOf(Color.Transparent, waveB.copy(alpha = 0.12f), waveA.copy(alpha = 0.24f), waveC.copy(alpha = 0.18f), Color.Transparent)),
        RoundedCornerShape(50)
        )
        .blur(32.dp)
        )
        Box(
        Modifier.align(Alignment.BottomEnd)
        .offset(x = 140.dp, y = 100.dp)
        .size(430.dp)
        .background(
        Brush.radialGradient(listOf(waveC.copy(alpha = 0.24f), waveB.copy(alpha = 0.12f), Color.Transparent)),
        CircleShape
        )
        .blur(58.dp)
        )
        }
    }
}
