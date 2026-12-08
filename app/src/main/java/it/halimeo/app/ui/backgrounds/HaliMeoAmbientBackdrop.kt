package it.halimeo.app.ui.backgrounds

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import it.halimeo.app.decodeScaledBitmap

internal data class HaliMeoAtmosphere(
    val primary: Color,
    val secondary: Color,
    val top: Color,
    val bottom: Color
)

internal fun haliMeoAtmosphere(key: String): HaliMeoAtmosphere? = when (key) {
    "aurora" -> HaliMeoAtmosphere(Color(0xFF68A9FF), Color(0xFF9B83FF), Color(0xFF101C38), Color(0xFF090D19))
    "deep_ocean" -> HaliMeoAtmosphere(Color(0xFF35B8D0), Color(0xFF477FE8), Color(0xFF082A3A), Color(0xFF07111F))
    "sunset" -> HaliMeoAtmosphere(Color(0xFFFF9B72), Color(0xFFD66C9F), Color(0xFF321A2D), Color(0xFF100E1B))
    "forest" -> HaliMeoAtmosphere(Color(0xFF62C69A), Color(0xFF8CBF79), Color(0xFF102B26), Color(0xFF091512))
    "amethyst" -> HaliMeoAtmosphere(Color(0xFFB18CFF), Color(0xFF6D8DFF), Color(0xFF241B3F), Color(0xFF0D1020))
    "graphite" -> HaliMeoAtmosphere(Color(0xFF9AAFC4), Color(0xFF6C879B), Color(0xFF202B36), Color(0xFF090D13))
    "ruby" -> HaliMeoAtmosphere(Color(0xFFFF718A), Color(0xFFB94B77), Color(0xFF351426), Color(0xFF120A14))
    "citrus" -> HaliMeoAtmosphere(Color(0xFFE5D45C), Color(0xFF65B98A), Color(0xFF24351F), Color(0xFF10170F))
    "arctic" -> HaliMeoAtmosphere(Color(0xFF78D5F5), Color(0xFF8EA9FF), Color(0xFF172E48), Color(0xFF091522))
    "copper" -> HaliMeoAtmosphere(Color(0xFFFFB16B), Color(0xFFC87553), Color(0xFF3B241D), Color(0xFF160F0D))
    "lavender_mist" -> HaliMeoAtmosphere(Color(0xFFC6A5FF), Color(0xFF83A5EA), Color(0xFF302846), Color(0xFF13101F))
    "emerald" -> HaliMeoAtmosphere(Color(0xFF4BD6B0), Color(0xFF4E9F91), Color(0xFF12352F), Color(0xFF091713))
    else -> null
}

@Composable
internal fun haliMeoAnimatedAtmosphere(key: String, reduceAnimations: Boolean = false): HaliMeoAtmosphere? {
    // Immutable preset lookup is memoized per key to avoid recreating palette objects.
    val target = remember(key) { haliMeoAtmosphere(key) } ?: return null
    // Animate only the short transition between presets. Previously each
    // preset change triggered a near-full-interval animation on four colours;
    // that kept the entire Compose tree invalidating for 13–118 seconds.
    val transition = tween<Color>(
        durationMillis = if (reduceAnimations) 0 else 420,
        easing = LinearEasing
    )
    val primary by animateColorAsState(target.primary, transition, label = "themePrimary")
    val secondary by animateColorAsState(target.secondary, transition, label = "themeSecondary")
    val top by animateColorAsState(target.top, transition, label = "themeTop")
    val bottom by animateColorAsState(target.bottom, transition, label = "themeBottom")
    return HaliMeoAtmosphere(primary, secondary, top, bottom)
}


