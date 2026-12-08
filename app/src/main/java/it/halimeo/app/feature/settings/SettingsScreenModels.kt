package it.halimeo.app.feature.settings

internal data class SettingsScreenState(
    val backgroundColor: androidx.compose.runtime.MutableState<String>,
    val backgroundUri: androidx.compose.runtime.MutableState<String?>,
    val backgroundBlur: androidx.compose.runtime.MutableState<Float>,
    val backgroundOverlay: androidx.compose.runtime.MutableState<Float>,
    val backgroundBrightness: androidx.compose.runtime.MutableState<Float>,
    val ambientLight: androidx.compose.runtime.MutableFloatState,
    val reduceAnimations: androidx.compose.runtime.MutableState<Boolean>,
    val reduceStaticEffects: androidx.compose.runtime.MutableState<Boolean>,
    val lastSyncAt: androidx.compose.runtime.MutableState<Long>,
    val profilePhotoRefresh: androidx.compose.runtime.MutableState<Int>
)

internal data class SettingsScreenVisuals(
    val dark: Boolean,
    val motionEasing: androidx.compose.animation.core.Easing,
    val edgeColor: androidx.compose.ui.graphics.Color,
    val surfaceColor: androidx.compose.ui.graphics.Color,
    val strongSurfaceColor: androidx.compose.ui.graphics.Color,
    val popupSurfaceColor: androidx.compose.ui.graphics.Color,
    val textFieldColors: androidx.compose.material3.TextFieldColors
)
