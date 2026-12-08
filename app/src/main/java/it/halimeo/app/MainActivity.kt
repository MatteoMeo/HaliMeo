package it.halimeo.app

import it.halimeo.app.feature.auth.requestGoogleCredential


import it.halimeo.app.feature.auth.InviteActivationScreen

import it.halimeo.app.feature.trips.MissionScreen

import it.halimeo.app.feature.trips.TripsScreen

import it.halimeo.app.feature.settings.SettingsSyncSummary
import it.halimeo.app.feature.settings.SettingsRouteHeader
import it.halimeo.app.feature.settings.SettingsSyncActions

import it.halimeo.app.core.platform.applyLauncherIcon
import it.halimeo.app.core.settings.readBackgroundBrightness

import it.halimeo.app.ui.components.navigation.FloatingNavItem

import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*

import it.halimeo.app.ui.components.SettingsCategoryIcon
import it.halimeo.app.ui.backgrounds.*

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.os.Build
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.styropyr0.prismal.drawPrismalGlass
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import com.styropyr0.prismal.prismalGlassEffects
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.hazeBlur
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import androidx.lifecycle.lifecycleScope
import androidx.metrics.performance.JankStats
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import it.halimeo.app.sync.SyncScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val Mint = Color(0xFF3E91FF)
private val OneUiMotionEasing = CubicBezierEasing(0.22f, 0.25f, 0f, 1f)
@Composable private fun isHaliMeoDark(): Boolean = when (appThemeModeState.value) { "light" -> false; "system" -> isSystemInDarkTheme(); else -> true }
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
private fun frostedEdgeColor(): Color = haliMeoVisualTokens().outline