@Composable
internal fun HaliMeoAmbientBackdrop(
    modifier: Modifier = Modifier,
    backgroundChoice: String,
    backgroundUri: String?,
    photoBlur: Float,
    overlayStrength: Float,
    brightnessAdjustment: Float,
    ambientIntensity: Float,
    dark: Boolean,
    reduceAnimations: Boolean
) {
    val palette = MaterialTheme.colorScheme
    val context = LocalContext.current
    // Keep the backdrop static. A frame-by-frame animated layer underneath a live blur
    // continuously invalidates the captured surface and can look like navbar flicker.
    val driftX = 0f
    val driftY = 0f
    val accent = palette.primary
    val customBase = remember(accent, dark) {
        if (dark) Color(
            red = (accent.red * 0.12f).coerceAtMost(0.12f),
            green = (accent.green * 0.12f).coerceAtMost(0.12f),
            blue = (accent.blue * 0.12f).coerceAtMost(0.12f), alpha = 1f
        ) else Color(
            red = (0.965f - accent.red * 0.035f).coerceIn(0.91f, 0.98f),
            green = (0.955f - accent.green * 0.025f).coerceIn(0.91f, 0.98f),
            blue = (0.985f - accent.blue * 0.015f).coerceIn(0.93f, 0.99f), alpha = 1f
        )
    }
    val backgroundBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, backgroundUri, context) {
        value = backgroundUri?.let { decodeScaledBitmap(context, it, maxDimension = 1600) }
    }
    val bitmap = backgroundBitmap
    val backgroundImage = remember(bitmap) { bitmap?.asImageBitmap() }
    val glow = ambientIntensity.coerceIn(0f, 1f)
    val ambientShape = remember { RoundedCornerShape(50) }
    val topGlowBrush = remember(palette.primary, palette.secondary, glow) {
        Brush.radialGradient(
            0.0f to palette.primary.copy(alpha = 0.40f * glow),
            0.38f to palette.secondary.copy(alpha = 0.22f * glow),
            0.72f to palette.primary.copy(alpha = 0.07f * glow),
            1.0f to Color.Transparent
        )
    }
    val sideGlowBrush = remember(palette.tertiary, palette.primary, glow) {
        Brush.radialGradient(
            0.0f to palette.tertiary.copy(alpha = 0.27f * glow),
            0.46f to palette.primary.copy(alpha = 0.14f * glow),
            0.78f to palette.tertiary.copy(alpha = 0.045f * glow),
            1.0f to Color.Transparent
        )
    }
    val bottomGlowBrush = remember(palette.secondary, palette.primary, glow) {
        Brush.radialGradient(
            0.0f to palette.secondary.copy(alpha = 0.30f * glow),
            0.42f to palette.primary.copy(alpha = 0.16f * glow),
            0.78f to palette.secondary.copy(alpha = 0.045f * glow),
            1.0f to Color.Transparent
        )
    }
    val sweepGlowBrush = remember(palette.secondary, palette.primary, palette.tertiary, glow) {
        Brush.horizontalGradient(
            0f to Color.Transparent,
            0.22f to palette.secondary.copy(alpha = 0.035f * glow),
            0.48f to palette.primary.copy(alpha = 0.095f * glow),
            0.72f to palette.tertiary.copy(alpha = 0.055f * glow),
            1f to Color.Transparent
        )
    }
    Box(modifier = modifier.clipToBounds().background(customBase)) {
        if (backgroundImage != null && backgroundChoice == "photo") {
            val brightness = brightnessAdjustment.coerceIn(0f, 100f)
            val brightnessScale = if (brightness <= 50f) brightness / 50f else (100f - brightness) / 50f
            val brightnessOffset = if (brightness <= 50f) 0f else ((brightness - 50f) / 50f) * 250f
            val brightnessMatrix = remember(brightnessScale, brightnessOffset) {
                ColorMatrix(floatArrayOf(
                    brightnessScale, 0f, 0f, 0f, brightnessOffset,
                    0f, brightnessScale, 0f, 0f, brightnessOffset,
                    0f, 0f, brightnessScale, 0f, brightnessOffset,
                    0f, 0f, 0f, 1f, 0f
                ))
            }
            val brightnessFilter = remember(brightnessMatrix) {
                ColorFilter.colorMatrix(brightnessMatrix)
            }
            Image(
                bitmap = backgroundImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.12f; scaleY = 1.12f }.blur(photoBlur.dp),
                contentScale = ContentScale.Crop,
                colorFilter = brightnessFilter
            )
            val useDarkOverlay = brightness <= 50f
            val overlayColor = if (useDarkOverlay) Color.Black else Color.White
            val effectiveOverlay = if (dark) maxOf(overlayStrength, 0.68f) else maxOf(overlayStrength, 0.58f)
            Box(Modifier.fillMaxSize().background(overlayColor.copy(alpha = effectiveOverlay)))
        } else if (haliMeoAtmosphere(backgroundChoice) != null) {
            val atmosphere = haliMeoAnimatedAtmosphere(backgroundChoice, reduceAnimations)!!
            val atmosphereBrush = remember(atmosphere, dark) {
                val lightTop = atmosphere.primary.copy(alpha = 0.075f).compositeOver(Color(0xFFF7F3FC))
                val lightBottom = atmosphere.secondary.copy(alpha = 0.095f).compositeOver(Color(0xFFECE8F5))
                if (dark) Brush.verticalGradient(
                    0.0f to atmosphere.top,
                    0.52f to atmosphere.top.copy(red = (atmosphere.top.red * 0.72f + atmosphere.primary.red * 0.28f).coerceIn(0f, 1f), green = (atmosphere.top.green * 0.72f + atmosphere.primary.green * 0.28f).coerceIn(0f, 1f), blue = (atmosphere.top.blue * 0.72f + atmosphere.primary.blue * 0.28f).coerceIn(0f, 1f)),
                    1.0f to atmosphere.bottom
                ) else Brush.verticalGradient(listOf(lightTop, atmosphere.primary.copy(alpha = 0.045f).compositeOver(Color(0xFFF2EEF8)), lightBottom))
            }
            Box(Modifier.fillMaxSize().background(atmosphereBrush))
        } else if (backgroundChoice == "default") {
            val defaultBrush = remember(customBase, dark) {
                Brush.verticalGradient(
                    0.0f to customBase.copy(red = (customBase.red + 0.035f).coerceAtMost(1f), green = (customBase.green + 0.035f).coerceAtMost(1f), blue = (customBase.blue + 0.035f).coerceAtMost(1f)),
                    0.48f to customBase.copy(red = (customBase.red + 0.012f).coerceAtMost(1f), green = (customBase.green + 0.012f).coerceAtMost(1f), blue = (customBase.blue + 0.012f).coerceAtMost(1f)),
                    1.0f to if (dark) Color(0xFF05070C) else Color(0xFFECE8F5)
                )
            }
            Box(Modifier.fillMaxSize().background(defaultBrush))
        }
        // Stronger but still soft ambient bloom. The slider now has a clearly
        // perceptible full-range response instead of topping out at a faint tint.
        Box(
            Modifier.align(Alignment.TopCenter).offset(x = driftX.dp, y = (-140).dp + driftY.dp).size(520.dp)
                .background(topGlowBrush, ambientShape)
        )
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = (-195).dp - driftX.dp * 0.55f, y = 40.dp + driftY.dp).size(440.dp)
                .background(sideGlowBrush, ambientShape)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 180.dp - driftX.dp * 0.45f, y = 150.dp - driftY.dp).size(460.dp)
                .background(bottomGlowBrush, ambientShape)
        )
        Box(
            Modifier.align(Alignment.Center).offset(x = 18.dp, y = 12.dp).size(760.dp, 250.dp)
                .graphicsLayer { rotationZ = -16f }
                .background(sweepGlowBrush, ambientShape)
        )
    }
}

