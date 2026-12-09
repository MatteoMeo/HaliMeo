package it.halimeo.app.feature.settings

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.halimeo.app.haliMeoPressScale
import it.halimeo.app.frostedEdgeColor
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.ui.components.SettingsCategoryIcon

@Composable
internal fun SettingsSyncSection(
    repo: DiaryRepository,
    activity: ComponentActivity,
    context: Context,
    pendingSyncCount: Int,
    sharedState: SettingsScreenState,
    visuals: SettingsScreenVisuals,
    selectedPage: String?,
    onSelectPage: () -> Unit,
    glassSurfaceModifier: Modifier,
    reduceAnimations: Boolean
) {
    val lastSyncAtState = sharedState.lastSyncAt
    val lastSyncAt by lastSyncAtState
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = MaterialTheme.colorScheme.primary

        if (selectedPage == null || selectedPage == "sync") {
        val syncCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(syncCardInteraction, reduceMotion = reduceAnimations, pressedScale = 0.985f, label = "settingsSyncPress")
                
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(glassSurfaceModifier)
                .clickable(interactionSource = syncCardInteraction, indication = LocalIndication.current) { onSelectPage() }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.CloudSync, Color(0xFF27A99A))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("SINCRONIZZAZIONE", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedPage == null) Text("Backup e stato dei tuoi ricordi", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Sincronizzazione", tint = accentText)
                }
                }
                if (selectedPage == "sync") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsPageLead(Icons.Default.CloudSync, "Stato dei ricordi", "Controlla gli elementi in attesa e avvia la sincronizzazione quando vuoi.")
                SettingsSyncSummary(
                    pendingSyncCount = pendingSyncCount,
                    lastSyncAt = lastSyncAt,
                    primaryText = primaryText,
                    secondaryText = secondaryText
                )
                SettingsSyncActions(
                    repo = repo,
                    activity = activity,
                    context = context,
                    accentText = accentText,
                    onSyncSuccess = { syncedAt ->
                        context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                            .edit().putLong("last_sync_at", syncedAt).apply()
                        lastSyncAtState.value = syncedAt
                    }
                )
                }
            }
        }

        }
    }
}
