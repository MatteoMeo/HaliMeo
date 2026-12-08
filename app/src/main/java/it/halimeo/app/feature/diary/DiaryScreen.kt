package it.halimeo.app.feature.diary

import it.halimeo.app.feature.auth.requestGoogleCredential
import it.halimeo.app.feature.auth.authTextFieldColors
import it.halimeo.app.feature.auth.haliMeoAuthBackdrop
import it.halimeo.app.feature.auth.InviteActivationScreen
import it.halimeo.app.feature.trips.MissionScreen
import it.halimeo.app.feature.trips.TripsScreen
import it.halimeo.app.feature.settings.SettingsSyncSummary
import it.halimeo.app.feature.settings.SettingsRouteHeader
import it.halimeo.app.feature.settings.SettingsSyncActions
import it.halimeo.app.feature.auth.SocialAuthButton
import it.halimeo.app.core.platform.applyLauncherIcon
import it.halimeo.app.core.settings.readBackgroundBrightness
import it.halimeo.app.ui.components.navigation.FloatingNavItem
import it.halimeo.app.core.time.*
import it.halimeo.app.ui.components.SettingsCategoryIcon
import it.halimeo.app.ui.backgrounds.*
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.SurfaceProfile
import androidx.compose.ui.graphics.compositeOver
import androidx.credentials.exceptions.GetCredentialException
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.animation.core.Easing
import it.halimeo.app.HaliMeoMotion