@Composable
private fun haliMeoTextFieldColors() = OutlinedTextFieldDefaults.colors(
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
private fun haliMeoPopupSurfaceColor(): Color = haliMeoVisualTokens().elevatedSurface

@Composable
private fun frostedSurfaceColor(): Color = haliMeoVisualTokens().surface

@Composable
private fun frostedSurfaceStrongColor(): Color = haliMeoVisualTokens().strongSurface
private val customBackgroundColorState = mutableStateOf("aurora")
private val customBackgroundUriState = mutableStateOf<String?>(null)
private val backgroundBlurState = mutableStateOf(0f)
private val backgroundOverlayState = mutableStateOf(0.48f)
private val ambientLightState = mutableFloatStateOf(0.78f)
private val backgroundBrightnessState = mutableStateOf(50f)
private val lastSyncAtState = mutableStateOf(0L)
private val profilePhotoRefreshState = mutableStateOf(0)
private val reduceAnimationsState = mutableStateOf(false)
private val reduceStaticEffectsState = mutableStateOf(false)
private val appThemeModeState = mutableStateOf("dark")



@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun HaliMeoTheme(content: @Composable () -> Unit) {
    val darkTheme = true
    val context = LocalContext.current
    SideEffect {
        (context as? ComponentActivity)?.window?.let { window ->
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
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
class MainActivity:ComponentActivity() {
    private val facebookCallbackManager = CallbackManager.Factory.create()

    fun startFacebookLogin(onToken: (String) -> Unit, onFacebookCancel: () -> Unit, onFacebookError: (String) -> Unit) {
        LoginManager.getInstance().registerCallback(facebookCallbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onToken(result.accessToken.token)
            }
            override fun onCancel() {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onFacebookCancel()
            }
            override fun onError(error: FacebookException) {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onFacebookError(error.localizedMessage ?: "Accesso Facebook non riuscito.")
            }
        })
        LoginManager.getInstance().logInWithReadPermissions(this, listOf("email", "public_profile"))
    }

    @Deprecated("Facebook SDK result forwarding")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        facebookCallbackManager.onActivityResult(requestCode, resultCode, data)
    }

    private var frameStats: JankStats? = null
    private var lastForegroundUpdateCheckAt: Long = 0L

    override fun onStart() {
        super.onStart()
        val now = System.currentTimeMillis()
        // Check on each meaningful app opening/resume, but avoid repeating the request
        // when Android briefly backgrounds the activity for a permission/installer dialog.
        if (now - lastForegroundUpdateCheckAt >= 5 * 60 * 1000L) {
            lastForegroundUpdateCheckAt = now
            lifecycleScope.launch { checkForUpdatesOnLaunch(applicationContext) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            trimScaledBitmapCache()
        }
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 17 can use Haze's native same-window backdrop path.
        // Enable it before Compose attaches any hazeBlur nodes; older Android
        // versions automatically retain the source-backed fallback.
        HazeFeatureFlags.isPlatformBackdropEnabled = true
        ApiClient.initialize(applicationContext)
        // Reclaim only APKs from updater releases already installed; do not wipe
        // the app cache on every launch or disturb a pending newer download.
        cleanupInstalledUpdateApks(applicationContext)
        SyncScheduler.schedule(this)
        UpdateCheckScheduler.schedule(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        // Leave refresh-rate selection to Android by default. Samsung can then
        // switch dynamically between 120/96/90/60Hz based on content and power.
        lastSyncAtState.value = getSharedPreferences("halimeo_preferences", MODE_PRIVATE).getLong("last_sync_at", 0L)
        setContent { HaliMeoTheme { HaliMeoRoot() } }
        // Ask for notification permission once on first launch, before login.
        // Update discovery and notification actions do not depend on an account session.
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val prefs = getSharedPreferences("halimeo_preferences", MODE_PRIVATE)
            if (!prefs.getBoolean("update_notifications_permission_requested", false)) {
                prefs.edit().putBoolean("update_notifications_permission_requested", true).apply()
                window.decorView.post {
                    if (!isFinishing && !isDestroyed) {
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7302)
                    }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            // Wait until Android has created the window decor before attaching JankStats.
            // Keep diagnostics best-effort: they must never prevent the app from launching.
            window.decorView.post {
                if (!isFinishing && !isDestroyed && frameStats == null) {
                    frameStats = runCatching {
                        JankStats.createAndTrack(window) { frame ->
                            if (frame.isJank) {
                                android.util.Log.d(
                                    "HaliMeoFrames",
                                    "Janky frame: ${frame.frameDurationUiNanos / 1_000_000} ms"
                                )
                            }
                        }
                    }.onFailure { error ->
                        android.util.Log.w("HaliMeoFrames", "Unable to start frame diagnostics", error)
                    }.getOrNull()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7302 && grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            lifecycleScope.launch { checkForUpdatesOnLaunch(applicationContext) }
        }
    }

    override fun onDestroy() {
        frameStats?.isTrackingEnabled = false
        frameStats = null
        super.onDestroy()
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable private fun HaliMeoRoot() {
    val ctx= LocalContext.current; val activity=ctx as ComponentActivity
    val session=remember{SessionStore(ctx)}; val repo=remember{DiaryRepository(ctx)}
    var signed by remember{mutableStateOf<Boolean?>(null)}; var displayName by remember{mutableStateOf("")}
    var pendingActivation by remember { mutableStateOf(false) }
    var currentUserId by remember { mutableStateOf("") }
    var focusUpdater by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val token = session.token()
        signed = !token.isNullOrBlank()
        displayName = session.name()
        currentUserId = session.userId()
        pendingActivation = !token.isNullOrBlank() && !session.activated()
    }
    if(signed==null){Box(Modifier.fillMaxSize().background(if (isHaliMeoDark()) Color.Black else Color(0xFFF3F6FA)),contentAlignment=Alignment.Center){LoadingIndicator(modifier=Modifier.size(64.dp), color=MaterialTheme.colorScheme.primary)};return}
    if(signed==false){AuthScreen(
        onLogin={e,p,fail->activity.lifecycleScope.launch{
            runCatching{ApiClient.api.login(LoginRequest(e,p))}
                .onSuccess{
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }.onFailure{fail(it.message?: "Accesso non riuscito")}
        }},
        onRegister={n,e,p,fail->activity.lifecycleScope.launch{
            runCatching{ApiClient.api.register(RegisterRequest(e,p,n))}
                .onSuccess{
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }.onFailure{fail(it.message?: "Registrazione non riuscita")}
        }},
        onSocialLogin={provider,token,_,name,fail->activity.lifecycleScope.launch{
            runCatching { ApiClient.api.socialLogin(provider, SocialLoginRequest(token, null, name)) }
                .onSuccess {
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }
                .onFailure { error -> fail(error.message?.substringAfter(": ")?.takeIf { it.isNotBlank() } ?: "Accesso $provider non riuscito. Riprova.") }
        }},
        backgroundChoice = customBackgroundColorState.value,
        reduceAnimations = reduceAnimationsState.value,
        dark = isHaliMeoDark(),
        strongSurfaceColor = frostedSurfaceStrongColor()
    );return}
    if (pendingActivation) {
        InviteActivationScreen(
            onRedeem = { code, fail ->
                activity.lifecycleScope.launch {
                    val token = session.token()
                    if (token.isNullOrBlank()) {
                        fail("Sessione non disponibile. Accedi nuovamente.")
                    } else {
                        runCatching { ApiClient.api.redeem("Bearer $token", RedeemInviteRequest(code)) }
                            .onSuccess {
                                session.save(it.accessToken,it.userId,it.displayName,true)
                                displayName=it.displayName; currentUserId=it.userId
                                pendingActivation=false
                            }
                            .onFailure { error -> fail(error.message?.substringAfter(": ")?.takeIf { it.isNotBlank() } ?: "Codice invito non valido.") }
                    }
                }
            },
            onLogout = {
                activity.lifecycleScope.launch {
                    session.clear()
                    signed=false; pendingActivation=false; currentUserId=""; displayName=""
                }
            },
            edgeColor = frostedEdgeColor(),
            strongSurfaceColor = frostedSurfaceStrongColor(),
            textFieldColors = haliMeoTextFieldColors()
        )
        return
    }
    val entries by repo.entries.collectAsState(initial= emptyList()); var editing by remember{mutableStateOf<DiaryEntry?>(null)}
    var syncInProgress by remember { mutableStateOf(false) }
    var syncFailed by remember { mutableStateOf(false) }
    val pendingSyncCount = remember(entries) { entries.count { it.syncState != "SYNCED" || it.photoSyncState != "SYNCED" } }
    fun syncDiary() {
        if (syncInProgress) return
        syncInProgress = true
        syncFailed = false
        activity.lifecycleScope.launch {
            runCatching { repo.syncNow() }
                .onSuccess {
                    val now = System.currentTimeMillis()
                    ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE).edit().putLong("last_sync_at", now).apply()
                    lastSyncAtState.value = now
                    Toast.makeText(ctx, "Sincronizzazione completata", Toast.LENGTH_SHORT).show()
                }
                .onFailure { error ->
                    syncFailed = true
                    val reason = error.localizedMessage?.takeIf { it.isNotBlank() } ?: "errore sconosciuto"
                    Toast.makeText(ctx, "Sincronizzazione non riuscita: $reason", Toast.LENGTH_LONG).show()
                }
            syncInProgress = false
        }
    }
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            syncInProgress = true
            runCatching { repo.syncNow() }.onFailure { syncFailed = true }
            syncInProgress = false
        }
    }
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 3 })
    val navigationHaze = rememberHazeState()
    val navigationGlassTint = frostedSurfaceColor()
    val navigationGlassBackground = if (isHaliMeoDark()) Color(0xFF101419) else Color(0xFFF3F6FA)
    val navigationGlassStyle = remember(navigationGlassTint, navigationGlassBackground) {
        HazeBlurStyle {
            // Denser glass: retain visible backdrop detail while preventing the
            // tab bar from washing out against bright diary photos and light themes.
            backgroundColor(navigationGlassBackground.copy(alpha = 0.97f))
            colorEffects(listOf(HazeColorEffect.tint(navigationGlassTint.copy(alpha = 0.54f))))
            fallbackColorEffect(HazeColorEffect.tint(navigationGlassTint.copy(alpha = 0.66f)))
        }
    }
    val navigationScope = rememberCoroutineScope()
    val navigationFeedbackView = LocalView.current
    val primaryTab = pagerState.currentPage
    fun selectPrimaryTab(index: Int) {
        if (currentRoute != "main") nav.popBackStack("main", inclusive = false)
        navigationScope.launch {
            // Ignore duplicate taps while the same destination is already being reached.
            if (pagerState.targetPage == index) return@launch
            if (reduceAnimationsState.value) {
                pagerState.scrollToPage(index)
            } else {
                // Match Morphe's navigation: keep long jumps to one visible page of motion.
                pagerState.turnToPage(index)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(if (isHaliMeoDark()) Color(0xFF090B12) else Color(0xFFF5F2FA))) {
    val useNavigationRail = maxWidth >= 600.dp
    HaliMeoAmbientBackdrop(
        modifier = Modifier.fillMaxSize(),
        backgroundChoice = customBackgroundColorState.value,
        backgroundUri = customBackgroundUriState.value,
        photoBlur = backgroundBlurState.value,
        overlayStrength = backgroundOverlayState.value,
        brightnessAdjustment = backgroundBrightnessState.value,
        ambientIntensity = ambientLightState.floatValue,
        dark = isHaliMeoDark(),
        reduceAnimations = reduceAnimationsState.value
    )
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(start = if (useNavigationRail) 88.dp else 0.dp),
        containerColor=Color.Transparent,topBar={TopAppBar(
        title={
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HaliMeo", fontWeight=FontWeight.ExtraBold, style=MaterialTheme.typography.headlineSmall.copy(letterSpacing=(-1.1).sp, brush=Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primary))))
                val statusLabel = when {
                    syncInProgress -> "Sync…"
                    syncFailed -> "Offline"
                    pendingSyncCount > 0 -> "$pendingSyncCount da inviare"
                    lastSyncAtState.value > 0L -> "Aggiornato"
                    else -> "Solo locale"
                }
                val statusIcon = when {
                    syncInProgress -> Icons.Default.Sync
                    syncFailed -> Icons.Default.CloudOff
                    pendingSyncCount > 0 -> Icons.Default.CloudUpload
                    lastSyncAtState.value > 0L -> Icons.Default.CloudDone
                    else -> Icons.Default.Cloud
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = !syncInProgress, onClick = { syncDiary() }),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                ) {
                    Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(statusIcon, contentDescription = null, tint = if (syncFailed) Color(0xFFFFC36B) else MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text(statusLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        },
        modifier=Modifier.heightIn(min=56.dp),
        colors=TopAppBarDefaults.topAppBarColors(containerColor=Color.Transparent, scrolledContainerColor=Color.Transparent, titleContentColor=MaterialTheme.colorScheme.onSurface,actionIconContentColor=MaterialTheme.colorScheme.onSurface),
        actions={
            Box(
                Modifier.padding(horizontal = 8.dp).size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        activity.lifecycleScope.launch {
                            val result = runCatching {
                                if (repo.hasPendingChanges()) repo.syncNow()
                            }
                            result.onSuccess {
                                session.clear()
                                signed = false
                                pendingActivation = false
                                currentUserId = ""
                                displayName = ""
                            }.onFailure { error ->
                                Toast.makeText(
                                    ctx,
                                    "Prima di uscire sincronizza i ricordi in sospeso: ${error.localizedMessage ?: "server non raggiungibile"}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Esci",
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                }
            }
        }
    )},bottomBar={}, floatingActionButton = {}, content = { padding ->
        NavHost(
            navController = nav,
            startDestination = "main",
            modifier = Modifier.padding(padding).fillMaxSize(),
            enterTransition = { androidx.compose.animation.EnterTransition.None },
            exitTransition = { androidx.compose.animation.ExitTransition.None },
            popEnterTransition = { androidx.compose.animation.EnterTransition.None },
            popExitTransition = { androidx.compose.animation.ExitTransition.None }
        ) {
            composable("main") {
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().hazeSource(navigationHaze),
                    beyondViewportPageCount = 1,
                    flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = HaliMeoMotion.pageSpring
                    ),
                    key = { it }
                ) { page ->
                    when (page) {
                        0 -> DiaryScreen(
                            entries,
                            repo,
                            { entry -> nav.navigate("memory/${entry.id}") },
                            reduceAnimations = reduceAnimationsState.value,
                            dark = isHaliMeoDark(),
                            motionEasing = OneUiMotionEasing,
                            edgeColor = frostedEdgeColor(),
                            surfaceColor = frostedSurfaceColor(),
                            strongSurfaceColor = frostedSurfaceStrongColor(),
                            popupSurfaceColor = haliMeoPopupSurfaceColor(),
                            textFieldColors = haliMeoTextFieldColors()
                        )
                        1 -> TripsScreen(
                            onOpenMonaco = { nav.navigate("tripMonaco") },
                            reduceAnimations = reduceAnimationsState.value,
                            glassSurfaceColor = frostedSurfaceColor(),
                            glassEdgeColor = frostedEdgeColor(),
                            motionEasing = OneUiMotionEasing
                        )
                        else -> SettingsScreen(
                            displayName = displayName, session = session, repo = repo,
                            activity = activity, ctx = ctx,
                            focusUpdater = focusUpdater,
                            onUpdaterFocused = { focusUpdater = false }
                        )
                    }
                }
            }
            composable(
                route = "edit",
                enterTransition = {
                    if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None
                    else HaliMeoMotion.detailEnter(forward = true)
                },
                exitTransition = {
                    if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None
                    else HaliMeoMotion.detailExit(forward = true)
                },
                popEnterTransition = {
                    if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None
                    else HaliMeoMotion.detailEnter(forward = false)
                },
                popExitTransition = {
                    if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None
                    else HaliMeoMotion.detailExit(forward = false)
                }
            ) { backStack ->
                EditScreen(editing, repo, { t, b, c, d, photo ->
                activity.lifecycleScope.launch {
                    repo.save(t, b, c, d, editing?.id, photo)
                    editing = null
                    nav.popBackStack()
                    runCatching { repo.syncNow() }
                }
            }, { editing = null; nav.popBackStack() },
                backgroundChoice = customBackgroundColorState.value,
                backgroundUri = customBackgroundUriState.value,
                photoBlur = backgroundBlurState.value,
                overlayStrength = backgroundOverlayState.value,
                brightnessAdjustment = backgroundBrightnessState.value,
                ambientIntensity = ambientLightState.floatValue,
                dark = isHaliMeoDark(),
                reduceAnimations = reduceAnimationsState.value,
                motionEasing = OneUiMotionEasing,
                edgeColor = frostedEdgeColor(),
                surfaceColor = frostedSurfaceColor(),
                strongSurfaceColor = frostedSurfaceStrongColor(),
                textFieldColors = haliMeoTextFieldColors()
            )
            }
            composable(
                route = "memory/{entryId}",
                enterTransition = { if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None else HaliMeoMotion.detailEnter(forward = true) },
                exitTransition = { if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None else HaliMeoMotion.detailExit(forward = true) },
                popEnterTransition = { if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None else HaliMeoMotion.detailEnter(forward = false) },
                popExitTransition = { if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None else HaliMeoMotion.detailExit(forward = false) }
            ) { backStack ->
                val entryId = backStack.arguments?.getString("entryId")
                val memory = entries.firstOrNull { it.id == entryId }
                if (memory != null) MemoryDetailScreen(
                    memory,
                    repo = repo,
                    backgroundChoice = customBackgroundColorState.value,
                    backgroundUri = customBackgroundUriState.value,
                    photoBlur = backgroundBlurState.value,
                    overlayStrength = backgroundOverlayState.value,
                    brightnessAdjustment = backgroundBrightnessState.value,
                    ambientIntensity = ambientLightState.floatValue,
                    dark = isHaliMeoDark(),
                    reduceAnimations = reduceAnimationsState.value,
                    motionEasing = OneUiMotionEasing,
                    edgeColor = frostedEdgeColor(),
                    surfaceColor = frostedSurfaceColor(),
                    popupSurfaceColor = haliMeoPopupSurfaceColor(),
                    canManage = memory.ownerId.isNotBlank() && memory.ownerId == currentUserId,
                    onBack = { nav.popBackStack() },
                    onEdit = { editing = memory; nav.navigate("edit") },
                    onDelete = {
                        // Leave the detail destination before the Room Flow emits the
                        // soft-deleted row. Otherwise the memory == null fallback below
                        // can pop the back stack a second time and remove "main" as well.
                        nav.popBackStack()
                        activity.lifecycleScope.launch {
                            runCatching {
                                repo.delete(memory.id)
                                repo.syncNow()
                            }.onFailure { error ->
                                Toast.makeText(
                                    ctx,
                                    "Impossibile eliminare il ricordo: ${error.localizedMessage ?: "errore"}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
                else LaunchedEffect(entryId, currentRoute) {
                    // A deleted row can disappear from the Room Flow while its
                    // outgoing NavHost entry is still composed. Only pop when this
                    // detail is still the active destination; never pop the diary
                    // page a second time during the exit transition.
                    if (nav.currentDestination?.route == "memory/{entryId}") {
                        nav.popBackStack()
                    }
                }
            }
            composable(
                route = "tripMonaco",
                enterTransition = { if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None else HaliMeoMotion.detailEnter(forward = true) },
                exitTransition = { if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None else HaliMeoMotion.detailExit(forward = true) },
                popEnterTransition = { if (reduceAnimationsState.value) androidx.compose.animation.EnterTransition.None else HaliMeoMotion.detailEnter(forward = false) },
                popExitTransition = { if (reduceAnimationsState.value) androidx.compose.animation.ExitTransition.None else HaliMeoMotion.detailExit(forward = false) }
            ) { MissionScreen() }
        }
    })
    // Navigation dock and create action are independent siblings in one horizontal
    // layout. The FAB owns its own 56dp slot to the right; it can never cover the dock.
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
                onClick = { selectPrimaryTab(0) },
                icon = { Icon(Icons.Default.Book, contentDescription = null) },
                label = { Text("Diario") },
                alwaysShowLabel = false
            )
            NavigationRailItem(
                selected = primaryTab == 1,
                onClick = { selectPrimaryTab(1) },
                icon = { Icon(Icons.Default.FlightTakeoff, contentDescription = null) },
                label = { Text("Viaggi") },
                alwaysShowLabel = false
            )
            NavigationRailItem(
                selected = primaryTab == 2,
                onClick = { selectPrimaryTab(2) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                label = { Text("Impostazioni") },
                alwaysShowLabel = false
            )
        }
        if (primaryTab == 0 && currentRoute == "main") {
            Surface(
                onClick = { editing = null; nav.navigate("edit") },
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
                                        if (reduceAnimationsState.value) {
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
                                        if (reduceAnimationsState.value) {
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
                                    reduceAnimationsState.value -> pagerState.currentPage.toFloat()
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
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 0, "Diario", Icons.Default.Book, reduceAnimationsState.value) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectPrimaryTab(0)
                            }
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 1, "Viaggi", Icons.Default.FlightTakeoff, reduceAnimationsState.value) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectPrimaryTab(1)
                            }
                            FloatingNavItem(Modifier.weight(1f), primaryTab == 2, "Impostazioni", Icons.Default.Settings, reduceAnimationsState.value) {
                                navigationFeedbackView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectPrimaryTab(2)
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
                        editing = null
                        nav.navigate("edit")
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .haliMeoPressScale(
                            createFabInteraction,
                            reduceMotion = reduceAnimationsState.value,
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
}
/**
 * Subtle Monet-tinted ambient light behind translucent surfaces.
 * The actual content remains crisp; the glow is a separate, non-interactive layer.
 */

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsScreen(
    displayName: String,
    session: SessionStore,
    repo: DiaryRepository,
    activity: ComponentActivity,
    ctx: android.content.Context,
    focusUpdater: Boolean = false,
    onUpdaterFocused: () -> Unit = {},
) {
    val diaryEntries by repo.entries.collectAsState(initial = emptyList())
    val settingsFeedbackView = LocalView.current
    val pendingSyncCount = remember(diaryEntries) { diaryEntries.count { it.syncState != "SYNCED" || it.photoSyncState != "SYNCED" } }
    val lastSyncAt by lastSyncAtState
    var isOwner by remember { mutableStateOf<Boolean?>(null) }
    var accountEmail by remember { mutableStateOf("") }
    var linkedSocialIdentities by remember { mutableStateOf<List<SocialIdentity>>(emptyList()) }
    var accountSecurityBusy by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf("") }
    var inviteBusy by remember { mutableStateOf(false) }
    var inviteMessage by remember { mutableStateOf("") }
    var developerUnlocked by remember { mutableStateOf(false) }
    var showDeveloperPinDialog by remember { mutableStateOf(false) }
    var developerPin by remember { mutableStateOf("") }
    var developerPinError by remember { mutableStateOf(false) }
    var serverBusy by remember { mutableStateOf(false) }
    var developerStatus by remember { mutableStateOf("") }
    var profileAccountId by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        profileAccountId = session.userId()
        val token = session.token()
        if (token.isNullOrBlank()) {
            isOwner = false
            inviteMessage = "Sessione non disponibile. Accedi di nuovo."
        } else {
            runCatching { ApiClient.api.me("Bearer $token") }
                .onSuccess { isOwner = it.isOwner }
                .onFailure {
                    isOwner = false
                    inviteMessage = "Impossibile verificare i permessi. Controlla la connessione e aggiorna il server."
                }
        }
        if (!token.isNullOrBlank()) {
            runCatching { ApiClient.api.socialIdentities("Bearer $token") }
                .onSuccess {
                    accountEmail = it.email
                    linkedSocialIdentities = it.identities
                }
                .onFailure {
                    accountEmail = ""
                    linkedSocialIdentities = emptyList()
                }
        }
    }


    val settingsHaze = rememberHazeState()
    val settingsPrismalBackdrop = rememberPrismalGlassLayer()
    val settingsPrismalDensity = LocalDensity.current
    val settingsAccent = MaterialTheme.colorScheme.primary
    val settingsAuthGlassStyle = remember(settingsAccent) {
        HazeBlurStyle {
            // Keep the backdrop blur while avoiding a nearly opaque tint over it.
            // This reduces compositing overhead without removing the glass effect.
            backgroundColor(Color(0xFF26344B).copy(alpha = 0.22f))
            colorEffects(listOf(HazeColorEffect.tint(settingsAccent.copy(alpha = 0.045f))))
            fallbackColorEffect(HazeColorEffect.tint(Color(0xFF202C42).copy(alpha = 0.34f)))
        }
    }

    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = MaterialTheme.colorScheme.primary
    var selectedSettingsPage by remember { mutableStateOf<String?>(null) }
    val generalPrefs = remember { ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE) }
    val profilePrefs = remember(profileAccountId) {
        ctx.getSharedPreferences("halimeo_profile_$profileAccountId", android.content.Context.MODE_PRIVATE)
    }
    var profilePhotoUri by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_photo_uri", null)) }
    var profilePhotoUploadedUri by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_photo_uploaded_uri", null)) }
    var profileUploadBusy by remember { mutableStateOf(false) }
    var profileNickname by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_nickname", displayName) ?: displayName) }
    var profileAbout by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_about", "") ?: "") }
    var isProfileEditing by remember(profileAccountId) {
        mutableStateOf(
            !profilePrefs.getBoolean(
                "profile_saved",
                profilePrefs.contains("profile_nickname") || profilePrefs.contains("profile_about") || profilePrefs.contains("profile_photo_uri")
            )
        )
    }

    LaunchedEffect(profileAccountId) {
        if (profileAccountId.isBlank()) return@LaunchedEffect
        val token = session.token() ?: return@LaunchedEffect
        if (!profilePrefs.getBoolean("profile_migrated", false)) {
            val legacyNickname = generalPrefs.getString("profile_nickname", null)
            val legacyAbout = generalPrefs.getString("profile_about", null)
            val legacyPhoto = generalPrefs.getString("profile_photo_uri", null)
            if (legacyNickname != null || legacyAbout != null || legacyPhoto != null) {
                val migratedNickname = legacyNickname?.takeIf { it.isNotBlank() } ?: displayName
                val migratedAbout = legacyAbout.orEmpty()
                profilePrefs.edit()
                    .putString("profile_nickname", migratedNickname)
                    .putString("profile_about", migratedAbout)
                    .putString("profile_photo_uri", legacyPhoto)
                    .putBoolean("profile_saved", true)
                    .apply()
                profileNickname = migratedNickname
                profileAbout = migratedAbout
                profilePhotoUri = legacyPhoto
                runCatching {
                    ApiClient.api.updateProfile(
                        "Bearer $token",
                        ProfileUpdateRequest(migratedNickname, migratedAbout)
                    )
                }
            }
            generalPrefs.edit()
                .remove("profile_nickname")
                .remove("profile_about")
                .remove("profile_photo_uri")
                .remove("profile_photo_uploaded_uri")
                .remove("profile_saved")
                .apply()
            profilePrefs.edit().putBoolean("profile_migrated", true).apply()
        }
        runCatching { ApiClient.api.profile("Bearer $token") }
            .onSuccess { profile ->
                profileNickname = profile.nickname
                profileAbout = profile.about
                profilePrefs.edit()
                    .putString("profile_nickname", profile.nickname)
                    .putString("profile_about", profile.about)
                    .apply()
            }
    }
    val profilePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            profilePhotoUri = uri.toString()
            profilePrefs.edit().putString("profile_photo_uri", uri.toString()).apply()
        }
    }
    val profilePhotoBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, profilePhotoUri, ctx) {
        value = if (selectedSettingsPage == "profile") profilePhotoUri?.let { decodeScaledBitmap(ctx, it, maxDimension = 320) } else null
    }
    var specialDateLabel by remember { mutableStateOf(generalPrefs.getString("special_date_label", "") ?: "") }
    var specialDate by remember { mutableStateOf(generalPrefs.getString("special_date", "")?.let { displayHaliMeoDate(it) } ?: "") }
    var specialDates by remember { mutableStateOf(readHaliMeoSpecialDates(generalPrefs)) }
    var backgroundColor by remember { mutableStateOf(generalPrefs.getString("background_color", "default") ?: "default") }
    var selectedAppIcon by remember { mutableStateOf(generalPrefs.getString("app_icon_variant", "ocean") ?: "ocean") }
    var backgroundPhoto by remember { mutableStateOf(generalPrefs.getString("background_photo", null)) }
    var backgroundBlur by remember { mutableFloatStateOf(generalPrefs.getFloat("background_blur", 0f)) }
    var backgroundOverlay by remember { mutableFloatStateOf(generalPrefs.getFloat("background_overlay", 0.48f)) }
    var backgroundBrightness by remember { mutableFloatStateOf(readBackgroundBrightness(generalPrefs)) }
    fun saveBackgroundTuning() {
        ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE).edit().putFloat("background_blur", backgroundBlur).putFloat("background_overlay", backgroundOverlay).putFloat("background_brightness_percent", backgroundBrightness).apply()
        backgroundBlurState.value = backgroundBlur
        backgroundOverlayState.value = backgroundOverlay
        backgroundBrightnessState.value = backgroundBrightness
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            backgroundPhoto = uri.toString()
            customBackgroundUriState.value = uri.toString()
            customBackgroundColorState.value = "photo"
            backgroundColor = "photo"
            ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE).edit().putString("background_photo", uri.toString()).putString("background_color", "photo").apply()
        }
    }
    LaunchedEffect(customBackgroundColorState.value) {
        if (customBackgroundColorState.value != backgroundColor) {
            backgroundColor = customBackgroundColorState.value
            backgroundPhoto = null
        }
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val parsed = parseHaliMeoDate(specialDate)
            if (parsed != null && specialDateLabel.isNotBlank()) scheduleSpecialDateReminder(ctx, specialDateLabel.trim(), parsed)
        }
    }

    val settingsScrollState = rememberScrollState()
    BackHandler(enabled = selectedSettingsPage != null) { selectedSettingsPage = null }
    LaunchedEffect(selectedSettingsPage) { settingsScrollState.scrollTo(0) }
    // Owner-only destinations are never left selected if the account is not the owner.
    LaunchedEffect(isOwner, selectedSettingsPage) {
        if (isOwner == false && selectedSettingsPage in setOf("invites", "developer")) {
            selectedSettingsPage = null
        }
    }
    val updateCenterRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(focusUpdater) {
        if (focusUpdater) {
            selectedSettingsPage = "appInfo"
            kotlinx.coroutines.delay(80)
            updateCenterRequester.bringIntoView()
            onUpdaterFocused()
        }
    }
    var settingsHeaderCollapsed by remember { mutableStateOf(false) }
    LaunchedEffect(settingsScrollState) {
        androidx.compose.runtime.snapshotFlow { settingsScrollState.value }.collect { scrollY ->
            // Hysteresis prevents compact-card height changes from toggling the header
            // repeatedly around a single threshold while preserving the title animation.
            settingsHeaderCollapsed = if (settingsHeaderCollapsed) scrollY > 24 else scrollY > 64
        }
    }
    val settingsTitleScale by animateFloatAsState(
        targetValue = if (settingsHeaderCollapsed) 0.76f else 1f,
        animationSpec = if (reduceAnimationsState.value) tween(0) else tween(90, easing = OneUiMotionEasing),
        label = "settingsTitleScale"
    )
    Box(Modifier.fillMaxSize()) {
        val settingsBackdropAtmosphere = remember(customBackgroundColorState.value) {
            haliMeoAtmosphere(customBackgroundColorState.value)
        }
        Box(
            Modifier.matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            settingsBackdropAtmosphere?.top ?: Color(0xFF101A2B),
                            (settingsBackdropAtmosphere?.primary ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.24f),
                            settingsBackdropAtmosphere?.bottom ?: Color(0xFF080D17)
                        )
                    )
                )
                .prismalGlassLayer(settingsPrismalBackdrop)
        )
        Column(Modifier.fillMaxSize().background(Color.Transparent).hazeSource(settingsHaze)) {
        SettingsRouteHeader(
            selectedPage = selectedSettingsPage,
            collapsed = settingsHeaderCollapsed,
            titleScale = settingsTitleScale,
            onBack = { selectedSettingsPage = null }
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(settingsScrollState).padding(start = 8.dp, end = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        if (selectedSettingsPage == null) {
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF536681).copy(alpha = 0.42f),
                                Color(0xFF344762).copy(alpha = 0.56f),
                                Color(0xFF202B40).copy(alpha = 0.68f)
                            )
                        )
                    )
                    .border(1.dp, Color(0xFFCAD7EA).copy(alpha = 0.16f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFB9C9E4), modifier = Modifier.size(17.dp))
                    Text("IL VOSTRO SPAZIO", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
                Text("Tutto al proprio posto.", color = Color(0xFFF2F5FB), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("Gestisci il diario condiviso, il tuo account e l'esperienza HaliMeo.", color = Color(0xFFD0D9E8), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.075f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("RICORDI", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(diaryEntries.size.toString(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.075f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("DA SINCRONIZZARE", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(pendingSyncCount.toString(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (selectedSettingsPage == null || selectedSettingsPage == "profile") {
        val profileCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(profileCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsProfilePress")
                
                .then(if (selectedSettingsPage == "profile") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF303B50).copy(alpha = 0.20f), Color(0xFF252F42).copy(alpha = 0.29f), Color(0xFF1D2739).copy(alpha = 0.40f))))
                .clickable(interactionSource = profileCardInteraction, indication = LocalIndication.current) { selectedSettingsPage = "profile" }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedSettingsPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.AccountCircle, Color(0xFF4389E8))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PROFILO E ACCOUNT", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedSettingsPage == null) Text("Il vostro account e la foto profilo", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Profilo e account", tint = accentText)
                }
                }
                AnimatedVisibility(
                    visible = selectedSettingsPage == "profile",
                    enter = HaliMeoMotion.sectionEnter(reduceAnimationsState.value),
                    exit = HaliMeoMotion.sectionExit(reduceAnimationsState.value)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Profile hero: a larger portrait and clearer identity hierarchy, matching the login glass language.
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF647695).copy(alpha = 0.16f),
                                    Color(0xFF40516E).copy(alpha = 0.10f),
                                    Color(0xFF26344B).copy(alpha = 0.24f)
                                )
                            )
                        )
                        .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.14f), RoundedCornerShape(30.dp))
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        modifier = Modifier.size(112.dp).clickable(enabled = isProfileEditing) { profilePhotoPicker.launch(arrayOf("image/*")) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (profilePhotoBitmap != null) {
                                Image(bitmap = profilePhotoBitmap!!.asImageBitmap(), contentDescription = "Foto profilo", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                            } else {
                                Icon(Icons.Default.AddAPhoto, contentDescription = "Aggiungi foto profilo", tint = accentText, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                    if (isProfileEditing) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(accentText)
                                .border(2.dp, Color(0xFF26344B), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Cambia foto profilo", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(17.dp))
                        }
                    }
                    }
                    Text(
                        if (profileNickname.isBlank()) displayName else profileNickname,
                        color = primaryText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        accountEmail.ifBlank { "Account HaliMeo" },
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (isProfileEditing) "Tocca la foto per cambiarla" else "Profilo personale",
                        color = accentText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text("I ricordi vengono salvati sul dispositivo prima della sincronizzazione.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                if (isProfileEditing) {
                    OutlinedTextField(value = profileNickname, onValueChange = { profileNickname = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), label = { Text("Nome o soprannome") }, singleLine = true,
                        colors = haliMeoTextFieldColors())
                    OutlinedTextField(value = profileAbout, onValueChange = { profileAbout = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), label = { Text("Una piccola descrizione") }, placeholder = { Text("Es. collezionisti di ricordi dal 2024") }, minLines = 2, maxLines = 3,
                        colors = haliMeoTextFieldColors())
                    Button(
                        enabled = !profileUploadBusy,
                        onClick = {
                            profileUploadBusy = true
                            activity.lifecycleScope.launch {
                                val result = runCatching {
                                    profilePrefs.edit()
                                        .putString("profile_nickname", profileNickname.trim())
                                        .putString("profile_about", profileAbout.trim())
                                        .putBoolean("profile_saved", true)
                                        .apply()
                                    val token = session.token() ?: throw IllegalStateException("Sessione non disponibile.")
                                    ApiClient.api.updateProfile(
                                        "Bearer $token",
                                        ProfileUpdateRequest(profileNickname.trim(), profileAbout.trim())
                                    )
                                    val selectedPhoto = profilePhotoUri
                                    if (!selectedPhoto.isNullOrBlank() && selectedPhoto != profilePhotoUploadedUri) {
                                        repo.uploadProfilePhoto(selectedPhoto)
                                        profilePhotoUploadedUri = selectedPhoto
                                        profilePrefs.edit().putString("profile_photo_uploaded_uri", selectedPhoto).apply()
                                        profilePhotoRefreshState.value++
                                    }
                                }
                                result.onSuccess {
                                    isProfileEditing = false
                                    Toast.makeText(ctx, "Profilo e foto sincronizzati", Toast.LENGTH_SHORT).show()
                                }.onFailure { error ->
                                    Toast.makeText(ctx, "Impossibile sincronizzare la foto profilo: ${error.localizedMessage ?: "errore"}", Toast.LENGTH_LONG).show()
                                }
                                profileUploadBusy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (profileUploadBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (profileUploadBusy) "Sincronizzazione…" else "Salva profilo")
                    }
                    Text("La foto profilo viene sincronizzata e mostrata accanto ai ricordi pubblicati da questo account.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                } else {
                    if (profileAbout.isNotBlank()) {
                        Text(profileAbout, color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { isProfileEditing = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Modifica profilo")
                    }
                }
                // Account security lives with the profile, not in a separate legacy settings page.
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(frostedSurfaceColor())
                        .border(1.dp, frostedEdgeColor().copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = accentText)
                        Text("ACCESSO E SICUREZZA", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("Email dell'account", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                    Text(
                        accountEmail.ifBlank { "Informazioni account non disponibili" },
                        color = primaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Text("ACCOUNT COLLEGATI", color = secondaryText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    listOf("google" to "Google", "facebook" to "Facebook").forEach { (provider, label) ->
                        val identity = linkedSocialIdentities.firstOrNull { it.provider.equals(provider, ignoreCase = true) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (provider == "google") "G" else "f", color = accentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(label, color = primaryText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(identity?.email ?: "Nessun account collegato", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (identity != null) Color(0xFF55B98A) else MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    if (identity != null) "Collegato" else "Non collegato",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = if (identity != null) Color(0xFF55B98A) else secondaryText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (linkedSocialIdentities.none { it.provider.equals("facebook", ignoreCase = true) }) {
                        OutlinedButton(
                            enabled = !accountSecurityBusy,
                            onClick = {
                                val hostActivity = activity as? MainActivity
                                if (hostActivity == null) {
                                    Toast.makeText(ctx, "Accesso Facebook non disponibile.", Toast.LENGTH_SHORT).show()
                                } else {
                                    accountSecurityBusy = true
                                    hostActivity.startFacebookLogin(
                                        onToken = { token ->
                                            activity.lifecycleScope.launch {
                                                runCatching {
                                                    ApiClient.api.linkSocialIdentity(
                                                        "Bearer ${session.token().orEmpty()}",
                                                        "facebook",
                                                        SocialLoginRequest(token, displayName = displayName)
                                                    )
                                                    ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}")
                                                }.onSuccess {
                                                    accountEmail = it.email
                                                    linkedSocialIdentities = it.identities
                                                    Toast.makeText(ctx, "Account Facebook collegato", Toast.LENGTH_SHORT).show()
                                                }.onFailure { error ->
                                                    Toast.makeText(ctx, error.localizedMessage ?: "Impossibile collegare Facebook", Toast.LENGTH_LONG).show()
                                                }
                                                accountSecurityBusy = false
                                            }
                                        },
                                        onFacebookCancel = { accountSecurityBusy = false },
                                        onFacebookError = { message ->
                                            accountSecurityBusy = false
                                            Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Collega account Facebook")
                        }
                    }
                    if (linkedSocialIdentities.none { it.provider.equals("google", ignoreCase = true) }) {
                        OutlinedButton(
                            enabled = !accountSecurityBusy,
                            onClick = {
                                accountSecurityBusy = true
                                activity.lifecycleScope.launch {
                                    runCatching {
                                        val googleCredential = requestGoogleCredential(activity)
                                        ApiClient.api.linkSocialIdentity(
                                            "Bearer ${session.token().orEmpty()}",
                                            "google",
                                            SocialLoginRequest(googleCredential.idToken, displayName = googleCredential.displayName)
                                        )
                                        ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}")
                                    }.onSuccess {
                                        accountEmail = it.email
                                        linkedSocialIdentities = it.identities
                                        Toast.makeText(ctx, "Account Google collegato", Toast.LENGTH_SHORT).show()
                                    }.onFailure { error ->
                                        Toast.makeText(ctx, error.localizedMessage ?: "Impossibile collegare Google", Toast.LENGTH_LONG).show()
                                    }
                                    accountSecurityBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Collega account Google")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            accountSecurityBusy = true
                            activity.lifecycleScope.launch {
                                runCatching { ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}") }
                                    .onSuccess {
                                        accountEmail = it.email
                                        linkedSocialIdentities = it.identities
                                    }
                                    .onFailure {
                                        Toast.makeText(ctx, "Impossibile aggiornare lo stato degli account collegati", Toast.LENGTH_SHORT).show()
                                    }
                                accountSecurityBusy = false
                            }
                        },
                        enabled = !accountSecurityBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (accountSecurityBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Aggiorna stato account")
                    }
                    Text(
                        "Il recupero password avviene dalla schermata di accesso. I collegamenti social saranno gestibili da qui dopo l'attivazione dei provider nell'app.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                    }
                }
            }
        }


        }

        if (isOwner == true && (selectedSettingsPage == null || selectedSettingsPage == "invites")) {
        val invitesCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(invitesCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsInvitesPress")
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .clickable(interactionSource = invitesCardInteraction, indication = LocalIndication.current) { selectedSettingsPage = "invites" }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedSettingsPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.MarkEmailRead, Color(0xFFEA9842))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("INVITI", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        if (selectedSettingsPage == null) Text("Crea e condividi un invito privato", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Inviti", tint = accentText)
                }
                }
                AnimatedVisibility(visible = selectedSettingsPage == "invites", enter = HaliMeoMotion.sectionEnter(reduceAnimationsState.value), exit = HaliMeoMotion.sectionExit(reduceAnimationsState.value)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Crea un codice monouso valido 7 giorni e condividilo direttamente dal telefono.", color = secondaryText)

                when (isOwner) {
                    null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Verifica dei permessi…", color = secondaryText)
                    }
                    true -> {
                        Button(
                            enabled = !inviteBusy,
                            onClick = {
                                inviteBusy = true
                                inviteMessage = ""
                                inviteCode = ""
                                activity.lifecycleScope.launch {
                                    val token = session.token()
                                    if (token.isNullOrBlank()) {
                                        inviteMessage = "Sessione scaduta. Accedi di nuovo."
                                        inviteBusy = false
                                    } else {
                                        runCatching { ApiClient.api.createInvite("Bearer $token", InviteRequest()) }
                                            .onSuccess {
                                                inviteCode = it.inviteCode
                                                inviteMessage = "Invito creato. Valido per 7 giorni e utilizzabile una sola volta."
                                            }
                                            .onFailure {
                                                inviteMessage = "Non sono riuscito a creare l'invito. Controlla la connessione e riprova."
                                            }
                                        inviteBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (inviteBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (inviteBusy) "Creo l'invito…" else "Genera codice d'invito")
                        }

                        if (inviteCode.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(1.dp, frostedEdgeColor(), RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = frostedSurfaceStrongColor())
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("IL TUO CODICE", color = accentText, style = MaterialTheme.typography.labelLarge)
                                    SelectionContainer { Text(inviteCode, color = primaryText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = ctx.getSystemService(android.content.ClipboardManager::class.java)
                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Codice invito HaliMeo", inviteCode))
                                                Toast.makeText(ctx, "Codice copiato", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copia")
                                        }
                                        Button(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "Ti invito su HaliMeo! Inserisci questo codice nell'app per registrarti: $inviteCode")
                                                }
                                                ctx.startActivity(Intent.createChooser(sendIntent, "Condividi invito HaliMeo"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Condividi")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    false -> Text(
                        if (inviteMessage.isNotBlank()) inviteMessage else "La creazione degli inviti è riservata al proprietario.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                    }
                }

                if (inviteMessage.isNotBlank() && isOwner != false) {
                    Text(inviteMessage, color = if (inviteCode.isNotBlank()) accentText else secondaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        }

        if (selectedSettingsPage == null || selectedSettingsPage == "appearance") {
        val appearanceCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(appearanceCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsAppearancePress")
                
                .then(if (selectedSettingsPage == "appearance") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                
                .clickable(interactionSource = appearanceCardInteraction, indication = LocalIndication.current) { selectedSettingsPage = "appearance" },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedSettingsPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.Palette, Color(0xFF9A78E8))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("THEME CENTER", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedSettingsPage == null) Text("Sfondi, accenti e fluidità", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Theme Center", tint = accentText)
                }
                }
                AnimatedVisibility(visible = selectedSettingsPage == "appearance", enter = fadeIn(tween(90)), exit = fadeOut(tween(70))) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("PERSONALIZZA IL VETRO", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text("Un sistema visivo coerente: sfondo, luce, accenti e superfici satin.", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                var themeCenterTab by remember { mutableStateOf("atmosphere") }
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(frostedSurfaceColor(), RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f), RoundedCornerShape(22.dp))
                        .padding(4.dp),
                    space = 3.dp
                ) {
                    listOf("atmosphere" to "Sfondo", "colors" to "Accenti", "fluidity" to "Prestazioni").forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = themeCenterTab == item.first,
                            onClick = {
                                settingsFeedbackView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                themeCenterTab = item.first
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, 3, RoundedCornerShape(16.dp)),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                activeContentColor = MaterialTheme.colorScheme.onSurface,
                                activeBorderColor = Color.Transparent,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = secondaryText,
                                inactiveBorderColor = Color.Transparent
                            )
                        ) { Text(item.second, maxLines = 1, fontWeight = if (themeCenterTab == item.first) FontWeight.SemiBold else FontWeight.Medium) }
                    }
                }
                if (themeCenterTab == "atmosphere") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(
                            Color(0xFF8FA5C5).copy(alpha = 0.14f),
                            Color(0xFF435673).copy(alpha = 0.20f),
                            Color(0xFF26364F).copy(alpha = 0.30f)
                        )))
                        .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Atmosfera statica", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Scegli una sola atmosfera: resta attiva finché non decidi di cambiarla. Nessun cambio automatico in background.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                val activeAtmosphere = haliMeoAnimatedAtmosphere(backgroundColor, reduceAnimationsState.value)
                Box(
                    Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    activeAtmosphere?.top ?: MaterialTheme.colorScheme.background,
                                    activeAtmosphere?.primary?.copy(alpha = 0.52f) ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                    activeAtmosphere?.bottom ?: MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                ) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 18.dp).size(92.dp)
                            .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f), Color.Transparent)), CircleShape)
                    )
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ANTEPRIMA DEL VOSTRO SPAZIO", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
                        Row(
                            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(19.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFB8C9E4).copy(alpha = 0.22f), Color(0xFF7086A8).copy(alpha = 0.26f), Color(0xFF263A57).copy(alpha = 0.38f))))
                                .border(1.dp, Color(0xFFD8E5F8).copy(alpha = 0.34f), RoundedCornerShape(19.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("HaliMeo", color = if (isHaliMeoDark()) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("Un posto solo vostro.", color = if (isHaliMeoDark()) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = if (isHaliMeoDark()) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                Text("Luce ambientale", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Una luce controllata mantiene lo sfondo profondo e rende leggibili riflessi e bordi del vetro.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                var ambientIntensity by remember { mutableFloatStateOf(ambientLightState.floatValue) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Discreta", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = ambientIntensity,
                        onValueChange = {
                            ambientIntensity = it
                            ambientLightState.floatValue = it
                        },
                        onValueChangeFinished = {
                            ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                .edit().putFloat("ambient_light_intensity", ambientIntensity).apply()
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).height(34.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = secondaryText.copy(alpha = 0.28f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        )
                    )
                    Text("Intensa", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                }
                Text("Atmosfere", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Sfondi scuri e sfumature morbide, progettati per far emergere le schede traslucide.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                val atmosphereOptions = remember {
                    listOf(
                    "aurora" to "Aurora",
                    "deep_ocean" to "Oceano",
                    "sunset" to "Tramonto",
                    "forest" to "Foresta",
                    "amethyst" to "Ametista",
                    "graphite" to "Grafite",
                    "ruby" to "Rubino",
                    "citrus" to "Agrumi",
                    "arctic" to "Artico",
                    "copper" to "Rame",
                    "lavender_mist" to "Lavanda",
                    "emerald" to "Smeraldo"
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(atmosphereOptions, key = { it.first }) { option ->
                        val colors = remember(option.first) { haliMeoAtmosphere(option.first)!! }
                        Column(
                            modifier = Modifier.width(86.dp).clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    settingsFeedbackView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    backgroundColor = option.first
                                    backgroundPhoto = null
                                    customBackgroundColorState.value = option.first
                                    customBackgroundUriState.value = null
                                    ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("background_color", option.first)
                                        .remove("background_photo")
                                        .apply()
                                }.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(20.dp))
                                    .background(Brush.linearGradient(listOf(colors.top, colors.primary, colors.secondary, colors.bottom)))
                                    .border(
                                        if (backgroundColor == option.first) 2.dp else 1.dp,
                                        if (backgroundColor == option.first) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f),
                                        RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(42.dp).background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.26f), Color.Transparent)), CircleShape))
                                Box(
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.82f).padding(bottom = 7.dp).height(13.dp)
                                        .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.24f))
                                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                                )
                                if (backgroundColor == option.first) {
                                    Icon(Icons.Default.Check, contentDescription = "Selezionato", tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                            }
                            Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (backgroundColor == option.first) primaryText else secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                if (themeCenterTab == "colors") {
                Text("Colore d’accento", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val backgroundOptions = remember {
                    listOf(
                    "default" to "Predefinito", "blue" to "Blu", "lavender" to "Lavanda",
                    "mint" to "Menta", "rose" to "Rosa", "amber" to "Ambra",
                    "coral" to "Corallo", "red" to "Rosso", "orange" to "Arancione",
                    "yellow" to "Giallo", "green" to "Verde", "teal" to "Ottanio",
                    "cyan" to "Ciano", "indigo" to "Indaco", "violet" to "Viola",
                    "magenta" to "Magenta", "plum" to "Prugna", "turquoise" to "Turchese",
                    "lime" to "Lime", "gold" to "Oro", "navy" to "Blu notte",
                    "sky" to "Azzurro", "peach" to "Pesca", "fuchsia" to "Fucsia", "slate" to "Ardesia"
                    )
                }
                val accentSwatches = remember {
                    mapOf(
                    "blue" to Color(0xFF3E91FF), "lavender" to Color(0xFF8878FF),
                    "mint" to Color(0xFF2F9DAB), "rose" to Color(0xFFD66A9B),
                    "amber" to Color(0xFFFFB547), "coral" to Color(0xFFFF786B),
                    "red" to Color(0xFFFF525F), "orange" to Color(0xFFFF8A35),
                    "yellow" to Color(0xFFE3C84B), "green" to Color(0xFF58C98D),
                    "teal" to Color(0xFF31C7B3), "cyan" to Color(0xFF45C8E8),
                    "indigo" to Color(0xFF6575F5), "violet" to Color(0xFFB17CFF),
                    "magenta" to Color(0xFFE56CCB), "plum" to Color(0xFF9B59B6),
                    "turquoise" to Color(0xFF20B8AA), "lime" to Color(0xFF9ACD32),
                    "gold" to Color(0xFFD4A017), "navy" to Color(0xFF315A9B),
                    "sky" to Color(0xFF62B6E8), "peach" to Color(0xFFFFB38A),
                    "fuchsia" to Color(0xFFE84393), "slate" to Color(0xFF78909C)
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(backgroundOptions, key = { it.first }) { option ->
                        val swatch = accentSwatches[option.first] ?: MaterialTheme.colorScheme.primary
                        Column(
                            modifier = Modifier.width(64.dp).clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    backgroundColor = option.first
                                    backgroundPhoto = null
                                    customBackgroundColorState.value = option.first
                                    customBackgroundUriState.value = null
                                    ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("background_color", option.first)
                                        .remove("background_photo")
                                        .apply()
                                }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(42.dp).clip(CircleShape).background(swatch)
                                    .border(
                                        width = if (backgroundColor == option.first) 2.dp else 1.dp,
                                        color = if (backgroundColor == option.first) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (backgroundColor == option.first) {
                                    Icon(Icons.Default.Check, contentDescription = "Selezionato", tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                            }
                            Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (backgroundColor == option.first) primaryText else secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text("L'accento colora icone, indicatori e controlli; lo sfondo resta stabile per mantenere profondità e contrasto.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                val iconChoices = remember {
                    listOf(
                    Triple("ocean", "Ametista", R.mipmap.ic_launcher),
                    Triple("pearl", "Perla", R.mipmap.ic_launcher_pearl),
                    Triple("graphite", "Grafite", R.mipmap.ic_launcher_graphite),
                    Triple("aurora", "Blu", R.mipmap.ic_launcher_aurora),
                    Triple("lavender", "Viola", R.mipmap.ic_launcher_lavender),
                    Triple("mint", "Laguna", R.mipmap.ic_launcher_mint),
                    Triple("rose", "Tramonto", R.mipmap.ic_launcher_rose),
                    Triple("orchid", "Orchidea", R.mipmap.ic_launcher_orchid),
                    Triple("starlight", "Stellata", R.mipmap.ic_launcher_starlight)
                    )
                }
                val selectedIconLabel = iconChoices.firstOrNull { it.first == selectedAppIcon }?.second ?: "Ametista"
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(frostedSurfaceColor())
                        .border(1.dp, frostedEdgeColor(), RoundedCornerShape(24.dp))
                        .padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Icona HaliMeo", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Scegli come appare HaliMeo nella schermata Home.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                selectedIconLabel,
                                Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    iconChoices.chunked(3).forEach { choicesRow ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            choicesRow.forEach { (key, label, iconRes) ->
                                val selected = selectedAppIcon == key
                                Column(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                            RoundedCornerShape(18.dp)
                                        )
                                        .clickable {
                                            runCatching { applyLauncherIcon(ctx, key) }
                                                .onSuccess {
                                                    selectedAppIcon = key
                                                    generalPrefs.edit().putString("app_icon_variant", key).apply()
                                                    Toast.makeText(ctx, "Icona $label selezionata", Toast.LENGTH_SHORT).show()
                                                }
                                                .onFailure { error ->
                                                    android.util.Log.e("HaliMeoLauncher", "Cambio icona non riuscito per la variante $key", error)
                                                    Toast.makeText(ctx, "Non è stato possibile cambiare icona. Riprova.", Toast.LENGTH_LONG).show()
                                                }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    val iconPreview = remember(iconRes, ctx) {
                                        val drawable = requireNotNull(ctx.getDrawable(iconRes)) {
                                            "Risorsa anteprima icona non disponibile"
                                        }
                                        android.graphics.Bitmap.createBitmap(
                                            192, 192, android.graphics.Bitmap.Config.ARGB_8888
                                        ).also { bitmap ->
                                            val canvas = android.graphics.Canvas(bitmap)
                                            drawable.setBounds(0, 0, canvas.width, canvas.height)
                                            drawable.draw(canvas)
                                        }.asImageBitmap()
                                    }
                                    Box(
                                        Modifier.size(66.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = iconPreview,
                                            contentDescription = "Icona HaliMeo $label",
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                        )
                                        if (selected) {
                                            Box(
                                                Modifier.align(Alignment.TopEnd)
                                                    .size(21.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Selezionata", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        label,
                                        color = if (selected) primaryText else secondaryText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                            repeat(3 - choicesRow.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Text("Il launcher potrebbe aggiornare l’icona dopo qualche secondo.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                if (themeCenterTab == "fluidity") {
                Text("Fluidità", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val prefs = ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                var selectedRefreshRate by remember { mutableIntStateOf(prefs.getInt("preferred_refresh_rate", 0)) }
                var reduceAnimations by remember { mutableStateOf(prefs.getBoolean("reduce_animations", false)) }
                var reduceStaticEffects by remember { mutableStateOf(prefs.getBoolean("reduce_static_effects", false)) }
                Text("Frequenza di aggiornamento", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(frostedSurfaceColor(), RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                        .padding(4.dp),
                    space = 3.dp
                ) {
                    listOf(0, 48, 60, 90, 120).forEachIndexed { index, hz ->
                        SegmentedButton(
                            selected = selectedRefreshRate == hz,
                            onClick = {
                                selectedRefreshRate = hz
                                prefs.edit().putInt("preferred_refresh_rate", hz).apply()
                                activity.window.attributes = activity.window.attributes.apply { preferredRefreshRate = hz.toFloat() }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, 5, RoundedCornerShape(14.dp)),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                activeContentColor = MaterialTheme.colorScheme.onSurface,
                                activeBorderColor = Color.Transparent,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = secondaryText,
                                inactiveBorderColor = Color.Transparent
                            )
                        ) { Text(if (hz == 0) "Auto" else "$hz", maxLines = 1, fontWeight = if (selectedRefreshRate == hz) FontWeight.SemiBold else FontWeight.Medium) }
                    }
                }
                Text("Auto lascia a One UI la scelta dinamica della frequenza; i valori manuali possono aumentare i consumi.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Riduci le animazioni", color = primaryText, style = MaterialTheme.typography.bodyLarge)
                        Text("Transizioni più rapide e meno effetti di movimento.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = reduceAnimations, onCheckedChange = {
                        reduceAnimations = it
                        prefs.edit().putBoolean("reduce_animations", it).apply()
                        reduceAnimationsState.value = it
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        checkedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (isHaliMeoDark()) Color(0xFF555A63) else Color(0xFFD1D5DC),
                        uncheckedBorderColor = if (isHaliMeoDark()) Color(0xFF666C76) else Color(0xFFB8BEC8),
                        uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Riduci sfocatura e trasparenze", color = primaryText, style = MaterialTheme.typography.bodyLarge)
                        Text("Usa superfici più opache e leggere per migliorare la fluidità.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = reduceStaticEffects, onCheckedChange = {
                        reduceStaticEffects = it
                        prefs.edit().putBoolean("reduce_static_effects", it).apply()
                        reduceStaticEffectsState.value = it
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        checkedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (isHaliMeoDark()) Color(0xFF555A63) else Color(0xFFD1D5DC),
                        uncheckedBorderColor = if (isHaliMeoDark()) Color(0xFF666C76) else Color(0xFFB8BEC8),
                        uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ))
                }
                Text("Riduce gli effetti di sfocatura per privilegiare leggibilità e prestazioni.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    }
                }
            }
        }



        }

        if (selectedSettingsPage == null || selectedSettingsPage == "date") {
        val dateCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(dateCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsDatePress")
                
                .then(if (selectedSettingsPage == "date") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .clickable(interactionSource = dateCardInteraction, indication = LocalIndication.current) { selectedSettingsPage = "date" }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedSettingsPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.Event, Color(0xFFE4779C))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("DATA SPECIALE", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedSettingsPage == null) Text("Date importanti e promemoria", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Date speciali", tint = accentText)
                }
                }
                AnimatedVisibility(visible = selectedSettingsPage == "date", enter = fadeIn(tween(90)), exit = fadeOut(tween(70))) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tenete a portata di mano una data importante", color = primaryText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = specialDateLabel, onValueChange = { specialDateLabel = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), singleLine = true, label = { Text("Nome (es. compleanno)") },
                        colors = haliMeoTextFieldColors())
                OutlinedTextField(value = specialDate, onValueChange = { specialDate = it.take(10) }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(frostedSurfaceColor(), RoundedCornerShape(18.dp)), singleLine = true, shape = RoundedCornerShape(22.dp), label = { Text("Data (gg/mm/aa)") }, placeholder = { Text("26/12/26") },
                        colors = haliMeoTextFieldColors())
                Button(onClick = {
                    val parsed = parseHaliMeoDate(specialDate)
                    if (specialDateLabel.isNotBlank() && parsed != null) {
                        val item = HaliMeoSpecialDate(specialDateLabel.trim(), parsed.toString())
                        specialDates = (specialDates.filterNot { it.label.equals(item.label, true) && it.date == item.date } + item).sortedBy { it.date }
                        val prefs = ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                        saveHaliMeoSpecialDates(prefs, specialDates); prefs.edit().putString("special_date_label", item.label).putString("special_date", item.date).apply()
                        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS) else scheduleSpecialDateReminder(ctx, item.label, parsed)
                        specialDateLabel = ""; specialDate = ""; Toast.makeText(ctx, "Data speciale aggiunta", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(ctx, "Inserisci un nome e una data valida", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Aggiungi data") }
                if (specialDates.isNotEmpty()) {
                    Text("Le tue date", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    specialDates.forEach { item -> Surface(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)), shape = RoundedCornerShape(16.dp), color = frostedSurfaceStrongColor(), border = androidx.compose.foundation.BorderStroke(1.dp, frostedEdgeColor())) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Text(item.label, color = primaryText, fontWeight = FontWeight.SemiBold); Text(displayHaliMeoDate(item.date), color = secondaryText, style = MaterialTheme.typography.bodySmall) }
                            IconButton(onClick = { specialDates = specialDates.filterNot { it == item }; val prefs = ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE); saveHaliMeoSpecialDates(prefs, specialDates); val next = specialDates.firstOrNull(); prefs.edit().putString("special_date_label", next?.label.orEmpty()).putString("special_date", next?.date.orEmpty()).apply(); Toast.makeText(ctx, "Data speciale eliminata", Toast.LENGTH_SHORT).show() }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Elimina ${item.label}", tint = MaterialTheme.colorScheme.error) }
                        }
                    } }
                }
                Text("Promemoria locale alle 09:00 nel giorno scelto, se le notifiche sono abilitate.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        }

        if (selectedSettingsPage == null || selectedSettingsPage == "sync") {
        val syncCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(syncCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsSyncPress")
                
                .then(if (selectedSettingsPage == "sync") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .clickable(interactionSource = syncCardInteraction, indication = LocalIndication.current) { selectedSettingsPage = "sync" }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedSettingsPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.CloudSync, Color(0xFF27A99A))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("SINCRONIZZAZIONE", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedSettingsPage == null) Text("Backup e stato dei tuoi ricordi", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Sincronizzazione", tint = accentText)
                }
                }
                AnimatedVisibility(visible = selectedSettingsPage == "sync", enter = fadeIn(tween(90)), exit = fadeOut(tween(70))) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSyncSummary(
                    pendingSyncCount = pendingSyncCount,
                    lastSyncAt = lastSyncAt,
                    primaryText = primaryText,
                    secondaryText = secondaryText
                )
                SettingsSyncActions(
                    repo = repo,
                    activity = activity,
                    context = ctx,
                    accentText = accentText,
                    onSyncSuccess = { syncedAt ->
                        ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                            .edit().putLong("last_sync_at", syncedAt).apply()
                        lastSyncAtState.value = syncedAt
                    }
                )
                }
            }
        }

        }

        if (selectedSettingsPage == null || selectedSettingsPage == "appInfo") {
        val appInfoInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(appInfoInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsAppInfoPress")
                
                .then(if (selectedSettingsPage == "appInfo") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .clickable(interactionSource = appInfoInteraction, indication = LocalIndication.current) { selectedSettingsPage = "appInfo" }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedSettingsPage == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                        SettingsCategoryIcon(Icons.Default.Info, Color(0xFF399FC5))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("INFORMAZIONI APP", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("Dettagli di HaliMeo e della build installata", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("v${BuildConfig.VERSION_NAME}", color = accentText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Informazioni app", tint = accentText)
                }
                }
                AnimatedVisibility(visible = selectedSettingsPage == "appInfo", enter = HaliMeoMotion.sectionEnter(reduceAnimationsState.value), exit = HaliMeoMotion.sectionExit(reduceAnimationsState.value)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Developer", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                            Text("MatteoMeo", color = primaryText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Versione build", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                            Text("${BuildConfig.VERSION_CODE}", color = primaryText, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Canale", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                            Text(if (BuildConfig.DEBUG) "Debug" else "Alpha", color = primaryText, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("Package: ${BuildConfig.APPLICATION_ID}", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                        Text("Diario privato condiviso · Android API 37", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                        Box(Modifier.fillMaxWidth().bringIntoViewRequester(updateCenterRequester)) {
                            UpdateCenterCard(activity)
                        }
                    }
                }
            }
        }

        }

        if (isOwner == true && (selectedSettingsPage == null || selectedSettingsPage == "developer")) {
        Card(
            modifier = Modifier.fillMaxWidth()
                
                .then(if (isOwner == true && selectedSettingsPage == "developer") Modifier
                .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
                .drawPrismalGlass(
                    backdrop = settingsPrismalBackdrop,
                    shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(28.dp) },
                    effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(listOf(Color(0xFFC5D5F0).copy(alpha = 0.055f), settingsAccent.copy(alpha = 0.055f), Color(0xFF1D2A40).copy(alpha = 0.22f))))
                    }
                )
            else Modifier)
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.16f), Color(0xFF344762).copy(alpha = 0.25f), Color(0xFF202F49).copy(alpha = 0.38f))))
                .clickable { if (developerUnlocked) selectedSettingsPage = "developer" else { showDeveloperPinDialog = true; developerPin = ""; developerPinError = false } }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                        SettingsCategoryIcon(if (developerUnlocked) Icons.Default.Code else Icons.Default.Lock, Color(0xFF4DA879))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("OPZIONI SVILUPPATORE", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(if (developerUnlocked && selectedSettingsPage == "developer") "Pannello sviluppatore" else if (developerUnlocked) "Strumenti avanzati sbloccati" else "Strumenti avanzati e configurazione server", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(if (developerUnlocked) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Lock, contentDescription = null, tint = accentText)
                }
                AnimatedVisibility(visible = developerUnlocked && selectedSettingsPage == "developer", enter = HaliMeoMotion.sectionEnter(reduceAnimationsState.value), exit = HaliMeoMotion.sectionExit(reduceAnimationsState.value)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SERVER API", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("Server predefinito: ${ApiClient.baseUrl()}", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text("STRUMENTI", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = {
                                serverBusy = true
                                activity.lifecycleScope.launch {
                                    runCatching { repo.syncNow() }
                                        .onSuccess { developerStatus = "Richiesta di sincronizzazione completata." }
                                        .onFailure { developerStatus = "Sincronizzazione non riuscita: ${it.message ?: "errore"}" }
                                    serverBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !serverBusy,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Forza sincronizzazione")
                        }
                        OutlinedButton(
                            onClick = {
                                val report = "HaliMeo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nPackage: ${BuildConfig.APPLICATION_ID}\nServer: ${ApiClient.baseUrl()}\nRicordi locali: ${diaryEntries.size}\nIn attesa di sync: $pendingSyncCount"
                                ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Diagnostica HaliMeo", report))
                                Toast.makeText(ctx, "Diagnostica copiata", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Copia diagnostica")
                        }
                    }
                }
            }
        }

        }

        if (showDeveloperPinDialog) {
            AlertDialog(
                                shape = RoundedCornerShape(30.dp),
                containerColor = haliMeoPopupSurfaceColor(), titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onDismissRequest = { showDeveloperPinDialog = false; developerPin = "" },
                title = { Text("Opzioni sviluppatore") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Inserisci il PIN per sbloccare gli strumenti avanzati.")
                        OutlinedTextField(
                            value = developerPin,
                            onValueChange = { developerPin = it.filter(Char::isDigit).take(4); developerPinError = false },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("PIN") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            isError = developerPinError,
                            shape = RoundedCornerShape(22.dp)
                        ,
                        colors = haliMeoTextFieldColors())
                        if (developerPinError) Text("PIN non corretto.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (developerPin == "0802") {
                            developerUnlocked = true
                            selectedSettingsPage = "developer"
                            showDeveloperPinDialog = false
                            developerPin = ""
                        } else developerPinError = true
                    }) { Text("Sblocca") }
                },
                dismissButton = { TextButton(onClick = { showDeveloperPinDialog = false; developerPin = "" }) { Text("Annulla") } }
            )
        }

    }
}

}
}
