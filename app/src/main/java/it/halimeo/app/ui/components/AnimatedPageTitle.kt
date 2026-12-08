package it.halimeo.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun AnimatedPageTitle(
    title: String,
    style: androidx.compose.ui.text.TextStyle,
    reduceAnimations: Boolean
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered || reduceAnimations) 1f else 0.94f,
        animationSpec = if (reduceAnimations) tween(0) else spring(dampingRatio = 0.88f, stiffness = 420f),
        label = "pageTitleEntrance"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered || reduceAnimations) 1f else 0.55f,
        animationSpec = if (reduceAnimations) tween(0) else tween(90),
        label = "pageTitleAlpha"
    )
    Text(
        title,
        modifier = Modifier.graphicsLayer {
            scaleX = progress
            scaleY = progress
            this.alpha = alpha
            translationY = (1f - progress) * 12.dp.toPx()
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
        },
        color = MaterialTheme.colorScheme.onSurface,
        style = style,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    )
}
