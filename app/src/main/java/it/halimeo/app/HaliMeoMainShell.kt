package it.halimeo.app

import it.halimeo.app.feature.auth.AuthScreen
import it.halimeo.app.feature.auth.InviteActivationScreen
import it.halimeo.app.feature.trips.MissionScreen
import it.halimeo.app.feature.trips.TripsScreen
import it.halimeo.app.feature.settings.SettingsScreen
import it.halimeo.app.feature.settings.SettingsScreenState
import it.halimeo.app.feature.settings.SettingsScreenVisuals
import it.halimeo.app.ui.components.navigation.FloatingNavItem
import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*
import it.halimeo.app.ui.backgrounds.*
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.semantics.contentDescription
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun HaliMeoMainShell(
    activity: ComponentActivity,
    ctx: android.content.Context,
    session: SessionStore,
    repo: DiaryRepository,
    displayName: String,
    currentUserId: String,
    focusUpdater: Boolean,
    onUpdaterFocused: () -> Unit,
    onLogout: () -> Unit
) {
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
        containerColor=Color.Transparent,topBar = {
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(48.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    when {
                        currentRoute?.startsWith("memory/") == true -> "Ricordo"
                        currentRoute == "tripMonaco" -> "Missione Monaco"
                        pagerState.currentPage == 0 -> "Diario"
                        pagerState.currentPage == 1 -> "Viaggi"
                        else -> "Impostazioni"
                    },
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = (-0.55).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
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
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .clickable(enabled = !syncInProgress, onClick = { syncDiary() }),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                    )
                ) {
                    Row(
                        Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            statusIcon,
                            contentDescription = null,
                            tint = if (syncFailed) Color(0xFFFFC36B) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            statusLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Esci",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }, bottomBar = {}, floatingActionButton = {}, content = { padding ->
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
                            onUpdaterFocused = { onUpdaterFocused() },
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
                            ),
                            appVersionName = BuildConfig.VERSION_NAME,
                            appVersionCode = BuildConfig.VERSION_CODE,
                            appDebug = BuildConfig.DEBUG,
                            appPackageName = BuildConfig.APPLICATION_ID,
                            googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
                            launcherIconResources = mapOf(
                                "ocean" to R.mipmap.ic_launcher,
                                "pearl" to R.mipmap.ic_launcher_pearl,
                                "graphite" to R.mipmap.ic_launcher_graphite,
                                "aurora" to R.mipmap.ic_launcher_aurora,
                                "lavender" to R.mipmap.ic_launcher_lavender,
                                "mint" to R.mipmap.ic_launcher_mint,
                                "rose" to R.mipmap.ic_launcher_rose,
                                "orchid" to R.mipmap.ic_launcher_orchid,
                                "starlight" to R.mipmap.ic_launcher_starlight
                            ),
                            onFacebookLogin = { onToken, onCancel, onError ->
                                val host = activity as? MainActivity
                                if (host == null) onError("Accesso Facebook non disponibile.")
                                else host.startFacebookLogin(onToken, onCancel, onError)
                            },
                            scheduleReminder = { reminderContext, label, date ->
                                scheduleSpecialDateReminder(reminderContext, label, date)
                            }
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
    HaliMeoNavigationControls(
        useNavigationRail = useNavigationRail,
        currentRoute = currentRoute,
        primaryTab = primaryTab,
        pagerState = pagerState,
        navigationHaze = navigationHaze,
        navigationGlassStyle = navigationGlassStyle,
        reduceAnimations = reduceAnimationsState.value,
        navigationFeedbackView = navigationFeedbackView,
        onSelectPrimaryTab = ::selectPrimaryTab,
        onCreateMemory = { editing = null; nav.navigate("edit") }
    )
    }
}
