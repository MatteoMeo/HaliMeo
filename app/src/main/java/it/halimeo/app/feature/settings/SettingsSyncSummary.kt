package it.halimeo.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsSyncSummary(
    pendingSyncCount: Int,
    lastSyncAt: Long,
    primaryText: Color,
    secondaryText: Color
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            if (pendingSyncCount == 0) Icons.Default.CloudDone else Icons.Default.CloudUpload,
            contentDescription = null,
            tint = Color(0xFF27A99A),
            modifier = Modifier.size(26.dp)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                if (pendingSyncCount == 0) "Tutto aggiornato" else "$pendingSyncCount ricordi in attesa",
                color = primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (pendingSyncCount == 0) "Non ci sono modifiche da inviare."
                else "I dati restano sul dispositivo finché la sincronizzazione non riesce.",
                color = secondaryText,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                if (lastSyncAt > 0L) "Ultimo tentativo riuscito: " +
                    java.text.SimpleDateFormat("dd/MM/yy HH:mm", java.util.Locale.ITALIAN)
                        .format(java.util.Date(lastSyncAt))
                else "Nessuna sincronizzazione riuscita in questa installazione.",
                color = secondaryText,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
