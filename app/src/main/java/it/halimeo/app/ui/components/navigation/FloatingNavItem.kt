package it.halimeo.app.ui.components.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.halimeo.app.HaliMeoMotion
import it.halimeo.app.haliMeoPressScale

@Composable
internal fun FloatingNavItem(
    modifier: Modifier = Modifier,
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    reduceAnimations: Boolean,
    onClick: () -> Unit
) {
    val animatedIcon by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (reduceAnimations) tween(0) else tween(durationMillis = 90),
        label = "navItemIcon"
    )
    val itemScale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = if (reduceAnimationsState.value) tween(0) else HaliMeoMotion.listSpring(dampingRatio = 0.82f),
        label = "navItemScale"
    )
    val navInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.fillMaxHeight()
            .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
            .haliMeoPressScale(navInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.94f, label = "navItemPress")
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = navInteraction, indication = LocalIndication.current, role = androidx.compose.ui.semantics.Role.Tab, onClickLabel = label, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(25.dp), tint = animatedIcon)
    }
}
