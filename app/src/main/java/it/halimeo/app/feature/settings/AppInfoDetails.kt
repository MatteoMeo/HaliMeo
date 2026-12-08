package it.halimeo.app.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.halimeo.app.BuildConfig
import it.halimeo.app.UpdateCenterCard

/** Standalone app information destination, independent from the settings entry card. */
@Composable
internal fun AppInfoDetails(
    activity: ComponentActivity,
    updateCenterRequester: BringIntoViewRequester
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.20f), RoundedCornerShape(26.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(17.dp), color = accent.copy(alpha = 0.16f)) {
                        androidx.compose.material3.Icon(
                            Icons.Default.Android,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.padding(12.dp).size(27.dp)
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("HaliMeo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Informazioni sull’app e sulla versione installata", style = MaterialTheme.typography.bodySmall, color = secondary)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoMetric(
                        modifier = Modifier.weight(1f),
                        label = "VERSIONE",
                        value = BuildConfig.VERSION_NAME
                    )
                    InfoMetric(
                        modifier = Modifier.weight(1f),
                        label = "BUILD",
                        value = BuildConfig.VERSION_CODE.toString()
                    )
                    InfoMetric(
                        modifier = Modifier.weight(1f),
                        label = "CANALE",
                        value = if (BuildConfig.DEBUG) "Debug" else "Alpha"
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f))
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Default.Info, null, tint = accent, modifier = Modifier.size(19.dp))
                    Text("DETTAGLI", color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                InfoRow("Sviluppatore", "MatteoMeo")
                InfoRow("Piattaforma", "Android")
                InfoRow("Package", BuildConfig.APPLICATION_ID)
                InfoRow("API target", "37")
                Text(
                    "HaliMeo è il vostro spazio privato per custodire e condividere ricordi.",
                    color = secondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Icon(Icons.Default.Code, null, tint = accent, modifier = Modifier.size(19.dp))
            Text("AGGIORNAMENTI", color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Release e installazione", color = secondary, style = MaterialTheme.typography.labelSmall)
        }
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().bringIntoViewRequester(updateCenterRequester)
        ) {
            UpdateCenterCard(activity)
        }
    }
}

@Composable
private fun InfoMetric(modifier: Modifier, label: String, value: String) {
    Column(
        modifier.background(
            MaterialTheme.colorScheme.surface.copy(alpha = 0.34f),
            RoundedCornerShape(16.dp)
        ).padding(horizontal = 10.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
