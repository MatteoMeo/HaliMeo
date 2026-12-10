package it.halimeo.app

import it.halimeo.app.feature.auth.AuthScreen
import it.halimeo.app.feature.auth.InviteActivationScreen
import it.halimeo.app.feature.trips.MissionScreen
import it.halimeo.app.feature.trips.TripsScreen
import it.halimeo.app.feature.settings.SettingsScreen
import it.halimeo.app.feature.settings.SettingsScreenState
import it.halimeo.app.feature.settings.SettingsScreenVisuals
import it.halimeo.app.ui.components.navigation.FloatingNavItem
import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*
import it.halimeo.app.ui.backgrounds.*
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun HaliMeoRoot() {
    val ctx= LocalContext.current; val activity=ctx as ComponentActivity
    val session=remember{SessionStore(ctx)}; val repo=remember{DiaryRepository(ctx)}
    var signed by remember{mutableStateOf<Boolean?>(null)}; var displayName by remember{mutableStateOf("")}
    var pendingActivation by remember { mutableStateOf(false) }
    var currentUserId by remember { mutableStateOf("") }
    var focusUpdater by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val token = session.token()
        signed = !token.isNullOrBlank()
        displayName = session.name()
        currentUserId = session.userId()
        pendingActivation = !token.isNullOrBlank() && !session.activated()
    }
    if(signed==null){Box(Modifier.fillMaxSize().background(if (isHaliMeoDark()) Color.Black else Color(0xFFF3F6FA)),contentAlignment=Alignment.Center){LoadingIndicator(modifier=Modifier.size(64.dp), color=MaterialTheme.colorScheme.primary)};return}
    if(signed==false){AuthScreen(
        onLogin={e,p,fail->activity.lifecycleScope.launch{
            runCatching{ApiClient.api.login(LoginRequest(e,p))}
                .onSuccess{
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }.onFailure{fail(it.message?: "Accesso non riuscito")}
        }},
        onRegister={n,e,p,fail->activity.lifecycleScope.launch{
            runCatching{ApiClient.api.register(RegisterRequest(e,p,n))}
                .onSuccess{
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }.onFailure{fail(it.message?: "Registrazione non riuscita")}
        }},
        onSocialLogin={provider,token,_,name,fail->activity.lifecycleScope.launch{
            runCatching { ApiClient.api.socialLogin(provider, SocialLoginRequest(token, null, name)) }
                .onSuccess {
                    session.save(it.accessToken,it.userId,it.displayName,it.activated)
                    displayName=it.displayName; currentUserId=it.userId
                    pendingActivation=!it.activated; signed=true
                }
                .onFailure { error -> fail(error.message?.substringAfter(": ")?.takeIf { it.isNotBlank() } ?: "Accesso $provider non riuscito. Riprova.") }
        }},
        backgroundChoice = customBackgroundColorState.value,
        reduceAnimations = reduceAnimationsState.value,
        dark = isHaliMeoDark(),
        strongSurfaceColor = frostedSurfaceStrongColor(),
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
        onFacebookLogin = { onToken, onCancel, onError ->
            val host = activity as? MainActivity
            if (host == null) onError("Accesso Facebook non disponibile.")
            else host.startFacebookLogin(onToken, onCancel, onError)
        }
    );return}
    if (pendingActivation) {
        InviteActivationScreen(
            onRedeem = { code, fail ->
                activity.lifecycleScope.launch {
                    val token = session.token()
                    if (token.isNullOrBlank()) {
                        fail("Sessione non disponibile. Accedi nuovamente.")
                    } else {
                        runCatching { ApiClient.api.redeem("Bearer $token", RedeemInviteRequest(code)) }
                            .onSuccess {
                                session.save(it.accessToken,it.userId,it.displayName,true)
                                displayName=it.displayName; currentUserId=it.userId
                                pendingActivation=false
                            }
                            .onFailure { error -> fail(error.message?.substringAfter(": ")?.takeIf { it.isNotBlank() } ?: "Codice invito non valido.") }
                    }
                }
            },
            onLogout = {
                activity.lifecycleScope.launch {
                    session.clear()
                    signed=false; pendingActivation=false; currentUserId=""; displayName=""
                }
            },
            edgeColor = frostedEdgeColor(),
            strongSurfaceColor = frostedSurfaceStrongColor(),
            textFieldColors = haliMeoTextFieldColors()
        )
        return
    }
    HaliMeoMainShell(
        activity = activity,
        ctx = ctx,
        session = session,
        repo = repo,
        displayName = displayName,
        currentUserId = currentUserId,
        focusUpdater = focusUpdater,
        onUpdaterFocused = { focusUpdater = false },
        onLogout = {
            activity.lifecycleScope.launch {
                val result = runCatching {
                    if (repo.hasPendingChanges()) repo.syncNow()
                }
                result.onSuccess {
                    session.clear()
                    signed = false
                    pendingActivation = false
                    currentUserId = ""
                    displayName = ""
                }.onFailure { error ->
                    Toast.makeText(
                        ctx,
                        "Prima di uscire sincronizza i ricordi in sospeso: ${error.localizedMessage ?: "server non raggiungibile"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    )
}
/**
 * Subtle Monet-tinted ambient light behind translucent surfaces.
 * The actual content remains crisp; the glow is a separate, non-interactive layer.
 */

