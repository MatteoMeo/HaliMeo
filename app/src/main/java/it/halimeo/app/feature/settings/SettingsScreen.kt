package it.halimeo.app.feature.settings

import it.halimeo.app.BuildConfig
import it.halimeo.app.MainActivity
import it.halimeo.app.R
import it.halimeo.app.decodeScaledBitmap
import it.halimeo.app.scheduleSpecialDateReminder
import it.halimeo.app.haliMeoPressScale
import it.halimeo.app.frostedEdgeColor
import it.halimeo.app.frostedSurfaceColor
import it.halimeo.app.frostedSurfaceStrongColor

import it.halimeo.app.feature.auth.requestGoogleCredential
import it.halimeo.app.core.platform.applyLauncherIcon
import it.halimeo.app.core.settings.readBackgroundBrightness
import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*
import it.halimeo.app.ui.components.SettingsCategoryIcon
import it.halimeo.app.ui.backgrounds.*
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import it.halimeo.app.feature.settings.SettingsPageLead
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.styropyr0.prismal.drawPrismalGlass
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import com.styropyr0.prismal.prismalGlassEffects
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import it.halimeo.app.HaliMeoMotion

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScreen(
    displayName: String,
    session: SessionStore,
    repo: DiaryRepository,
    activity: ComponentActivity,
    ctx: android.content.Context,
    focusUpdater: Boolean = false,
    onUpdaterFocused: () -> Unit = {},
    sharedState: SettingsScreenState,
    visuals: SettingsScreenVisuals
) {
    val customBackgroundColorState = sharedState.backgroundColor
    val customBackgroundUriState = sharedState.backgroundUri
    val backgroundBlurState = sharedState.backgroundBlur
    val backgroundOverlayState = sharedState.backgroundOverlay
    val backgroundBrightnessState = sharedState.backgroundBrightness
    val ambientLightState = sharedState.ambientLight
    val reduceAnimationsState = sharedState.reduceAnimations
    val reduceStaticEffectsState = sharedState.reduceStaticEffects
    val lastSyncAtState = sharedState.lastSyncAt
    val profilePhotoRefreshState = sharedState.profilePhotoRefresh
    val diaryEntries by repo.entries.collectAsState(initial = emptyList())
    val settingsFeedbackView = LocalView.current
    val pendingSyncCount = remember(diaryEntries) { diaryEntries.count { it.syncState != "SYNCED" || it.photoSyncState != "SYNCED" } }
    val lastSyncAt by lastSyncAtState
    var isOwner by remember { mutableStateOf<Boolean?>(null) }
    var developerUnlocked by remember { mutableStateOf(false) }
    var showDeveloperPinDialog by remember { mutableStateOf(false) }
    var developerPin by remember { mutableStateOf("") }
    var developerPinError by remember { mutableStateOf(false) }
    var serverBusy by remember { mutableStateOf(false) }
    var developerStatus by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val token = session.token()
        if (token.isNullOrBlank()) {
            isOwner = false
        } else {
            runCatching { ApiClient.api.me("Bearer $token") }
                .onSuccess { isOwner = it.isOwner }
                .onFailure {
                    isOwner = false
                }
        }

    }


    val settingsHaze = rememberHazeState()
    val settingsPrismalBackdrop = rememberPrismalGlassLayer()
    val settingsPrismalDensity = LocalDensity.current
    val settingsAccent = MaterialTheme.colorScheme.primary
    val settingsSecondary = MaterialTheme.colorScheme.secondary
    val settingsGlassTint = settingsAccent.copy(alpha = 0.26f).compositeOver(Color(0xFF29252F))
    val settingsGlassFallback = settingsAccent.copy(alpha = 0.32f).compositeOver(Color(0xFF17141D))
    val settingsAuthGlassStyle = remember(settingsAccent, settingsGlassTint, settingsGlassFallback) {
        HazeBlurStyle {
            // Keep the backdrop blur while avoiding a nearly opaque tint over it.
            // This reduces compositing overhead without removing the glass effect.
            backgroundColor(settingsGlassTint)
            colorEffects(listOf(HazeColorEffect.tint(settingsAccent.copy(alpha = 0.045f))))
            fallbackColorEffect(HazeColorEffect.tint(settingsGlassFallback))
        }
    }

    @Composable
    fun settingsLoginGlassSurface(radius: androidx.compose.ui.unit.Dp): Modifier =
        Modifier
            .hazeBlur(HazeInput.Sources(settingsHaze), settingsAuthGlassStyle)
            .background(settingsGlassBrush())
            .border(1.dp, settingsGlassEdgeColor(), RoundedCornerShape(radius))
            .drawPrismalGlass(
                backdrop = settingsPrismalBackdrop,
                shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(radius) },
                effects = prismalGlassEffects(settingsPrismalDensity, adaptiveLuminance = true, luminance = 0.12f),
                onDrawSurface = {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                settingsAccent.copy(alpha = 0.035f),
                                settingsSecondary.copy(alpha = 0.055f),
                                Color(0xFF101722).copy(alpha = 0.28f)
                            )
                        )
                    )
                }
            )

    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = MaterialTheme.colorScheme.primary
    var selectedSettingsPage by remember { mutableStateOf<String?>(null) }
    val generalPrefs = remember { ctx.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE) }
    val settingsScrollState = rememberScrollState()
    BackHandler(enabled = selectedSettingsPage != null) { selectedSettingsPage = null }
    LaunchedEffect(selectedSettingsPage) { settingsScrollState.scrollTo(0) }
    // Owner-only destinations are never left selected if the account is not the owner.
    LaunchedEffect(isOwner, selectedSettingsPage) {
        if (isOwner == false && selectedSettingsPage in setOf("invites", "developer")) {
            selectedSettingsPage = null
        }
    }
    val updateCenterRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(focusUpdater) {
        if (focusUpdater) {
            selectedSettingsPage = "appInfo"
            kotlinx.coroutines.delay(80)
            updateCenterRequester.bringIntoView()
            onUpdaterFocused()
        }
    }
    fun appInfoGlass(shape: RoundedCornerShape, radius: androidx.compose.ui.unit.Dp, elevation: androidx.compose.ui.unit.Dp): Modifier =
        Modifier.fillMaxWidth()
            .shadow(elevation, shape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF71829F).copy(alpha = 0.34f),
                        Color(0xFF3B506F).copy(alpha = 0.48f),
                        Color(0xFF202F49).copy(alpha = 0.68f)
                    )
                )
            )
            .border(1.dp, Color(0xFFC7D5EC).copy(alpha = 0.20f), shape)

    Box(Modifier.fillMaxSize()) {
        if (selectedSettingsPage == "appInfo") {
            Column(Modifier.fillMaxSize().background(Color.Transparent)) {
                SettingsRouteHeader(
                    selectedPage = "appInfo",
                    onBack = { selectedSettingsPage = null }
                )
                Column(
                    Modifier.weight(1f).fillMaxWidth()
                        .verticalScroll(settingsScrollState)
                        .padding(start = 8.dp, end = 8.dp, bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppInfoDetails(
                        activity = activity,
                        updateCenterRequester = updateCenterRequester,
                        heroGlassModifier = appInfoGlass(RoundedCornerShape(36.dp), 36.dp, 20.dp),
                        detailsGlassModifier = appInfoGlass(RoundedCornerShape(28.dp), 28.dp, 16.dp),
                        updaterGlassModifier = appInfoGlass(RoundedCornerShape(28.dp), 28.dp, 16.dp)
                    )
                }
            }
        } else {
        Column(Modifier.fillMaxSize().background(Color.Transparent).hazeSource(settingsHaze)) {
        if (selectedSettingsPage != null) {
            SettingsRouteHeader(
                selectedPage = selectedSettingsPage,
                onBack = { selectedSettingsPage = null }
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(settingsScrollState).padding(start = 8.dp, end = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        if (selectedSettingsPage == null) {
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        settingsGlassBrush()
                    )
                    .border(1.dp, frostedEdgeColor().copy(alpha = 0.34f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFB9C9E4), modifier = Modifier.size(17.dp))
                    Text("IL VOSTRO SPAZIO", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
                Text("Tutto al proprio posto.", color = Color(0xFFF2F5FB), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("Gestisci il diario condiviso, il tuo account e l'esperienza HaliMeo.", color = Color(0xFFD0D9E8), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.075f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("RICORDI", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(diaryEntries.size.toString(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.075f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("DA SINCRONIZZARE", color = Color(0xFFB9C9E4), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(pendingSyncCount.toString(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        SettingsProfileSection(
            displayName = displayName,
            session = session,
            repo = repo,
            activity = activity,
            context = ctx,
            reduceAnimations = reduceAnimationsState.value,
            sharedState = sharedState,
            visuals = visuals,
            selectedPage = selectedSettingsPage,
            onSelectPage = { selectedSettingsPage = "profile" },
            glassSurfaceModifier = settingsLoginGlassSurface(28.dp)
        )

        SettingsInvitesSection(
            isOwner = isOwner,
            session = session,
            activity = activity,
            context = ctx,
            reduceAnimations = reduceAnimationsState.value,
            visuals = visuals,
            selectedPage = selectedSettingsPage,
            onSelectPage = { selectedSettingsPage = "invites" },
            glassSurfaceModifier = settingsLoginGlassSurface(28.dp)
        )

                SettingsAppearanceSection(
            context = ctx,
            activity = activity,
            sharedState = sharedState,
            visuals = visuals,
            selectedPage = selectedSettingsPage,
            onSelectPage = { selectedSettingsPage = "appearance" },
            glassSurfaceModifier = settingsLoginGlassSurface(28.dp),
            generalPrefs = generalPrefs
        )

                SettingsSpecialDatesSection(
            context = ctx,
            generalPrefs = generalPrefs,
            visuals = visuals,
            selectedPage = selectedSettingsPage,
            onSelectPage = { selectedSettingsPage = "date" },
            glassSurfaceModifier = settingsLoginGlassSurface(28.dp),
            reduceAnimations = reduceAnimationsState.value
        )

        SettingsSyncSection(
            repo = repo,
            activity = activity,
            context = ctx,
            pendingSyncCount = pendingSyncCount,
            sharedState = sharedState,
            visuals = visuals,
            selectedPage = selectedSettingsPage,
            onSelectPage = { selectedSettingsPage = "sync" },
            glassSurfaceModifier = settingsLoginGlassSurface(28.dp),
            reduceAnimations = reduceAnimationsState.value
        )

                if (selectedSettingsPage == null) {
            val appInfoInteraction = remember { MutableInteractionSource() }
            Card(
                modifier = Modifier.fillMaxWidth()
                    .haliMeoPressScale(appInfoInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsAppInfoPress")
                    .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                    .clip(RoundedCornerShape(28.dp))
                    .then(settingsLoginGlassSurface(28.dp))
                    .clickable(interactionSource = appInfoInteraction, indication = LocalIndication.current) { selectedSettingsPage = "appInfo" }
                    .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                        SettingsCategoryIcon(Icons.Default.Info, Color(0xFF399FC5))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("INFORMAZIONI APP", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("Versione, dettagli e aggiornamenti", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("v${BuildConfig.VERSION_NAME}", color = accentText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Informazioni app", tint = accentText)
                }
            }
        }

        if (isOwner == true && (selectedSettingsPage == null || selectedSettingsPage == "developer")) {
        Card(
            modifier = Modifier.fillMaxWidth()
                
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(settingsLoginGlassSurface(28.dp))
                .clickable { if (developerUnlocked) selectedSettingsPage = "developer" else { showDeveloperPinDialog = true; developerPin = ""; developerPinError = false } }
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
                        Text(if (developerUnlocked && selectedSettingsPage == "developer") "Pannello sviluppatore" else if (developerUnlocked) "Strumenti avanzati sbloccati" else "Strumenti avanzati e configurazione server", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(if (developerUnlocked) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Lock, contentDescription = null, tint = accentText)
                }
                if (developerUnlocked && selectedSettingsPage == "developer") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsPageLead(Icons.Default.Terminal, "Diagnostica avanzata", "Strumenti riservati per verificare la sincronizzazione e raccogliere informazioni tecniche.")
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
                                val report = "HaliMeo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nPackage: ${BuildConfig.APPLICATION_ID}\nServer: ${ApiClient.baseUrl()}\nRicordi locali: ${diaryEntries.size}\nIn attesa di sync: $pendingSyncCount"
                                ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Diagnostica HaliMeo", report))
                                Toast.makeText(ctx, "Diagnostica copiata", Toast.LENGTH_SHORT).show()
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
                        selectedSettingsPage = "developer"
                        showDeveloperPinDialog = false
                        developerPin = ""
                    } else {
                        developerPinError = true
                    }
                }
            )
        }

    }
}

}
}
}
