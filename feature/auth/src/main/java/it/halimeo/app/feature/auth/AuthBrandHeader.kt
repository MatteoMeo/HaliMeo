package it.halimeo.app.feature.auth

import it.halimeo.feature.auth.R

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.compositeOver
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Brand mark and live service indicator for the sign-in surface.
 * Kept isolated from the form state; presentation values arrive as parameters.
 */
@Composable
internal fun AuthBrandHeader(
    accent: Color,
    serverOnline: Boolean?,
    authHaze: HazeState,
    authCardBlurStyle: HazeBlurStyle
) {
                Spacer(Modifier.height(62.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.size(108.dp)
                                .clip(RoundedCornerShape(27.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.34f), Color(0xFF171B34).copy(alpha = 0.88f), accent.copy(alpha = 0.18f))
                                    )
                                )
                                .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(27.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = "Logo HaliMeo",
                                modifier = Modifier.fillMaxSize().padding(5.dp),
                                contentScale = ContentScale.Fit,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(accent)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "HaliMeo",
                                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.7).sp),
                                fontWeight = FontWeight.SemiBold,
                                color = accent.copy(alpha = 0.30f).compositeOver(MaterialTheme.colorScheme.onSurface)
                            )
                            Text(
                                "Il vostro diario privato",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            Modifier.padding(top = 2.dp).clip(CircleShape)
                                .hazeBlur(HazeInput.Sources(authHaze), authCardBlurStyle)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF35435C).copy(alpha = 0.64f),
                                            Color(0xFF293951).copy(alpha = 0.80f),
                                            Color(0xFF202F49).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                                .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(6.dp).background(
                                    when (serverOnline) {
                                        true -> Color(0xFF75D6A2)
                                        false -> Color(0xFFFF8996)
                                        null -> Color(0xFFFFC66D)
                                    },
                                    CircleShape
                                )
                            )
                            Text(
                                if (serverOnline == true) "ONLINE" else if (serverOnline == false) "OFFLINE" else "CHECK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(56.dp))
}
