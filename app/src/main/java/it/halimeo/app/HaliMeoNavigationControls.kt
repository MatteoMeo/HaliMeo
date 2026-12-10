package it.halimeo.app

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import it.halimeo.app.ui.components.navigation.FloatingNavItem
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Primary navigation controls. Kept separate from the route host so tab-dock
 * gestures and responsive rail behavior can evolve without touching screen routing.
 * Visual modifiers and animation specs intentionally match the original shell.
 */
@Composable
internal fun BoxScope.HaliMeoNavigationControls(
    useNavigationRail: Boolean,
    currentRoute: String?,
    primaryTab: Int,
    pagerState: PagerState,
    navigationHaze: HazeState,
    navigationGlassStyle: HazeBlurStyle,
    reduceAnimations: Boolean,
    navigationFeedbackView: View,
    onSelectPrimaryTab: (Int) -> Unit,
    onCreateMemory: () -> Unit
) {
    val navigationScope = rememberCoroutineScope()
    if (useNavigationRail) {
        NavigationRail(
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp, top = 72.dp, bottom = 20.dp)
                .width(76.dp).clip(RoundedCornerShape(30.dp))
                .hazeBlur(
                    input = HazeInput.Backdrop(navigationHaze),
                    style = navigationGlassStyle,
                    performanceMode = HazePerformanceMode.Performance,
                    expandLayerBounds = false
                ),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            NavigationRailItem(
                selected = primaryTab == 0,
                onClick = { onSelectPrimaryTab(0) },
                icon = { Icon(Icons.Default.Book, contentDescription = null) },
                label = { Text("Diario") },
                alwaysShowLabel = false
            )
            NavigationRailItem(
                selected = primaryTab == 1,
                onClick = { onSelectPrimaryTab(1) },
                icon = { Icon(Icons.Default.FlightTakeoff, contentDescription = null) },
                label = { Text("Viaggi") },
                alwaysShowLabel = false
            )
            NavigationRailItem(
                selected = primaryTab == 2,
                onClick = { onSelectPrimaryTab(2) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                label = { Text("Impostazioni") },
                alwaysShowLabel = false
            )
        }
        if (primaryTab == 0 && currentRoute == "main") {
            Surface(
                onClick = { onCreateMemory() },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 24.dp)
                    .size(56.dp).clip(CircleShape),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 8.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Nuovo ricordo", modifier = Modifier.size(26.dp))
                }
            }
        }
    }
    if (!useNavigationRail && currentRoute != "edit" && currentRoute != "tripMonaco" && currentRoute != "memory/{entryId}") {
        Row(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(50))
                    .hazeBlur(
                        input = HazeInput.Backdrop(navigationHaze),
                        style = navigationGlassStyle,
                        performanceMode = HazePerformanceMode.Performance,
                        expandLayerBounds = false
                    ),
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                tonalElevation = 0.dp
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 3.dp)
                ) {
                    val tabWidth = (maxWidth - 6.dp) / 3
                    val navigationSlotWidthPx = with(LocalDensity.current) { (tabWidth + 3.dp).toPx().coerceAtLeast(1f) }
                    var isNavigationDragging by remember { mutableStateOf(false) }
                    var isNavigationSettling by remember { mutableStateOf(false) }
                    var navigationPillPosition by remember { mutableFloatStateOf(pagerState.currentPage.toFloat()) }
                    val navigationPillAnimatable = remember(pagerState) {
                        androidx.compose.animation.core.Animatable(pagerState.currentPage.toFloat())
                    }
                    Box(
                        Modifier.fillMaxSize()
                            .pointerInput(pagerState, navigationSlotWidthPx) {
                                detectDragGestures(
                                    onDragStart = {
                                        navigationPillPosition = if (isNavigationSettling) {
                                            navigationPillAnimatable.value
                                        } else {
                                            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
                                        }
                                        isNavigationDragging = true
                                        isNavigationSettling = false
                                        navigationScope.launch { navigationPillAnimatable.stop() }
                                    },
                                    onDragEnd = {
                                        val releasedAt = navigationPillPosition
                                        val destination = releasedAt.roundToInt().coerceIn(0, 2)
                                        if (reduceAnimations) {
                                            isNavigationDragging = false
                                            isNavigationSettling = false
                                            navigationScope.launch { pagerState.scrollToPage(destination) }
                                        } else {
                                            isNavigationSettling = true
                                            navigationScope.launch {
                                                navigationPillAnimatable.snapTo(releasedAt)
                                                isNavigationDragging = false
                                                kotlinx.coroutines.coroutineScope {
                                                    launch {
                                                        navigationPillAnimatable.animateTo(
                                                            destination.toFloat(),
                                                            animationSpec = HaliMeoMotion.navigationPillSpring
                                                        )
                                                    }
                                                    launch {
                                                        pagerState.animateScrollToPage(
                                                            destination,
                                                            animationSpec = HaliMeoMotion.pageSpring
                                                        )
                                                    }
                                                }
                                                isNavigationSettling = false
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        val releasedAt = navigationPillPosition
                                        val destination = pagerState.currentPage
                                        if (reduceAnimations) {
                                            isNavigationDragging = false
                                            navigationScope.launch { pagerState.scrollToPage(destination) }
                                        } else {
                                            isNavigationSettling = true
                                            navigationScope.launch {
                                                navigationPillAnimatable.snapTo(releasedAt)
                                                isNavigationDragging = false
                                                navigationPillAnimatable.animateTo(
                                                    destination.toFloat(),
                                                    animationSpec = HaliMeoMotion.navigationPillSpring
                                                )
                                                isNavigationSettling = false
                                            }
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        navigationPillPosition = (
                                            navigationPillPosition + dragAmount.x / navigationSlotWidthPx
                                        ).coerceIn(0f, 2f)
                                    }
                                )
                            }
                    ) {
                        Box(
                            Modifier.graphicsLayer {
                                val pagePosition = when {
                                    isNavigationDragging -> navigationPillPosition
                                    isNavigationSettling -> navigationPillAnimatable.value
                                    reduceAnimations -> pagerState.currentPage.toFloat()
                                    else -> (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
                                }
                                translationX = (tabWidth + 3.dp).toPx() * pagePosition
                            }
                                .width(tabWidth)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.18f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), RoundedCornerShape(50))
                        )
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 0, "Diario", Icons.Default.Book, reduceAnimations) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectPrimaryTab(0)
                            }
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 1, "Viaggi", Icons.Default.FlightTakeoff, reduceAnimations) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectPrimaryTab(1)
                            }
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 2, "Impostazioni", Icons.Default.Settings, reduceAnimations) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectPrimaryTab(2)
                            }
                        }
                    }
                }
            }

            // Standalone action: separate hit target, separate surface, fixed size.
            // It sits beside (never over) the navigation dock.
            if (primaryTab == 0 && currentRoute == "main") {
                val createFabInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onCreateMemory()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .haliMeoPressScale(
                            createFabInteraction,
                            reduceMotion = reduceAnimations,
                            pressedScale = 0.92f,
                            label = "diaryCreateAction"
                        ),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f)
                    ),
                    shadowElevation = 8.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Nuovo ricordo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
