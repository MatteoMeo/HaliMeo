package it.halimeo.app.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.*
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
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.data.SessionStore
import it.halimeo.app.network.ApiClient
import it.halimeo.app.ui.components.SettingsCategoryIcon
import kotlinx.coroutines.launch

/** Keeps the unlock and diagnostics state alive while SettingsScreen changes destinations. */
class SettingsDeveloperState {
    val unlocked = mutableStateOf(false)
    val showPinDialog = mutableStateOf(false)
    val pin = mutableStateOf("")
    val pinError = mutableStateOf(false)
    val serverBusy = mutableStateOf(false)
    val status = mutableStateOf("")
}

@Composable
fun SettingsDeveloperSection(
    state: SettingsDeveloperState,
    isOwner: Boolean?,
    selectedPage: String?,
    onSelectPage: () -> Unit,
    repo: DiaryRepository,
    session: SessionStore,
    activity: ComponentActivity,
    context: Context,
    visuals: SettingsScreenVisuals,
    glassSurfaceModifier: Modifier,
    diaryEntriesCount: Int,
    pendingSyncCount: Int,
    appVersionName: String,
    appVersionCode: Int,
    appPackageName: String
) {
    var developerUnlocked by state.unlocked
    var showDeveloperPinDialog by state.showPinDialog
    var developerPin by state.pin
    var developerPinError by state.pinError
    var serverBusy by state.serverBusy
    var developerStatus by state.status
    val accentText = MaterialTheme.colorScheme.primary
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant

    if (isOwner == true && (selectedPage == null || selectedPage == "developer")) {
        Card(
            modifier = Modifier.fillMaxWidth()
                
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(glassSurfaceModifier)
                .clickable { if (developerUnlocked) onSelectPage() else { showDeveloperPinDialog = true; developerPin = ""; developerPinError = false } }
                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                        SettingsCategoryIcon(if (developerUnlocked) Icons.Default.Code else Icons.Default.Lock, Color(0xFF4DA879))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("OPZIONI SVILUPPATORE", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(if (developerUnlocked && selectedPage == "developer") "Pannello sviluppatore" else if (developerUnlocked) "Strumenti avanzati sbloccati" else "Strumenti avanzati e configurazione server", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(if (developerUnlocked) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Lock, contentDescription = null, tint = accentText)
                }
                if (developerUnlocked && selectedPage == "developer") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsPageLead(Icons.Default.Terminal, "Diagnostica avanzata", "Strumenti riservati per verificare la sincronizzazione e raccogliere informazioni tecniche.", edgeColor = visuals.edgeColor)
                        Text("SERVER API", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("Server predefinito: ${ApiClient.baseUrl()}", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text("STRUMENTI", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = {
                                serverBusy = true
                                activity.lifecycleScope.launch {
                                    runCatching { repo.syncNow() }
                                        .onSuccess { developerStatus = "Richiesta di sincronizzazione completata." }
                                        .onFailure { developerStatus = "Sincronizzazione non riuscita: ${it.message ?: "errore"}" }
                                    serverBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !serverBusy,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Forza sincronizzazione")
                        }
                        OutlinedButton(
                            onClick = {
                                val report = "HaliMeo ${appVersionName} (${appVersionCode})\nPackage: ${appPackageName}\nServer: ${ApiClient.baseUrl()}\nRicordi locali: ${diaryEntriesCount}\nIn attesa di sync: $pendingSyncCount"
                                context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Diagnostica HaliMeo", report))
                                Toast.makeText(context, "Diagnostica copiata", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Copia diagnostica")
                        }
                    }
                }
            }
        }

        }

        if (showDeveloperPinDialog) {
            DeveloperPinDialog(
                pin = developerPin,
                onPinChange = {
                    developerPin = it.filter(Char::isDigit).take(4)
                    developerPinError = false
                },
                hasError = developerPinError,
                popupSurfaceColor = visuals.popupSurfaceColor,
                textFieldColors = visuals.textFieldColors,
                onDismiss = {
                    showDeveloperPinDialog = false
                    developerPin = ""
                },
                onUnlock = {
                    if (developerPin == "0802") {
                        developerUnlocked = true
                        onSelectPage()
                        showDeveloperPinDialog = false
                        developerPin = ""
                    } else {
                        developerPinError = true
                    }
                }
            )
        }
}
