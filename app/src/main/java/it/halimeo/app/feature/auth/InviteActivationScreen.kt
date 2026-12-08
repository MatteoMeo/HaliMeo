package it.halimeo.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun InviteActivationScreen(
    onRedeem: (String, (String) -> Unit) -> Unit,
    onLogout: () -> Unit,
    edgeColor: Color,
    strongSurfaceColor: Color,
    textFieldColors: androidx.compose.material3.TextFieldColors
) {
    var inviteCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Box(
        Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    0f to Color(0xFF080B19),
                    0.34f to Color(0xFF191A3B),
                    0.68f to Color(0xFF202443),
                    1f to Color(0xFF090D1B)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)
                .border(1.dp, edgeColor, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = strongSurfaceColor)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                Text("Account creato!", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Per attivare HaliMeo e accedere al diario, inserisci il codice d'invito che hai ricevuto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.trim() },
                    label = { Text("Codice d'invito") },
                    leadingIcon = { Icon(Icons.Default.ConfirmationNumber, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    singleLine = true,
                    enabled = !busy,
                    colors = textFieldColors
                )
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                Button(
                    enabled = !busy && inviteCode.length >= 16,
                    onClick = {
                        busy = true
                        error = ""
                        onRedeem(inviteCode) { message -> error = message; busy = false }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Default.VerifiedUser, null)
                    Spacer(Modifier.width(9.dp))
                    Text("ATTIVA ACCOUNT")
                }
                TextButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text("Esci da questo account") }
            }
        }
    }
}
