package it.halimeo.app.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.halimeo.feature.auth.R

@Composable
internal fun SocialAuthButton(
    provider: String,
    label: String,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit
) {
    val isGoogle = provider == "google"
    val background = if (isGoogle) Color.White else Color(0xFF1877F2)
    val foreground = if (isGoogle) Color(0xFF202124) else Color.White
    Row(
        Modifier.fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .graphicsLayer { alpha = if (enabled) 1f else 0.58f }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(29.dp)
                .clip(CircleShape)
                .background(if (isGoogle) Color.Transparent else Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    Modifier.size(17.dp),
                    color = if (isGoogle) Color(0xFF4285F4) else Color(0xFF1877F2),
                    strokeWidth = 2.dp
                )
            } else if (isGoogle) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_google_logo),
                    contentDescription = "Google",
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    "f",
                    color = Color(0xFF1877F2),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            label,
            color = foreground,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(29.dp))
    }
}
