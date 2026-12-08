package it.halimeo.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsRouteHeader(
    selectedPage: String?,
    onBack: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedPage != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Torna alle impostazioni",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Text(
            when (selectedPage) {
                "profile" -> "Profilo e account"
                "invites" -> "Inviti"
                "appearance" -> "Theme Center"
                "date" -> "Date speciali"
                "sync" -> "Sincronizzazione"
                "appInfo" -> "Informazioni app"
                "developer" -> "Opzioni sviluppatore"
                else -> "Impostazioni"
            },
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.45).sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
