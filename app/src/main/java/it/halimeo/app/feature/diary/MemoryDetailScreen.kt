package it.halimeo.app.feature.diary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.halimeo.app.core.time.displayHaliMeoDate
import it.halimeo.app.data.DiaryEntry
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.ui.backgrounds.HaliMeoAmbientBackdrop

@Composable
internal fun MemoryDetailScreen(
    entry: DiaryEntry,
    repo: DiaryRepository,
    canManage: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    backgroundChoice: String,
    backgroundUri: String?,
    photoBlur: Float,
    overlayStrength: Float,
    brightnessAdjustment: Float,
    ambientIntensity: Float,
    dark: Boolean,
    reduceAnimations: Boolean,
    motionEasing: androidx.compose.animation.core.Easing,
    edgeColor: Color,
    surfaceColor: Color,
    popupSurfaceColor: Color
) {
    var showDeleteConfirmation by remember(entry.id) { mutableStateOf(false) }
    var detailComments by remember(entry.id) { mutableStateOf<List<it.halimeo.app.network.SocialComment>>(emptyList()) }
    var commentsLoading by remember(entry.id) { mutableStateOf(true) }
    val context = LocalContext.current
    LaunchedEffect(entry.id) {
        commentsLoading = true
        detailComments = runCatching { repo.loadEntryComments(entry.id) }.getOrDefault(emptyList())
        commentsLoading = false
    }
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, entry.photoUri) {
        value = decodeDiaryPhoto(context, entry.id, entry.photoUri, maxDimension = 1800, repo = repo)
    }
    val shape = RoundedCornerShape(32.dp)
    val photoAlpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = if (reduceAnimations) tween(0) else tween(100, easing = motionEasing),
        label = "detailPhotoReveal"
    )
    val detailPhotoScale by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0.965f,
        animationSpec = if (reduceAnimations) tween(0) else spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "detailPhotoSharedMotion"
    )

    Box(Modifier.fillMaxSize()) {
    HaliMeoAmbientBackdrop(
        modifier = Modifier.fillMaxSize(),
        backgroundChoice = backgroundChoice,
        backgroundUri = backgroundUri,
        photoBlur = photoBlur,
        overlayStrength = overlayStrength,
        brightnessAdjustment = brightnessAdjustment,
        ambientIntensity = ambientIntensity,
        dark = dark,
        reduceAnimations = reduceAnimations
    )
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "IL VOSTRO DIARIO",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier.size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro",
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
            if (canManage) {
                Spacer(Modifier.width(9.dp))
                Box(
                    Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Default.Edit, contentDescription = "Modifica ricordo",
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                    }
                }
                Spacer(Modifier.width(9.dp))
                Box(
                    Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = { showDeleteConfirmation = true }, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Elimina ricordo",
                            tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
        ) {
            val detailFrameHeight = if (bitmap != null) {
                (maxWidth * (bitmap!!.height.toFloat() / bitmap!!.width.toFloat())).coerceAtMost(560.dp)
            } else 260.dp
            Box(Modifier.fillMaxWidth().height(detailFrameHeight), contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Foto del ricordo",
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = photoAlpha },
                    contentScale = ContentScale.Fit
                )
                Box(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().height(150.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))))
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Photo, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(42.dp))
                        Text("Nessuna foto per questo ricordo",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (bitmap != null) {
                Column(
                    Modifier.align(Alignment.BottomStart).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("UN MOMENTO DA RICORDARE",
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp)
                    Text(displayHaliMeoDate(entry.memoryDate),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                }
            }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                entry.title.ifBlank { "Senza titolo" },
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Text(displayHaliMeoDate(entry.memoryDate),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (entry.body.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, edgeColor, RoundedCornerShape(32.dp)),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("IL RICORDO", color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp)
                    Text(entry.body, color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    Text("COMMENTI", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(detailComments.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
                when {
                    commentsLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    detailComments.isEmpty() -> Text("Ancora nessun commento. Questo ricordo aspetta il primo.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    else -> detailComments.take(3).forEach { comment ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(comment.authorName, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(comment.body, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    }
    if (showDeleteConfirmation && canManage) {
        AlertDialog(
                        shape = RoundedCornerShape(30.dp),
            containerColor = popupSurfaceColor, titleContentColor = MaterialTheme.colorScheme.onSurface, textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Eliminare questo ricordo?") },
            text = { Text("Il ricordo verrà rimosso dal diario su questo dispositivo e la cancellazione verrà sincronizzata con l'altro telefono appena possibile.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirmation = false; onDelete() }) {
                    Text("Elimina", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("Annulla") } }
        )
    }
}

