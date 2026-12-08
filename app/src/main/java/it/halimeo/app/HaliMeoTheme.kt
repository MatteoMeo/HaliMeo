package it.halimeo.app

import it.halimeo.app.core.settings.readBackgroundBrightness
import it.halimeo.app.ui.backgrounds.*
import androidx.activity.ComponentActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val Mint = Color(0xFF3E91FF)
internal val OneUiMotionEasing = CubicBezierEasing(0.22f, 0.25f, 0f, 1f)
@Composable internal fun isHaliMeoDark(): Boolean = when (appThemeModeState.value) { "light" -> false; "system" -> isSystemInDarkTheme(); else -> true }
@Composable
private fun haliMeoVisualTokens(): HaliMeoVisualTokens {
    val accent = MaterialTheme.colorScheme.primary
    val dark = isHaliMeoDark()
    val reduceEffects = reduceStaticEffectsState.value
    return remember(accent, dark, reduceEffects) {
        HaliMeoVisualTokens.create(accent = accent, dark = dark, reduceEffects = reduceEffects)
    }
}

@Composable
internal fun frostedEdgeColor(): Color = haliMeoVisualTokens().outline

@Composable
internal fun haliMeoTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
    unfocusedBorderColor = haliMeoVisualTokens().outline.copy(alpha = 0.72f),
    focusedContainerColor = frostedSurfaceStrongColor(),
    unfocusedContainerColor = frostedSurfaceColor(),
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
internal fun haliMeoPopupSurfaceColor(): Color = haliMeoVisualTokens().elevatedSurface

@Composable
internal fun frostedSurfaceColor(): Color = haliMeoVisualTokens().surface

@Composable
internal fun frostedSurfaceStrongColor(): Color = haliMeoVisualTokens().strongSurface
internal val customBackgroundColorState = mutableStateOf("aurora")
internal val customBackgroundUriState = mutableStateOf<String?>(null)
internal val backgroundBlurState = mutableFloatStateOf(0f)
internal val backgroundOverlayState = mutableFloatStateOf(0.48f)
internal val ambientLightState = mutableFloatStateOf(0.78f)
internal val backgroundBrightnessState = mutableFloatStateOf(50f)
internal val lastSyncAtState = mutableLongStateOf(0L)
internal val profilePhotoRefreshState = mutableIntStateOf(0)
internal val reduceAnimationsState = mutableStateOf(false)
internal val reduceStaticEffectsState = mutableStateOf(false)
private val appThemeModeState = mutableStateOf("dark")



@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun HaliMeoTheme(content: @Composable () -> Unit) {
    val darkTheme = true
    val context = LocalContext.current
    SideEffect {
        (context as? ComponentActivity)?.window?.let { window ->
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightNavigationBars = !darkTheme
                isAppearanceLightStatusBars = !darkTheme
            }
        }
    }
    LaunchedEffect(context) {
        val prefs = context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
        // One consistent dark appearance and a manually selected, static atmosphere.
        // Retire the legacy rotating-theme preference on upgrade.
        appThemeModeState.value = "dark"
        val savedBackground = (prefs.getString("background_color", "aurora") ?: "aurora")
            .takeUnless { it == "photo" } ?: "aurora"
        customBackgroundColorState.value = savedBackground
        customBackgroundUriState.value = null
        prefs.edit()
            .putString("app_theme_mode", "dark")
            .putBoolean("dynamic_theme_enabled", false)
            .remove("dynamic_theme_interval_seconds")
            .apply()
        backgroundBlurState.value = prefs.getFloat("background_blur", 0f)
        backgroundOverlayState.value = prefs.getFloat("background_overlay", 0.48f)
        ambientLightState.floatValue = prefs.getFloat("ambient_light_intensity", 0.78f).coerceIn(0.2f, 1f)
        backgroundBrightnessState.value = readBackgroundBrightness(prefs)
        val appReduceMotion = prefs.getBoolean("reduce_animations", false)
        val systemReduceMotion = runCatching {
            android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
        reduceAnimationsState.value = appReduceMotion || systemReduceMotion
        reduceStaticEffectsState.value = prefs.getBoolean("reduce_static_effects", false)
        val preferredHz = prefs.getInt("preferred_refresh_rate", 0).coerceIn(0, 120)
        (context as? ComponentActivity)?.window?.let { window ->
            window.attributes = window.attributes.apply { preferredRefreshRate = preferredHz.toFloat() }
        }
    }
    val staticFontWidth = 100f
    val staticFontRoundness = 28f
    // Keep the same hand-tuned palette in both modes: only luminance and surface
    // hierarchy change, while the user's selected accent remains untouched.
    val scheme = remember(darkTheme) { if (darkTheme) {
        darkColorScheme(
            primary = Mint, onPrimary = Color(0xFF102A3A), secondary = Color(0xFF61D9E8), onSecondary = Color(0xFF06272D),
            background = Color(0xFF090B12), onBackground = Color(0xFFF5F3FA),
            surface = Color(0xFF171522), onSurface = Color(0xFFF5F3FA),
            surfaceVariant = Color(0xFF252236), onSurfaceVariant = Color(0xFFD0CCDE),
            outline = Color(0xFF625B78), surfaceTint = Mint
        )
    } else {
        lightColorScheme(
            primary = Mint, onPrimary = Color.White, secondary = Color(0xFF5267B8), onSecondary = Color.White,
            background = Color(0xFFF5F2FA), onBackground = Color(0xFF252235),
            surface = Color(0xFFFFFCFF), onSurface = Color(0xFF252235),
            surfaceVariant = Color(0xFFECE7F4), onSurfaceVariant = Color(0xFF625D70),
            outline = Color(0xFFB9B1C8), surfaceTint = Mint
        )
    } }
    val atmosphere = haliMeoAnimatedAtmosphere(customBackgroundColorState.value, reduceAnimationsState.value)
    val backgroundAccent = atmosphere?.primary ?: backgroundAccentFor(customBackgroundColorState.value, scheme.primary)
    val adaptiveScheme = remember(scheme, backgroundAccent, atmosphere?.secondary) {
        scheme.copy(
            primary = backgroundAccent,
            secondary = atmosphere?.secondary ?: backgroundAccent.copy(alpha = 0.88f),
            tertiary = atmosphere?.secondary ?: scheme.tertiary
        )
    }
    // Material 3 Expressive supplies the expressive motion system and updated component defaults.
    MaterialExpressiveTheme(
            colorScheme = adaptiveScheme,
            typography = rememberHaliMeoTypography(staticFontWidth, staticFontRoundness),
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes(
                // More compact, precise One UI-inspired controls instead of oversized expressive pills.
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(14.dp),
                large = RoundedCornerShape(20.dp)
            ),
            content = content
        )
}
