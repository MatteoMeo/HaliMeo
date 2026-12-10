package it.halimeo.app.feature.settings

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import it.halimeo.app.core.platform.applyLauncherIcon

/** Isolated launcher-icon chooser; persistence and platform changes stay behind callbacks. */
@Composable
internal fun SettingsLauncherIconPicker(
    context: Context,
    iconResources: Map<String, Int>,
    selectedAppIcon: String,
    onSelectedAppIconChange: (String) -> Unit,
    generalPrefs: SharedPreferences,
    visuals: SettingsScreenVisuals,
    primaryText: Color,
    secondaryText: Color
) {
                    val iconChoices = remember {
                        listOf(
                        Triple("ocean", "Ametista", iconResources.getValue("ocean")),
                        Triple("pearl", "Perla", iconResources.getValue("pearl")),
                        Triple("graphite", "Grafite", iconResources.getValue("graphite")),
                        Triple("aurora", "Blu", iconResources.getValue("aurora")),
                        Triple("lavender", "Viola", iconResources.getValue("lavender")),
                        Triple("mint", "Laguna", iconResources.getValue("mint")),
                        Triple("rose", "Tramonto", iconResources.getValue("rose")),
                        Triple("orchid", "Orchidea", iconResources.getValue("orchid")),
                        Triple("starlight", "Stellata", iconResources.getValue("starlight"))
                        )
                    }
                    val selectedIconLabel = iconChoices.firstOrNull { it.first == selectedAppIcon }?.second ?: "Ametista"
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(visuals.surfaceColor)
                            .border(1.dp, visuals.edgeColor, RoundedCornerShape(24.dp))
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Icona HaliMeo", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Scegli come appare HaliMeo nella schermata Home.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    selectedIconLabel,
                                    Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        iconChoices.chunked(3).forEach { choicesRow ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                choicesRow.forEach { (key, label, iconRes) ->
                                    val selected = selectedAppIcon == key
                                    Column(
                                        Modifier.weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                            .border(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                                RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                runCatching { applyLauncherIcon(context, key) }
                                                    .onSuccess {
                                                        onSelectedAppIconChange(key)
                                                        generalPrefs.edit().putString("app_icon_variant", key).apply()
                                                        Toast.makeText(context, "Icona $label selezionata", Toast.LENGTH_SHORT).show()
                                                    }
                                                    .onFailure { error ->
                                                        android.util.Log.e("HaliMeoLauncher", "Cambio icona non riuscito per la variante $key", error)
                                                        Toast.makeText(context, "Non è stato possibile cambiare icona. Riprova.", Toast.LENGTH_LONG).show()
                                                    }
                                            }
                                            .padding(vertical = 10.dp, horizontal = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        val iconPreview = remember(iconRes, context) {
                                            val drawable = requireNotNull(ContextCompat.getDrawable(context, iconRes)) {
                                                "Risorsa anteprima icona non disponibile"
                                            }
                                            android.graphics.Bitmap.createBitmap(
                                                192, 192, android.graphics.Bitmap.Config.ARGB_8888
                                            ).also { bitmap ->
                                                val canvas = android.graphics.Canvas(bitmap)
                                                drawable.setBounds(0, 0, canvas.width, canvas.height)
                                                drawable.draw(canvas)
                                            }.asImageBitmap()
                                        }
                                        Box(
                                            Modifier.size(66.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = iconPreview,
                                                contentDescription = "Icona HaliMeo $label",
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                            )
                                            if (selected) {
                                                Box(
                                                    Modifier.align(Alignment.TopEnd)
                                                        .size(21.dp)
                                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = "Selezionata", tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            label,
                                            color = if (selected) primaryText else secondaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                                repeat(3 - choicesRow.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Text("Il launcher potrebbe aggiornare l’icona dopo qualche secondo.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
}
