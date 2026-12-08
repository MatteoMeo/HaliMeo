package it.halimeo.app.feature.diary

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.halimeo.app.HaliMeoMotion
import it.halimeo.app.core.time.displayHaliMeoDate
import it.halimeo.app.data.DiaryEntry
import it.halimeo.app.network.SocialComment
import kotlinx.coroutines.delay

@Composable
internal fun SocialMemoryPost(
    entry: DiaryEntry, authorName: String, authorAvatar: android.graphics.Bitmap? = null, photo: android.graphics.Bitmap?, expanded: Boolean,
    likeCount: Int = 0, likedByMe: Boolean = false, commentCount: Int = 0,
    latestComments: List<it.halimeo.app.network.SocialComment> = emptyList(), socialEnabled: Boolean = true,
    onToggleLike: () -> Unit = {}, onComments: () -> Unit = {}, onAddToAlbum: () -> Unit = {}, onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    reduceAnimations: Boolean,
    dark: Boolean,
    surfaceColor: Color,
    strongSurfaceColor: Color
) {
    val accent = MaterialTheme.colorScheme.primary
    // Convert cache-owned bitmaps once per photo change, not on every recomposition.
    val photoImage = remember(photo) { photo?.asImageBitmap() }
    val avatarImage = remember(authorAvatar) { authorAvatar?.asImageBitmap() }
    val initials = authorName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "H" }
    val dateLabel = displayHaliMeoDate(entry.memoryDate)
    val synced = entry.syncState == "SYNCED" && entry.photoSyncState == "SYNCED"
    val likeScale by animateFloatAsState(
        targetValue = if (likedByMe) 1.12f else 1f,
        animationSpec = if (reduceAnimations) tween(0) else spring(dampingRatio = 0.68f, stiffness = 620f),
        label = "postLikeScale"
    )
    var showHeartBurst by remember(entry.id) { mutableStateOf(false) }
    val heartBurstScale by animateFloatAsState(
        targetValue = if (showHeartBurst) 1f else 0.42f,
        animationSpec = if (reduceAnimationsState.value) tween(0) else spring(dampingRatio = 0.55f, stiffness = 340f),
        label = "socialHeartBurstScale"
    )
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }
    val cardShape = RoundedCornerShape(30.dp)
    val actionSurface = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (dark) 0.48f else 0.72f)

    Column(
        modifier.fillMaxWidth()
            // Keep the feed card's measured height stable while likes/comments update.
            .shadow(if (isHaliMeoDark()) 9.dp else 4.dp, cardShape)
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        strongSurfaceColor.copy(alpha = 0.98f),
                        surfaceColor.copy(alpha = 0.96f),
                        frostedSurfaceStrongColor().copy(alpha = 0.99f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = if (isHaliMeoDark()) 0.22f else 0.14f), cardShape)
    ) {
        if (photo != null && photoImage != null) {
            // Immersive editorial cover: original photo stays fully visible in front,
            // while a softened version fills the stage behind it.
            BoxWithConstraints(
                Modifier.fillMaxWidth()
                    .pointerInput(entry.id) {
                        detectTapGestures(
                            onTap = { onOpen() },
                            onDoubleTap = {
                                if (socialEnabled) {
                                    showHeartBurst = true
                                    if (!likedByMe) onToggleLike()
                                }
                            }
                        )
                    }
            ) {
                val naturalHeight = maxWidth * (photo.height.toFloat() / photo.width.toFloat())
                val frameHeight = naturalHeight.coerceIn(270.dp, 520.dp)
                Box(
                    Modifier.fillMaxWidth().height(frameHeight)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    // A low-cost ambient photo layer avoids a full-resolution GPU blur
                    // on every visible feed card while preserving the immersive backdrop.
                    Image(
                        bitmap = photoImage,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = 0.22f
                            scaleX = 1.045f
                            scaleY = 1.045f
                        },
                        contentScale = ContentScale.Crop
                    )
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.10f)))
                    Image(
                        bitmap = photoImage,
                        contentDescription = "Foto del ricordo: \${entry.title}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.34f),
                                0.22f to Color.Transparent,
                                0.58f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                    Row(
                        Modifier.align(Alignment.TopStart).fillMaxWidth()
                            .padding(start = 13.dp, top = 13.dp, end = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            Modifier.weight(1f, fill = false)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.36f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                                .padding(start = 5.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier.size(31.dp).clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(accent, MaterialTheme.colorScheme.tertiary))),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarImage != null) {
                                    Image(avatarImage, contentDescription = "Foto profilo di $authorName",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                                } else {
                                    Text(initials, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(authorName.ifBlank { "HaliMeo" }, color = Color.White,
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(dateLabel, color = Color.White.copy(alpha = 0.76f),
                                    style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.36f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                if (synced) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                                contentDescription = if (synced) "Ricordo sincronizzato" else "In attesa di sincronizzazione",
                                tint = if (synced) Color.White else Color(0xFFFFD18A),
                                modifier = Modifier.padding(9.dp).size(17.dp)
                            )
                        }
                    }
                    Column(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 18.dp, vertical = 17.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.width(22.dp).height(2.dp).clip(CircleShape).background(accent))
                            Text(
                                entry.category.ifBlank { "UN MOMENTO DA RICORDARE" }.uppercase(),
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.25.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            entry.title,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = (-0.65).sp, lineHeight = 31.sp),
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.body.isNotBlank()) {
                            Text(
                                entry.body,
                                modifier = Modifier.animateContentSize(animationSpec = HaliMeoMotion.contentSizeSpring),
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                maxLines = if (expanded) 5 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (showHeartBurst) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Mi piace",
                            tint = Color.White,
                            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                                scaleX = heartBurstScale
                                scaleY = heartBurstScale
                                alpha = (1f - ((heartBurstScale - 0.42f) / 0.58f)).coerceIn(0.25f, 1f)
                                shadowElevation = 22.dp.toPx()
                            }.size(88.dp)
                        )
                    }
                    if (likedByMe) {
                        Surface(
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 13.dp),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.40f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = "Ti piace", tint = Color(0xFFFF8CA6),
                                modifier = Modifier.padding(9.dp).size(18.dp))
                        }
                    }
                }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().heightIn(min = 230.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.42f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.26f), frostedSurfaceStrongColor())
                        )
                    ).clickable(onClick = onOpen)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null,
                    tint = accent.copy(alpha = 0.16f), modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(140.dp))
                Column(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("UNA STORIA DA RICORDARE", color = accent, style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text(entry.title, color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.7).sp),
                        fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (entry.body.isNotBlank()) Text(entry.body, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text("$dateLabel  ·  ${entry.category.ifBlank { "Ricordo" }}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (likedByMe) Color(0xFFE66F8B).copy(alpha = 0.15f) else actionSurface)
                    .clickable(enabled = socialEnabled) { showHeartBurst = true; onToggleLike() }
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(if (likedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (likedByMe) "Rimuovi mi piace" else "Mi piace",
                    tint = if (likedByMe) Color(0xFFE66F8B) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp).graphicsLayer { scaleX = likeScale; scaleY = likeScale })
                Text(likeCount.toString(), color = if (likedByMe) Color(0xFFE66F8B) else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(actionSurface)
                    .clickable(enabled = socialEnabled, onClick = onComments)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Default.ModeComment, contentDescription = "Commenti",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(commentCount.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.13f))
                    .border(1.dp, accent.copy(alpha = 0.22f), CircleShape)
                    .clickable(enabled = socialEnabled, onClick = onAddToAlbum),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = "Aggiungi a un album",
                    tint = accent, modifier = Modifier.size(19.dp))
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(actionSurface)
                    .clickable(onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri ricordo",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }

        if (latestComments.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(start = 17.dp, end = 17.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                latestComments.takeLast(2).forEach { comment ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(comment.authorName, color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(comment.body, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
                Text("Visualizza tutti i commenti", color = accent, style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onComments))
            }
        }
    }
}
