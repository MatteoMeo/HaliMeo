package it.halimeo.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.spacedBy
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsRouteHeader(
    selectedPage: String?,
    collapsed: Boolean,
    titleScale: Float,
    onBack: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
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
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                modifier = Modifier.graphicsLayer {
                    scaleX = titleScale
                    scaleY = titleScale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                },
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.65).sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                when (selectedPage) {
                    "profile" -> "Gestisci il tuo profilo e account."
                    "invites" -> "Gestisci gli inviti al vostro spazio."
                    "appearance" -> "Personalizza colori, sfondo e atmosfera."
                    "date" -> "Ricorrenze e promemoria importanti."
                    "sync" -> "Backup e stato dei vostri ricordi."
                    "appInfo" -> "Versione, aggiornamenti e dettagli."
                    "developer" -> "Strumenti avanzati e server."
                    else -> "Personalizza il vostro spazio."
                },
                modifier = Modifier.height(if (collapsed) 0.dp else 26.dp).graphicsLayer {
                    alpha = if (collapsed) 0f else 1f
                    translationY = if (collapsed) -4.dp.toPx() else 0f
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
