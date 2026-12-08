package it.halimeo.app.feature.settings

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import it.halimeo.app.data.DiaryRepository
import kotlinx.coroutines.launch

@Composable
internal fun SettingsSyncActions(
    repo: DiaryRepository,
    activity: ComponentActivity,
    context: Context,
    accentText: Color,
    onSyncSuccess: (Long) -> Unit
) {
    Button(
        onClick = {
            activity.lifecycleScope.launch {
                runCatching { repo.syncNow() }
                    .onSuccess {
                        val syncedAt = System.currentTimeMillis()
                        onSyncSuccess(syncedAt)
                        Toast.makeText(context, "Sincronizzazione completata", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        Toast.makeText(
                            context,
                            "Server non raggiungibile: dati conservati sul dispositivo",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Sincronizza ora")
    }

    OutlinedButton(
        onClick = {
            activity.lifecycleScope.launch {
                runCatching {
                    val rows = repo.allForBackup().filter { it.deletedAt == null }
                    val export = buildString {
                        appendLine("Titolo,Data,Categoria,Ricordo")
                        rows.forEach { row ->
                            appendLine(
                                listOf(row.title, row.memoryDate, row.category, row.body)
                                    .joinToString(",") { csv(it) }
                            )
                        }
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "Backup ricordi HaliMeo")
                        putExtra(Intent.EXTRA_TEXT, export)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Esporta i tuoi ricordi"))
                }.onFailure {
                    Toast.makeText(context, "Non sono riuscito a preparare il backup", Toast.LENGTH_LONG).show()
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.FileDownload, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Esporta backup dei ricordi", color = accentText)
    }
}

private fun csv(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
