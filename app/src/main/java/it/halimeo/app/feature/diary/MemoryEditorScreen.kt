package it.halimeo.app.feature.diary

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import it.halimeo.app.core.time.displayHaliMeoDate
import it.halimeo.app.core.time.parseHaliMeoDate
import it.halimeo.app.data.DiaryEntry
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.ui.backgrounds.HaliMeoAmbientBackdrop

@Composable
internal fun EditScreen(
    existing: DiaryEntry?,
    repo: DiaryRepository,
    onSave: (String, String, String, String, String?) -> Unit,
    onCancel: () -> Unit,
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
    strongSurfaceColor: Color,
    textFieldColors: TextFieldColors
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(existing?.id) { mutableStateOf(existing?.body.orEmpty()) }
    // Categories are intentionally hidden: memories belong to one shared private diary.
    val category = "Ricordo"
    var date by remember(existing?.id) {
        mutableStateOf(existing?.memoryDate?.let { displayHaliMeoDate(it) }
            ?: displayHaliMeoDate(java.time.LocalDate.now().toString()))
    }
    var photoUri by remember(existing?.id) { mutableStateOf(existing?.photoUri) }
    val context = LocalContext.current
    val editHaze = rememberHazeState()
    val scrollState = rememberScrollState()
    val collapsed by remember { derivedStateOf { scrollState.value > 56 } }
    val titleScale by animateFloatAsState(
        targetValue = if (collapsed) 0.78f else 1f,
        animationSpec = if (reduceAnimations) tween(0) else tween(100, easing = motionEasing),
        label = "memoryEditorTitleScale"
    )

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            photoUri = uri.toString()
        }
    }
    var pendingCameraUri by remember(existing?.id) { mutableStateOf<Uri?>(null) }
    val cameraCapture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) pendingCameraUri?.let { photoUri = it.toString() }
        pendingCameraUri = null
    }
    fun launchFullResolutionCamera() {
        runCatching {
            val target = java.io.File(context.cacheDir, "halimeo-camera-${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            pendingCameraUri = uri
            cameraCapture.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Fotocamera non disponibile: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }
    val photoBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, photoUri, context) {
        value = decodeDiaryPhoto(context, existing?.id.orEmpty(), photoUri, maxDimension = 1400, repo = repo)
    }
    val cardShape = RoundedCornerShape(32.dp)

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
            .hazeSource(editHaze)
            .verticalScroll(scrollState)
            .imePadding()
            .padding(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    if (existing == null) "Nuovo ricordo" else "Modifica ricordo",
                    modifier = Modifier.graphicsLayer {
                        scaleX = titleScale
                        scaleY = titleScale
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Un momento vostro, da custodire insieme.",
                    modifier = Modifier.height(if (collapsed) 0.dp else 22.dp)
                        .graphicsLayer { alpha = if (collapsed) 0f else 1f },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(44.dp)
                    .background(surfaceColor, CircleShape)
                    .border(1.dp, edgeColor, CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Photo-first composition: the memory image is the visual anchor, like a shared social post.
        Card(
            modifier = Modifier.fillMaxWidth()
                .shadow(7.dp, cardShape)
                .clip(cardShape)
                .border(1.dp, edgeColor, cardShape),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = strongSurfaceColor)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("ANTEPRIMA DEL POST", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.05.sp)
                        Text("Così apparirà nel vostro diario", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                        Text("BOZZA", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(238.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable { photoPicker.launch(arrayOf("image/*")) },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap!!.asImageBitmap(),
                            contentDescription = "Anteprima della foto del ricordo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                        Box(
                            Modifier.align(Alignment.BottomStart).fillMaxWidth().height(84.dp)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
                        )
                        Column(
                            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(15.dp))
                                Text("IL VOSTRO RICORDO", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                                Spacer(Modifier.weight(1f))
                                Text(date, color = Color.White.copy(alpha = 0.86f), style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                title.ifBlank { "Il titolo del vostro momento" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (body.isNotBlank()) Text(
                                body,
                                color = Color.White.copy(alpha = 0.84f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                Modifier.size(58.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(29.dp))
                            }
                            Text("Aggiungete una foto", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Il ricordo prende vita con un'immagine", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(if (photoUri.isNullOrBlank()) "Galleria" else "Cambia foto", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { launchFullResolutionCamera() },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Fotocamera", maxLines = 1)
                    }
                }
                if (!photoUri.isNullOrBlank()) {
                    TextButton(
                        onClick = { photoUri = "" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Rimuovi foto")
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("RACCONTATELO", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, letterSpacing = 1.1.sp)
            Card(
                modifier = Modifier.fillMaxWidth().clip(cardShape)
                    .border(1.dp, edgeColor, cardShape),
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = strongSurfaceColor)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Dategli un titolo") },
                        placeholder = { Text("Es. Quel weekend a Monaco") },
                        shape = RoundedCornerShape(22.dp),
                        singleLine = true,
                        colors = textFieldColors
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                        label = { Text("Cosa è successo?") },
                        placeholder = { Text("Scrivete qui quello che volete ricordare…") },
                        shape = RoundedCornerShape(22.dp),
                        minLines = 5,
                        colors = textFieldColors
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("QUANDO È SUCCESSO?", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, letterSpacing = 1.1.sp)
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .border(1.dp, edgeColor, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = strongSurfaceColor)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it.take(10) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Data (gg/mm/aa)") },
                        placeholder = { Text("30/10/26") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        trailingIcon = {
                            TextButton(onClick = { date = displayHaliMeoDate(java.time.LocalDate.now().toString()) }) {
                                Text("Oggi")
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        singleLine = true,
                        colors = textFieldColors
                    )
                    Text("La data apparirà sul ricordo nel vostro diario.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val parsedDate = parseHaliMeoDate(date)
                    if (title.isNotBlank() && body.isNotBlank() && parsedDate != null) {
                        onSave(title.trim(), body.trim(), category, parsedDate.toString(), photoUri)
                    } else if (parsedDate == null) {
                        Toast.makeText(context, "Inserisci una data valida nel formato gg/mm/aa", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Aggiungi un titolo e racconta il vostro ricordo", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = title.isNotBlank() && body.isNotBlank(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text(if (existing == null) "Salva ricordo" else "Salva modifiche", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(44.dp)) {
                Text("Annulla")
            }
        }
    }
    }
}
