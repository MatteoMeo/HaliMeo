package it.halimeo.app.feature.trips

import androidx.compose.foundation.verticalScroll

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import it.halimeo.app.haliMeoPressScale

@Composable
internal fun TripsScreen(
    onOpenMonaco: () -> Unit,
    reduceAnimations: Boolean,
    glassSurfaceColor: Color,
    glassEdgeColor: Color,
    motionEasing: androidx.compose.animation.core.Easing
) {
    val tripsHaze = rememberHazeState()
    val tripsGlassTint = glassSurfaceColor
    val tripsGlassStyleBackground = MaterialTheme.colorScheme.surface
    val tripsGlassStyle = remember(tripsGlassTint) {
        HazeBlurStyle {
            backgroundColor(tripsGlassStyleBackground.copy(alpha = 0.42f))
            colorEffects(listOf(HazeColorEffect.tint(tripsGlassTint.copy(alpha = 0.15f))))
            fallbackColorEffect(HazeColorEffect.tint(tripsGlassTint.copy(alpha = 0.28f)))
        }
    }
    val tripsScrollState = rememberScrollState()
    val tripsHeaderCollapsed by remember { derivedStateOf { tripsScrollState.value > 48 } }
    val tripsTitleScale by animateFloatAsState(
        targetValue = if (tripsHeaderCollapsed) 0.76f else 1f,
        animationSpec = if (reduceAnimations) tween(0) else tween(90, easing = motionEasing),
        label = "tripsTitleScale"
    )
    Column(
        Modifier.fillMaxSize().background(Color.Transparent).hazeSource(tripsHaze).verticalScroll(tripsScrollState).padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "I vostri viaggi",
            modifier = Modifier.graphicsLayer {
                scaleX = tripsTitleScale
                scaleY = tripsTitleScale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 33.sp, letterSpacing = (-0.9).sp),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            "Apri un viaggio per entrare nella sua pagina dedicata.",
            modifier = Modifier.height(if (tripsHeaderCollapsed) 0.dp else 24.dp).graphicsLayer { alpha = if (tripsHeaderCollapsed) 0f else 1f },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        val tripInteraction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(tripInteraction, reduceMotion = reduceAnimations, pressedScale = 0.975f, label = "tripCardPress")
                .hazeBlur(HazeInput.Sources(tripsHaze), tripsGlassStyle)
                .clip(RoundedCornerShape(30.dp))
                .clickable(interactionSource = tripInteraction, indication = LocalIndication.current, onClick = onOpenMonaco),
            shape = RoundedCornerShape(30.dp),
            color = glassSurfaceColor,
            border = androidx.compose.foundation.BorderStroke(1.dp, glassEdgeColor),
            tonalElevation = 0.dp
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), MaterialTheme.colorScheme.primary.copy(alpha = 0.20f), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.76f)))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(36.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Monaco di Baviera", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Il vostro prossimo capitolo", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Apri viaggio", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
