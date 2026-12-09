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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun HaliMeoRoot() {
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
