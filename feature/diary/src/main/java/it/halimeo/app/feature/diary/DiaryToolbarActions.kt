package it.halimeo.app.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Diary header actions separated from feed state and data loading. */
@Composable
internal fun DiaryToolbarActions(
    selectedDate: String?,
    searchExpanded: Boolean,
    onOpenCalendar: () -> Unit,
    onOpenAlbums: () -> Unit,
    onToggleSearch: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onOpenCalendar, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = "Filtra per data",
                        modifier = Modifier.size(19.dp),
                        tint = if (selectedDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Box(
                modifier = Modifier.size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onOpenAlbums, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.CollectionsBookmark,
                        contentDescription = "Apri album",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Box(
                modifier = Modifier.size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onToggleSearch, modifier = Modifier.size(36.dp)) {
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
}