@Composable
internal fun DiaryScreen(
    entries: List<DiaryEntry>,
    repo: DiaryRepository,
    onOpenMemory: (DiaryEntry) -> Unit,
    reduceAnimations: Boolean,
    dark: Boolean,
    motionEasing: androidx.compose.animation.core.Easing,
    edgeColor: Color,
    surfaceColor: Color,
    strongSurfaceColor: Color,
    popupSurfaceColor: Color,
    textFieldColors: TextFieldColors
) {
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showCalendar by remember { mutableStateOf(false) }
    val calendarState = rememberDatePickerState()
    var expandedEntryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var socialEntries by remember { mutableStateOf<Map<String, it.halimeo.app.network.SocialFeedEntry>>(emptyMap()) }
    var commentsEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var comments by remember { mutableStateOf<List<it.halimeo.app.network.SocialComment>>(emptyList()) }
    var commentDraft by remember { mutableStateOf("") }
    var commentsBusy by remember { mutableStateOf(false) }
    var currentUserId by remember { mutableStateOf("") }
    var albumEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var albums by remember { mutableStateOf<List<it.halimeo.app.network.SocialAlbum>>(emptyList()) }
    var albumTitle by remember { mutableStateOf("") }
    var albumBusy by remember { mutableStateOf(false) }
    var albumsBrowserOpen by remember { mutableStateOf(false) }
    var albumBrowserTitle by remember { mutableStateOf("") }
    var selectedAlbum by remember { mutableStateOf<it.halimeo.app.network.SocialAlbum?>(null) }
    var albumDetail by remember { mutableStateOf<it.halimeo.app.network.SocialAlbumDetail?>(null) }
    var albumDetailBusy by remember { mutableStateOf(false) }
    var storyIndex by remember { mutableIntStateOf(-1) }
    var coverPickerTarget by remember { mutableStateOf<String?>(null) }
    val coverPrefsContext = LocalContext.current
    val highlightCoverOverrides = remember {
        androidx.compose.runtime.mutableStateMapOf<String, String>().apply {
            coverPrefsContext.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                .getStringSet("halimeo_highlight_covers", emptySet()).orEmpty().forEach { value ->
                    val parts = value.split("|", limit = 2)
                    if (parts.size == 2) put(parts[0], parts[1])
                }
        }
    }
    val socialScope = rememberCoroutineScope()
    LaunchedEffect(Unit) { currentUserId = repo.currentUserId() }
    LaunchedEffect(entries.map { it.updatedAt }) {
        val localFeed = runCatching { repo.loadLocalSocialFeed().associateBy { it.id } }.getOrDefault(emptyMap())
        val remoteFeed = runCatching { repo.loadSocialFeed().entries.associateBy { it.id } }.getOrNull()
        socialEntries = if (remoteFeed != null) localFeed + remoteFeed else localFeed
    }
    val diaryHaze = rememberHazeState()
    val diaryGlassTint = surfaceColor
    val diaryGlassStyleBackground = MaterialTheme.colorScheme.surface
    val diaryGlassStyle = remember(diaryGlassTint) {
        HazeBlurStyle {
            backgroundColor(diaryGlassStyleBackground.copy(alpha = 0.68f))
            colorEffects(listOf(HazeColorEffect.tint(diaryGlassTint.copy(alpha = 0.24f))))
            fallbackColorEffect(HazeColorEffect.tint(diaryGlassTint.copy(alpha = 0.46f)))
        }
    }
    val diaryContext = LocalContext.current
    val highlightsTitle = "Highlights"
    val feedbackView = LocalView.current
    val listState = rememberLazyListState()

    // Keep the complete photo set outside LazyColumn item composition. Lazy items are
    // disposed when scrolled off-screen; decoding inside each item caused repeated
    // downloads and visible image/card height changes on every scroll.
    var diaryPhotoSet by remember { mutableStateOf<Map<String, android.graphics.Bitmap>>(emptyMap()) }
    val photoBatchKey = remember(entries) { entries.map { it.id to it.photoUri } }
    LaunchedEffect(photoBatchKey) {
        val wanted = entries.filter { !it.photoUri.isNullOrBlank() }
        val wantedIds = wanted.mapTo(mutableSetOf()) { it.id }
        val nextPhotos = diaryPhotoSet.filterKeys { it in wantedIds }.toMutableMap()
        val missing = wanted.filter { entry ->
            val cached = nextPhotos[entry.id]
            cached == null
        }
        if (missing.isNotEmpty()) {
            val semaphore = kotlinx.coroutines.sync.Semaphore(permits = 2)
            val decoded = kotlinx.coroutines.coroutineScope {
                missing.map { entry ->
                    async {
                        semaphore.withPermit {
                            entry.id to decodeDiaryPhoto(
                                diaryContext,
                                entry.id,
                                entry.photoUri,
                                maxDimension = 1080,
                                repo = repo
                            )
                        }
                    }
                }.awaitAll()
            }
            decoded.forEach { (id, bitmap) -> if (bitmap != null) nextPhotos[id] = bitmap }
        }
        // Publish one completed batch, not one card at a time. Existing images stay
        // visible while newly added/changed photos are being fetched.
        diaryPhotoSet = nextPhotos
    }
    // Cache diary header data and parsed special dates instead of recomputing them
    // whenever Compose recomposes the LazyColumn.
    val memoriesToday = remember(entries) {
        val today = java.time.LocalDate.now()
        entries.mapNotNull { entry ->
            parseHaliMeoDate(entry.memoryDate)?.takeIf { it.year < today.year && it.monthValue == today.monthValue && it.dayOfMonth == today.dayOfMonth }?.let { entry to it }
        }.sortedByDescending { it.second }.map { it.first }
    }
    val photoHighlights = remember(entries) {
        entries.filter { !it.photoUri.isNullOrBlank() }
            .sortedByDescending { parseHaliMeoDate(it.memoryDate) ?: java.time.LocalDate.MIN }
            .take(12)
    }
    val upcomingSpecial = remember(entries) {
        val prefs = diaryContext.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
        readHaliMeoSpecialDates(prefs).mapNotNull { item ->
            parseHaliMeoDate(item.date)?.let { date ->
                val today = java.time.LocalDate.now()
                var next = date.withYear(today.year)
                if (next.isBefore(today)) next = next.plusYears(1)
                Triple(item, next, java.time.temporal.ChronoUnit.DAYS.between(today, next))
            }
        }.minByOrNull { it.third }
    }
    var headerCollapsed by remember { mutableStateOf(false) }
    // Collapse only after the list has actually moved; expand only when returning
    // close to the top. This hysteresis prevents tiny finger movements from toggling
    // the large header repeatedly and keeps layout/visibility animations off the hot path.
    val density = androidx.compose.ui.platform.LocalDensity.current
    LaunchedEffect(listState, density) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (firstIndex, firstOffset) ->
            val offsetDp = with(density) { firstOffset.toDp().value }
            val shouldCollapse = firstIndex > 0 || offsetDp > 52f
            val shouldExpand = firstIndex == 0 && offsetDp < 10f
            if (shouldCollapse && !headerCollapsed) headerCollapsed = true
            else if (shouldExpand && headerCollapsed) headerCollapsed = false
        }
    }
    // Scale the title in the draw phase rather than animating fontSize, which
    // repeatedly measures the header while the diary is scrolling.
    val headerTitleScale by animateFloatAsState(
        targetValue = if (headerCollapsed) 0.76f else 1f,
        animationSpec = if (reduceAnimations) tween(0) else tween(90, easing = motionEasing),
        label = "diaryHeaderTitleScale"
    )
    val filtered = remember(entries, query, selectedDate) {
        entries.asSequence().filter { entry ->
            (entry.title.contains(query, true) || entry.body.contains(query, true)) &&
                (selectedDate == null || entry.memoryDate == selectedDate)
        }.sortedByDescending { parseHaliMeoDate(it.memoryDate) ?: java.time.LocalDate.MIN }.toList()
    }

    if (showCalendar) {
        DatePickerDialog(
                        onDismissRequest = { showCalendar = false },
            confirmButton = { TextButton(onClick = { selectedDate = calendarState.selectedDateMillis?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString() }; showCalendar = false }) { Text("Filtra") } },
            dismissButton = { TextButton(onClick = { showCalendar = false }) { Text("Annulla") } },
            colors = DatePickerDefaults.colors(containerColor = popupSurfaceColor)
        ) {
            DatePicker(
                state = calendarState,
                colors = DatePickerDefaults.colors(
                    containerColor = popupSurfaceColor,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    yearContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    currentYearContentColor = MaterialTheme.colorScheme.primary,
                    selectedYearContainerColor = MaterialTheme.colorScheme.primary,
                    selectedYearContentColor = MaterialTheme.colorScheme.onPrimary,
                    dayContentColor = MaterialTheme.colorScheme.onSurface,
                    disabledDayContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                    disabledSelectedDayContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                    dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSurface,
                    dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            )
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(if (headerCollapsed) 2.dp else 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Il vostro diario",
                    modifier = Modifier.graphicsLayer {
                        scaleX = headerTitleScale
                        scaleY = headerTitleScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 33.sp, letterSpacing = (-0.9).sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "I momenti che volete tenere vicini.",
                    modifier = Modifier.height(if (headerCollapsed) 0.dp else 22.dp).graphicsLayer {
                        alpha = if (headerCollapsed) 0f else 1f
                        translationY = if (headerCollapsed) -4.dp.toPx() else 0f
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            calendarState.selectedDateMillis = selectedDate?.let { runCatching { java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() }
                            showCalendar = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Filtra per data", modifier = Modifier.size(19.dp), tint = if (selectedDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary)
                    }
                }
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            albumsBrowserOpen = true
                            albumBusy = true
                            socialScope.launch {
                                albums = runCatching { repo.loadAlbums().albums }.getOrDefault(emptyList())
                                albumBusy = false
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.CollectionsBookmark, contentDescription = "Apri album", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    }
                }
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) query = ""
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (searchExpanded) "Chiudi ricerca" else "Cerca ricordi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = searchExpanded,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140))
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth()
                    .hazeBlur(HazeInput.Sources(diaryHaze), diaryGlassStyle)
                    .graphicsLayer { shape = RoundedCornerShape(22.dp); clip = true }
                    .clip(RoundedCornerShape(22.dp)),
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                placeholder = { Text("Cerca un ricordo…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cerca") },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancella ricerca")
                        }
                    }
                },
                colors = textFieldColors
            )
        }
        Spacer(Modifier.height(12.dp))
        AnimatedVisibility(visible = selectedDate != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = { selectedDate = null }, label = { Text("Data: ${selectedDate?.let(::displayHaliMeoDate)} · Rimuovi filtro") }, leadingIcon = { Icon(Icons.Default.Event, contentDescription = null) }, trailingIcon = { Icon(Icons.Default.Close, contentDescription = null) })
            }
        }
        when {
            entries.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).border(1.dp, edgeColor, RoundedCornerShape(32.dp)),
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(containerColor = strongSurfaceColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(18.dp).size(32.dp)
                                )
                            }
                            Text(
                                "La vostra storia comincia qui",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Salvate il primo momento speciale. I ricordi vengono conservati sul dispositivo e sincronizzati quando possibile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            filtered.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SearchOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text("Nessun ricordo trovato", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text("Prova con un'altra parola.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
                ) {
                    if (query.isBlank()) {
                        if (photoHighlights.isNotEmpty()) {
                            item(key = "memory_highlights") {
                                Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                                    Text("Highlights", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    androidx.compose.foundation.lazy.LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        itemsIndexed(photoHighlights, key = { _, item -> item.id }) { index, highlight ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
                                                val coverId = highlightCoverOverrides[highlight.id] ?: highlight.id
                                                val storyBitmap = diaryPhotoSet[coverId] ?: diaryPhotoSet[highlight.id]
                                                Box(
                                                    Modifier.size(66.dp).pointerInput(highlight.id) {
                                                        detectTapGestures(
                                                            onTap = { storyIndex = index },
                                                            onLongPress = { coverPickerTarget = highlight.id }
                                                        )
                                                    },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        Modifier.fillMaxSize().clip(CircleShape)
                                                            .background(Brush.sweepGradient(listOf(
                                                                MaterialTheme.colorScheme.primary,
                                                                MaterialTheme.colorScheme.tertiary,
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                                                MaterialTheme.colorScheme.primary
                                                            )))
                                                            .padding(3.dp)
                                                    ) {
                                                        Box(Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surface)) {
                                                            if (storyBitmap != null) Image(
                                                                bitmap = storyBitmap.asImageBitmap(),
                                                                contentDescription = "Apri ${highlight.title}",
                                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                                contentScale = ContentScale.Crop
                                                            ) else Icon(Icons.Default.Photo, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp).align(Alignment.Center))
                                                        }
                                                    }
                                                    if (highlightCoverOverrides.containsKey(highlight.id)) {
                                                        Box(Modifier.align(Alignment.BottomEnd).size(19.dp).clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary).border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                                            contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Default.Edit, contentDescription = "Copertina personalizzata", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(10.dp))
                                                        }
                                                    }
                                                }
                                                Text(highlight.title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }                                   }
                                }
                            }
                        }
                        if (memoriesToday.isNotEmpty()) {
                            item(key = "today_in_history") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text("Oggi nella vostra storia", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    memoriesToday.forEach { memory ->
                                        Surface(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { onOpenMemory(memory) },
                                            shape = RoundedCornerShape(18.dp), color = strongSurfaceColor,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, edgeColor)
                                        ) {
                                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(memory.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(displayHaliMeoDate(memory.memoryDate), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    itemsIndexed(filtered, key = { _, entry -> entry.id }, contentType = { _, _ -> "diary_entry" }) { _, entry ->
                        val expanded = entry.id in expandedEntryIds
                        val accent = MaterialTheme.colorScheme.primary
                        val entryPhoto = diaryPhotoSet[entry.id]
                        val social = socialEntries[entry.id]
                        val authorId = social?.authorId?.takeIf { it.isNotBlank() } ?: currentUserId
                        val authorAvatar by produceState<android.graphics.Bitmap?>(
                            initialValue = null, authorId, repo, profilePhotoRefreshState.value
                        ) {
                            value = if (authorId.isBlank()) null else runCatching {
                                repo.loadProfilePhotoBytes(authorId)?.let { bytes ->
                                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }
                            }.getOrNull()
                        }
                        SocialMemoryPost(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(150, easing = motionEasing),
                                fadeOutSpec = tween(110, easing = motionEasing),
                                placementSpec = HaliMeoMotion.listSpring()
                            ),
                            reduceAnimations = reduceAnimations,
                            dark = dark,
                            surfaceColor = surfaceColor,
                            strongSurfaceColor = strongSurfaceColor,
                            entry = entry,
                            authorName = social?.authorName ?: "Diario condiviso",
                            authorAvatar = authorAvatar,
                            photo = entryPhoto,
                            expanded = expanded,
                            likeCount = social?.likeCount ?: 0,
                            likedByMe = social?.likedByMe ?: false,
                            commentCount = social?.commentCount ?: 0,
                            latestComments = social?.comments.orEmpty(),
                            socialEnabled = entry.syncState == "SYNCED",
                            onToggleLike = {
                                val currentSocial = socialEntries[entry.id] ?: it.halimeo.app.network.SocialFeedEntry(
                                    id = entry.id, title = entry.title, body = entry.body, category = entry.category,
                                    memoryDate = entry.memoryDate, createdAt = entry.createdAt, updatedAt = entry.updatedAt,
                                    authorId = currentUserId, authorName = "Tu", likeCount = 0, likedByMe = false
                                )
                                val wasLiked = currentSocial.likedByMe
                                val optimistic = currentSocial.copy(
                                    likeCount = (currentSocial.likeCount + if (wasLiked) -1 else 1).coerceAtLeast(0),
                                    likedByMe = !wasLiked
                                )
                                socialEntries = socialEntries + (entry.id to optimistic)
                                socialScope.launch {
                                    runCatching { repo.setEntryLiked(entry.id, !wasLiked) }
                                        .onFailure { socialEntries = socialEntries + (entry.id to currentSocial) }
                                        .onSuccess { runCatching { repo.loadSocialFeed().entries.associateBy { it.id } }.onSuccess { socialEntries = it } }
                                }
                            },
                            onComments = {
                                commentsEntry = entry
                                commentsBusy = true
                                socialScope.launch {
                                    comments = runCatching { repo.loadEntryComments(entry.id) }.getOrDefault(emptyList())
                                    commentsBusy = false
                                }
                            },
                            onAddToAlbum = {
                                albumEntry = entry
                                albumBusy = true
                                socialScope.launch {
                                    albums = runCatching { repo.loadAlbums().albums }.getOrDefault(emptyList())
                                    albumBusy = false
                                }
                            },
                            onOpen = { onOpenMemory(entry) },
                        )
                    }
                }
            }
        }
    }
    }
    if (albumEntry != null) {
        AlertDialog(
                        shape = RoundedCornerShape(30.dp),
            containerColor = popupSurfaceColor, titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onDismissRequest = { albumEntry = null },
            title = { Text("Aggiungi a un album") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (albumBusy) CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    else if (albums.isEmpty()) Text("Non avete ancora creato album.")
                    else albums.forEach { album ->
                        TextButton(onClick = {
                            val target = albumEntry ?: return@TextButton
                            albumBusy = true
                            socialScope.launch {
                                runCatching { repo.addEntryToAlbum(album.id, target.id) }
                                albumBusy = false
                                albumEntry = null
                            }
                        }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CollectionsBookmark, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(album.title, fontWeight = FontWeight.SemiBold)
                                    Text("${album.entryCount} ricordi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(value = albumTitle, onValueChange = { albumTitle = it.take(100) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nome del nuovo album") }, singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = textFieldColors)
                }
            },
            confirmButton = {
                TextButton(enabled = albumTitle.isNotBlank() && !albumBusy, onClick = {
                    val target = albumEntry ?: return@TextButton
                    albumBusy = true
                    socialScope.launch {
                        runCatching { repo.createAlbum(albumTitle.trim()) }
                            .onSuccess { repo.addEntryToAlbum(it.id, target.id); albumTitle = "" }
                        albumBusy = false
                        albumEntry = null
                    }
                }) { Text("Crea e aggiungi") }
            },
            dismissButton = { TextButton(onClick = { albumEntry = null }) { Text("Chiudi") } }
        )
    }
    if (albumsBrowserOpen) {
        AlertDialog(
                        shape = RoundedCornerShape(30.dp),
            containerColor = popupSurfaceColor, titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onDismissRequest = { albumsBrowserOpen = false },
            title = { Text("I vostri album") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 430.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = albumBrowserTitle,
                        onValueChange = { albumBrowserTitle = it.take(100) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Crea un album") },
                        singleLine = true
                    ,
                        shape = RoundedCornerShape(22.dp),
                        colors = textFieldColors)
                    if (albumBusy) CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    else if (albums.isEmpty()) Text("Ancora nessun album. Create il primo per raccogliere i vostri momenti.")
                    else Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        albums.forEach { album ->
                            TextButton(onClick = {
                                selectedAlbum = album
                                albumsBrowserOpen = false
                                albumDetailBusy = true
                                socialScope.launch {
                                    albumDetail = runCatching { repo.loadAlbum(album.id) }.getOrNull()
                                    albumDetailBusy = false
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CollectionsBookmark, contentDescription = null)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(album.title, fontWeight = FontWeight.SemiBold)
                                        Text("${album.entryCount} ricordi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = albumBrowserTitle.isNotBlank() && !albumBusy, onClick = {
                    albumBusy = true
                    socialScope.launch {
                        runCatching { repo.createAlbum(albumBrowserTitle.trim()) }
                            .onSuccess { created ->
                                albumBrowserTitle = ""
                                albums = runCatching { repo.loadAlbums().albums }.getOrDefault(albums + created)
                            }
                        albumBusy = false
                    }
                }) { Text("Crea album") }
            },
            dismissButton = { TextButton(onClick = { albumsBrowserOpen = false }) { Text("Chiudi") } }
        )
    }
    if (selectedAlbum != null) {
        AlertDialog(
                        shape = RoundedCornerShape(30.dp),
            containerColor = popupSurfaceColor, titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onDismissRequest = { selectedAlbum = null; albumDetail = null },
            title = { Text(albumDetail?.title ?: selectedAlbum?.title ?: "Album") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (albumDetailBusy) CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    else if (albumDetail == null) Text("Impossibile caricare questo album. Controllate la connessione e riprovate.")
                    else if (albumDetail!!.entries.isEmpty()) Text("Questo album è ancora vuoto.")
                    else Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        albumDetail!!.entries.forEach { item ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(surfaceColor).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable {
                                    entries.firstOrNull { it.id == item.id }?.let(onOpenMemory)
                                    selectedAlbum = null
                                    albumDetail = null
                                }) {
                                    Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("${item.authorName} · ${displayHaliMeoDate(item.memoryDate)}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = {
                                    val target = selectedAlbum ?: return@IconButton
                                    albumDetailBusy = true
                                    socialScope.launch {
                                        runCatching { repo.removeEntryFromAlbum(target.id, item.id) }
                                        albumDetail = runCatching { repo.loadAlbum(target.id) }.getOrNull()
                                        albums = runCatching { repo.loadAlbums().albums }.getOrDefault(albums)
                                        albumDetailBusy = false
                                    }
                                }) {
                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Rimuovi dall'album", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedAlbum = null; albumDetail = null }) { Text("Fatto") } }
        )
    }
    if (commentsEntry != null) {
        AlertDialog(
                        shape = RoundedCornerShape(30.dp),
            containerColor = popupSurfaceColor, titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onDismissRequest = { commentsEntry = null },
            title = { Text("Commenti") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (commentsBusy) CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    else if (comments.isEmpty()) Text("Ancora nessun commento. Inizia tu!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        comments.forEach { comment ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(surfaceColor).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(comment.authorName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                    Text(comment.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                if (comment.userId == currentUserId) {
                                    IconButton(onClick = {
                                        val target = commentsEntry ?: return@IconButton
                                        comments = comments.filterNot { it.id == comment.id }
                                        socialScope.launch {
                                            runCatching { repo.deleteEntryComment(target.id, comment.id) }
                                            val existing = socialEntries[target.id]
                                            if (existing != null) socialEntries = socialEntries + (target.id to existing.copy(
                                                commentCount = (existing.commentCount - 1).coerceAtLeast(0),
                                                comments = existing.comments.filterNot { it.id == comment.id }
                                            ))
                                        }
                                    }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Elimina commento", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = commentDraft, onValueChange = { commentDraft = it.take(4000) },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Scrivi un commento") }, maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        colors = textFieldColors)
                }
            },
            confirmButton = {
                TextButton(enabled = commentDraft.isNotBlank() && !commentsBusy, onClick = {
                    val target = commentsEntry ?: return@TextButton
                    val draft = commentDraft.trim()
                    commentsBusy = true
                    socialScope.launch {
                        runCatching { repo.addEntryComment(target.id, draft) }
                            .onSuccess { response ->
                                comments = comments + it.halimeo.app.network.SocialComment(
                                    id = response.id,
                                    body = response.body,
                                    userId = response.userId,
                                    authorName = response.authorName,
                                    createdAt = response.createdAt,
                                    updatedAt = response.updatedAt
                                )
                                commentDraft = ""
                                val existing = socialEntries[target.id]
                                if (existing != null) {
                                    val appended = it.halimeo.app.network.SocialComment(
                                        id = response.id, body = response.body, userId = response.userId,
                                        authorName = response.authorName, createdAt = response.createdAt, updatedAt = response.updatedAt
                                    )
                                    socialEntries = socialEntries + (target.id to existing.copy(
                                        commentCount = existing.commentCount + 1,
                                        comments = existing.comments + appended
                                    ))
                                }
                            }
                        commentsBusy = false
                    }
                }) { Text("Invia") }
            },
            dismissButton = { TextButton(onClick = { commentsEntry = null }) { Text("Chiudi") } }
        )
    }

    // Full-screen private story viewer. Tap either side of the photo to move between memories.
    if (storyIndex in photoHighlights.indices) {
        val story = photoHighlights[storyIndex]
        val storyBitmap = diaryPhotoSet[highlightCoverOverrides[story.id] ?: story.id] ?: diaryPhotoSet[story.id]
        Dialog(
            onDismissRequest = { storyIndex = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color(0xFF080A10))) {
                if (storyBitmap != null) {
                    Image(
                        bitmap = storyBitmap.asImageBitmap(),
                        contentDescription = story.title,
                        modifier = Modifier.fillMaxSize().pointerInput(storyIndex, photoHighlights.size) {
                            detectTapGestures { tap ->
                                if (tap.x < size.width * 0.34f) storyIndex = (storyIndex - 1).coerceAtLeast(0)
                                else storyIndex = (storyIndex + 1).coerceAtMost(photoHighlights.lastIndex)
                            }
                        },
                        contentScale = ContentScale.Fit
                    )
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.58f),
                                0.18f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                )
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        photoHighlights.forEachIndexed { index, _ ->
                            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = if (index <= storyIndex) 0.96f else 0.34f)))
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("I vostri Highlights", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(displayHaliMeoDate(story.memoryDate), color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { storyIndex = -1 }) {
                            Icon(Icons.Default.Close, contentDescription = "Chiudi Highlights", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(story.title, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (story.body.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(story.body, color = Color.White.copy(alpha = 0.86f), style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { storyIndex = -1; onOpenMemory(story) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text("Apri ricordo")
                        Spacer(Modifier.width(7.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }

    // Long-press a Highlight to choose a different cover from the photos already in the diary.
    if (coverPickerTarget != null) {
        val targetId = coverPickerTarget!!
        val target = photoHighlights.firstOrNull { it.id == targetId }
        AlertDialog(
            onDismissRequest = { coverPickerTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = popupSurfaceColor,
            title = { Text("Copertina Highlight") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Scegli una foto del vostro diario come copertina. La fotografia originale del ricordo non verrà modificata.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        highlightCoverOverrides.remove(targetId)
                        val prefs = coverPrefsContext.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                        prefs.edit().putStringSet("halimeo_highlight_covers", highlightCoverOverrides.entries.map { "${it.key}|${it.value}" }.toSet()).apply()
                        coverPickerTarget = null
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ripristina copertina originale", modifier = Modifier.fillMaxWidth())
                    }
                    entries.filter { !it.photoUri.isNullOrBlank() && it.id != targetId }.forEach { candidate ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                highlightCoverOverrides[targetId] = candidate.id
                                val prefs = coverPrefsContext.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                prefs.edit().putStringSet("halimeo_highlight_covers", highlightCoverOverrides.entries.map { "${it.key}|${it.value}" }.toSet()).apply()
                                coverPickerTarget = null
                            }.padding(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val coverBitmap = diaryPhotoSet[candidate.id]
                            if (coverBitmap != null) Image(coverBitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(11.dp)), contentScale = ContentScale.Crop)
                            else Box(Modifier.size(48.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Photo, contentDescription = null)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(candidate.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(displayHaliMeoDate(candidate.memoryDate), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { coverPickerTarget = null }) { Text("Fine") } }
        )
    }
}
