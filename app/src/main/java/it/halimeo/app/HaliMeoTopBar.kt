package it.halimeo.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Compact status and account bar shared by the main app shell. */
@Composable
internal fun HaliMeoTopBar(
    currentRoute: String?,
    currentPage: Int,
    syncInProgress: Boolean,
    syncFailed: Boolean,
    pendingSyncCount: Int,
    lastSyncAt: Long,
    onSync: () -> Unit,
    onLogout: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(48.dp).padding(horizontal = 16.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            when {
                currentRoute?.startsWith("memory/") == true -> "Ricordo"
                currentRoute == "tripMonaco" -> "Missione Monaco"
                currentPage == 0 -> "Diario"
                currentPage == 1 -> "Viaggi"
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
            lastSyncAt > 0L -> "Aggiornato"
            else -> "Solo locale"
        }
        val statusIcon = when {
            syncInProgress -> Icons.Default.Sync
            syncFailed -> Icons.Default.CloudOff
            pendingSyncCount > 0 -> Icons.Default.CloudUpload
            lastSyncAt > 0L -> Icons.Default.CloudDone
            else -> Icons.Default.Cloud
        }
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(50))
                .clickable(enabled = !syncInProgress, onClick = onSync),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
            )
        ) {
            Row(
                Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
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
}
