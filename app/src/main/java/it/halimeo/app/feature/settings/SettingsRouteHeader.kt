package it.halimeo.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsRouteHeader(
    selectedPage: String?,
    onBack: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(24.dp)
    val title = when (selectedPage) {
        "profile" -> "Profilo e account"
        "invites" -> "Inviti"
        "appearance" -> "Theme Center"
        "date" -> "Date speciali"
        "sync" -> "Sincronizzazione"
        "appInfo" -> "Informazioni app"
        "developer" -> "Opzioni sviluppatore"
        else -> "Impostazioni"
    }
    val subtitle = when (selectedPage) {
        "profile" -> "La tua identità nel vostro spazio"
        "invites" -> "Accesso privato e condivisione"
        "appearance" -> "Atmosfera, colori e fluidità"
        "date" -> "I momenti da ricordare"
        "sync" -> "I ricordi, sempre al sicuro"
        "appInfo" -> "HaliMeo, dettagli e aggiornamenti"
        "developer" -> "Strumenti e diagnostica"
        else -> "Tutto il vostro spazio, in un solo posto"
    }
    val icon = when (selectedPage) {
        "profile" -> Icons.Default.Person
        "invites" -> Icons.Default.VpnKey
        "appearance" -> Icons.Default.Palette
        "date" -> Icons.Default.CalendarMonth
        "sync" -> Icons.Default.CloudSync
        "appInfo" -> Icons.Default.Info
        "developer" -> Icons.Default.Code
        else -> Icons.Default.Settings
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF7186A8).copy(alpha = 0.26f), Color(0xFF3B506F).copy(alpha = 0.40f), Color(0xFF202F49).copy(alpha = 0.56f))))
            .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.22f), shape)
            .padding(horizontal = 7.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (selectedPage != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Torna alle impostazioni", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Box(
            Modifier.size(42.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f))))
                .border(1.dp, accent.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        androidx.compose.foundation.layout.Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = (-0.35).sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
