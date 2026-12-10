package it.halimeo.app.feature.diary

import it.halimeo.app.data.DiaryEntry
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.network.SocialAlbum
import it.halimeo.app.network.SocialAlbumDetail
import it.halimeo.app.network.SocialComment
import it.halimeo.app.network.SocialFeedEntry
import it.halimeo.app.core.time.displayHaliMeoDate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Mutable UI state shared by the diary feed and its social modal surfaces. */
internal class DiarySocialDialogState {
    val socialEntries = mutableStateOf<Map<String, SocialFeedEntry>>(emptyMap())
    val commentsEntry = mutableStateOf<DiaryEntry?>(null)
    val comments = mutableStateOf<List<SocialComment>>(emptyList())
    val commentDraft = mutableStateOf("")
    val commentsBusy = mutableStateOf(false)
    val albumEntry = mutableStateOf<DiaryEntry?>(null)
    val albums = mutableStateOf<List<SocialAlbum>>(emptyList())
    val albumTitle = mutableStateOf("")
    val albumBusy = mutableStateOf(false)
    val albumsBrowserOpen = mutableStateOf(false)
    val albumBrowserTitle = mutableStateOf("")
    val selectedAlbum = mutableStateOf<SocialAlbum?>(null)
    val albumDetail = mutableStateOf<SocialAlbumDetail?>(null)
    val albumDetailBusy = mutableStateOf(false)
}

/**
 * Keeps album and comment dialogs out of the diary feed layout.
 * The dialog state is hoisted so feed cards can open these surfaces without coupling
 * their rendering to the dialog implementation.
 */
@Composable
internal fun DiarySocialDialogs(
    state: DiarySocialDialogState,
    entries: List<DiaryEntry>,
    repo: DiaryRepository,
    onOpenMemory: (DiaryEntry) -> Unit,
    currentUserId: String,
    surfaceColor: Color,
    popupSurfaceColor: Color,
    textFieldColors: TextFieldColors
) {
    var socialEntries by state.socialEntries
    var commentsEntry by state.commentsEntry
    var comments by state.comments
    var commentDraft by state.commentDraft
    var commentsBusy by state.commentsBusy
    var albumEntry by state.albumEntry
    var albums by state.albums
    var albumTitle by state.albumTitle
    var albumBusy by state.albumBusy
    var albumsBrowserOpen by state.albumsBrowserOpen
    var albumBrowserTitle by state.albumBrowserTitle
    var selectedAlbum by state.selectedAlbum
    var albumDetail by state.albumDetail
    var albumDetailBusy by state.albumDetailBusy
    val socialScope = rememberCoroutineScope()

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
}
