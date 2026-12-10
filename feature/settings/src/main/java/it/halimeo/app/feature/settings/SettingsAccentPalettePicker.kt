package it.halimeo.app.feature.settings

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Accent palette control, independent from the rest of the Theme Center composition. */
@Composable
internal fun SettingsAccentPalettePicker(
    backgroundColor: String,
    onBackgroundColorChange: (String) -> Unit,
    onClearBackgroundPhoto: () -> Unit,
    sharedState: SettingsScreenState,
    generalPrefs: SharedPreferences,
    primaryText: Color,
    secondaryText: Color
) {
                    Text("Colore d’accento", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    val backgroundOptions = remember {
                        listOf(
                        "default" to "Predefinito", "blue" to "Blu", "lavender" to "Lavanda",
                        "mint" to "Menta", "rose" to "Rosa", "amber" to "Ambra",
                        "coral" to "Corallo", "red" to "Rosso", "orange" to "Arancione",
                        "yellow" to "Giallo", "green" to "Verde", "teal" to "Ottanio",
                        "cyan" to "Ciano", "indigo" to "Indaco", "violet" to "Viola",
                        "magenta" to "Magenta", "plum" to "Prugna", "turquoise" to "Turchese",
                        "lime" to "Lime", "gold" to "Oro", "navy" to "Blu notte",
                        "sky" to "Azzurro", "peach" to "Pesca", "fuchsia" to "Fucsia", "slate" to "Ardesia"
                        )
                    }
                    val accentSwatches = remember {
                        mapOf(
                        "blue" to Color(0xFF3E91FF), "lavender" to Color(0xFF8878FF),
                        "mint" to Color(0xFF2F9DAB), "rose" to Color(0xFFD66A9B),
                        "amber" to Color(0xFFFFB547), "coral" to Color(0xFFFF786B),
                        "red" to Color(0xFFFF525F), "orange" to Color(0xFFFF8A35),
                        "yellow" to Color(0xFFE3C84B), "green" to Color(0xFF58C98D),
                        "teal" to Color(0xFF31C7B3), "cyan" to Color(0xFF45C8E8),
                        "indigo" to Color(0xFF6575F5), "violet" to Color(0xFFB17CFF),
                        "magenta" to Color(0xFFE56CCB), "plum" to Color(0xFF9B59B6),
                        "turquoise" to Color(0xFF20B8AA), "lime" to Color(0xFF9ACD32),
                        "gold" to Color(0xFFD4A017), "navy" to Color(0xFF315A9B),
                        "sky" to Color(0xFF62B6E8), "peach" to Color(0xFFFFB38A),
                        "fuchsia" to Color(0xFFE84393), "slate" to Color(0xFF78909C)
                        )
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(backgroundOptions, key = { it.first }) { option ->
                            val swatch = accentSwatches[option.first] ?: MaterialTheme.colorScheme.primary
                            Column(
                                modifier = Modifier.width(64.dp).clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onBackgroundColorChange(option.first)
                                        onClearBackgroundPhoto()
                                        sharedState.backgroundColor.value = option.first
                                        sharedState.backgroundUri.value = null
                                        generalPrefs.edit()
                                            .putString("background_color", option.first)
                                            .remove("background_photo")
                                            .apply()
                                    }.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    Modifier.size(42.dp).clip(CircleShape).background(swatch)
                                        .border(
                                            width = if (backgroundColor == option.first) 2.dp else 1.dp,
                                            color = if (backgroundColor == option.first) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (backgroundColor == option.first) {
                                        Icon(Icons.Default.Check, contentDescription = "Selezionato", tint = Color.White, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (backgroundColor == option.first) primaryText else secondaryText, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text("L'accento colora icone, indicatori e controlli; lo sfondo resta stabile per mantenere profondità e contrasto.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
}
