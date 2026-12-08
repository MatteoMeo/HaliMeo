package it.halimeo.app



import it.halimeo.app.feature.auth.AuthScreen
import it.halimeo.app.feature.auth.InviteActivationScreen

import it.halimeo.app.feature.trips.MissionScreen

import it.halimeo.app.feature.trips.TripsScreen

import it.halimeo.app.feature.settings.SettingsScreen
import it.halimeo.app.feature.settings.SettingsScreenState
import it.halimeo.app.feature.settings.SettingsScreenVisuals

import it.halimeo.app.core.settings.readBackgroundBrightness

import it.halimeo.app.ui.components.navigation.FloatingNavItem

import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*

import it.halimeo.app.ui.backgrounds.*

import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.setContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                            textFieldColors = haliMeoTextFieldColors(),
                            profilePhotoRefresh = profilePhotoRefreshState.value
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
                            onUpdaterFocused = { focusUpdater = false },
                            sharedState = SettingsScreenState(
                                backgroundColor = customBackgroundColorState,
                                backgroundUri = customBackgroundUriState,
                                backgroundBlur = backgroundBlurState,
                                backgroundOverlay = backgroundOverlayState,
                                backgroundBrightness = backgroundBrightnessState,
                                ambientLight = ambientLightState,
                                reduceAnimations = reduceAnimationsState,
                                reduceStaticEffects = reduceStaticEffectsState,
                                lastSyncAt = lastSyncAtState,
                                profilePhotoRefresh = profilePhotoRefreshState
                            ),
                            visuals = SettingsScreenVisuals(
                                dark = isHaliMeoDark(),
                                motionEasing = OneUiMotionEasing,
                                edgeColor = frostedEdgeColor(),
                                surfaceColor = frostedSurfaceColor(),
                                strongSurfaceColor = frostedSurfaceStrongColor(),
                                popupSurfaceColor = haliMeoPopupSurfaceColor(),
                                textFieldColors = haliMeoTextFieldColors()
                            )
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

