package it.halimeo.app.feature.diary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.halimeo.app.core.time.displayHaliMeoDate
import it.halimeo.app.data.DiaryEntry

/** Adds the photo-based story strip to the diary's existing LazyColumn. */
internal fun LazyListScope.diaryHighlightsItem(
    photoHighlights: List<DiaryEntry>,
    diaryPhotoSet: Map<String, android.graphics.Bitmap>,
    highlightCoverOverrides: Map<String, String>,
    onOpenStory: (Int) -> Unit,
    onChooseCover: (String) -> Unit
) {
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
                                        onTap = { onOpenStory(index) },
                                        onLongPress = { onChooseCover(highlight.id) }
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
                    }
                }
            }
        }
    }
}

/** Adds the locally computed anniversary memories without changing list item order. */
internal fun LazyListScope.diaryHistoryItem(
    memoriesToday: List<DiaryEntry>,
    strongSurfaceColor: Color,
    edgeColor: Color,
    onOpenMemory: (DiaryEntry) -> Unit
) {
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
}
