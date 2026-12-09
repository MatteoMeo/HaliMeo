package it.halimeo.app.feature.diary

import it.halimeo.app.core.time.*
import it.halimeo.app.ui.backgrounds.*
import android.webkit.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.first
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
    textFieldColors: TextFieldColors,
    profilePhotoRefresh: Int = 0
) {
    val socialDialogs = remember { DiarySocialDialogState() }
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var showCalendar by remember { mutableStateOf(false) }
    val calendarState = rememberDatePickerState()
    var expandedEntryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var socialEntries by socialDialogs.socialEntries
    var commentsEntry by socialDialogs.commentsEntry
    var comments by socialDialogs.comments
    var commentDraft by socialDialogs.commentDraft
    var commentsBusy by socialDialogs.commentsBusy
    var currentUserId by remember { mutableStateOf("") }
    var albumEntry by socialDialogs.albumEntry
    var albums by socialDialogs.albums
    var albumTitle by socialDialogs.albumTitle
    var albumBusy by socialDialogs.albumBusy
    var albumsBrowserOpen by socialDialogs.albumsBrowserOpen
    var albumBrowserTitle by socialDialogs.albumBrowserTitle
    var selectedAlbum by socialDialogs.selectedAlbum
    var albumDetail by socialDialogs.albumDetail
    var albumDetailBusy by socialDialogs.albumDetailBusy
    val storyState = remember { DiaryStoryInteractionState() }
    var storyIndex by storyState.storyIndex
    var coverPickerTarget by storyState.coverPickerTarget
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                        diaryHighlightsItem(
                            photoHighlights = photoHighlights,
                            diaryPhotoSet = diaryPhotoSet,
                            highlightCoverOverrides = highlightCoverOverrides,
                            onOpenStory = { storyState.storyIndex.intValue = it },
                            onChooseCover = { storyState.coverPickerTarget.value = it }
                        )
                        diaryHistoryItem(
                            memoriesToday = memoriesToday,
                            strongSurfaceColor = strongSurfaceColor,
                            edgeColor = edgeColor,
                            onOpenMemory = onOpenMemory
                        )
                    }
                    itemsIndexed(filtered, key = { _, entry -> entry.id }, contentType = { _, _ -> "diary_entry" }) { _, entry ->
                        val expanded = entry.id in expandedEntryIds
                        val accent = MaterialTheme.colorScheme.primary
                        val entryPhoto = diaryPhotoSet[entry.id]
                        val social = socialEntries[entry.id]
                        val authorId = social?.authorId?.takeIf { it.isNotBlank() } ?: currentUserId
                        val authorAvatar by produceState<android.graphics.Bitmap?>(
                            initialValue = null, authorId, repo, profilePhotoRefresh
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
    DiarySocialDialogs(
        state = socialDialogs,
        entries = entries,
        repo = repo,
        onOpenMemory = onOpenMemory,
        currentUserId = currentUserId,
        surfaceColor = surfaceColor,
        popupSurfaceColor = popupSurfaceColor,
        textFieldColors = textFieldColors
    )



        DiaryStoryOverlays(
        state = storyState,
        entries = entries,
        photoHighlights = photoHighlights,
        diaryPhotoSet = diaryPhotoSet,
        highlightCoverOverrides = highlightCoverOverrides,
        popupSurfaceColor = popupSurfaceColor,
        onOpenMemory = onOpenMemory
    )

}
