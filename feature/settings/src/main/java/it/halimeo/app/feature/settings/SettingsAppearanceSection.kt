package it.halimeo.app.feature.settings

import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import it.halimeo.app.core.platform.applyLauncherIcon
import it.halimeo.app.haliMeoPressScale
import it.halimeo.app.core.settings.readBackgroundBrightness
import it.halimeo.app.data.SessionStore
import it.halimeo.app.ui.components.SettingsCategoryIcon
import it.halimeo.app.ui.backgrounds.*
import it.halimeo.app.feature.auth.haliMeoAuthBackdrop
import java.io.File
import kotlinx.coroutines.flow.first

/**
 * Theme Center: appearance choices, accent palette, icon selection and performance controls.
 * UI state stays local; settings that affect the whole app flow through SettingsScreenState.
 */
@Composable
fun SettingsAppearanceSection(
    context: Context,
    activity: ComponentActivity,
    sharedState: SettingsScreenState,
    visuals: SettingsScreenVisuals,
    selectedPage: String?,
    onSelectPage: () -> Unit,
    glassSurfaceModifier: Modifier,
    generalPrefs: android.content.SharedPreferences,
    iconResources: Map<String, Int>
) {
    val customBackgroundColorState = sharedState.backgroundColor
    val customBackgroundUriState = sharedState.backgroundUri
    val backgroundBlurState = sharedState.backgroundBlur
    val backgroundOverlayState = sharedState.backgroundOverlay
    val backgroundBrightnessState = sharedState.backgroundBrightness
    val ambientLightState = sharedState.ambientLight
    val reduceAnimationsState = sharedState.reduceAnimations
    val reduceStaticEffectsState = sharedState.reduceStaticEffects
    val settingsAccent = MaterialTheme.colorScheme.primary
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = settingsAccent
    val settingsSecondary = MaterialTheme.colorScheme.secondary
    val appearanceFeedbackView = LocalView.current
    var backgroundColor by remember { mutableStateOf(generalPrefs.getString("background_color", "default") ?: "default") }
    var selectedAppIcon by remember { mutableStateOf(generalPrefs.getString("app_icon_variant", "ocean") ?: "ocean") }
    var backgroundPhoto by remember { mutableStateOf(generalPrefs.getString("background_photo", null)) }
    var backgroundBlur by remember { mutableFloatStateOf(generalPrefs.getFloat("background_blur", 0f)) }
    var backgroundOverlay by remember { mutableFloatStateOf(generalPrefs.getFloat("background_overlay", 0.48f)) }
    var backgroundBrightness by remember { mutableFloatStateOf(readBackgroundBrightness(generalPrefs)) }

    fun saveBackgroundTuning() {
        generalPrefs.edit()
            .putFloat("background_blur", backgroundBlur)
            .putFloat("background_overlay", backgroundOverlay)
            .putFloat("background_brightness_percent", backgroundBrightness)
            .apply()
        backgroundBlurState.value = backgroundBlur
        backgroundOverlayState.value = backgroundOverlay
        backgroundBrightnessState.value = backgroundBrightness
    }

    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            backgroundPhoto = uri.toString()
            customBackgroundUriState.value = uri.toString()
            customBackgroundColorState.value = "photo"
            backgroundColor = "photo"
            generalPrefs.edit().putString("background_photo", uri.toString()).putString("background_color", "photo").apply()
        }
    }

    LaunchedEffect(customBackgroundColorState.value) {
        if (customBackgroundColorState.value != backgroundColor) {
            backgroundColor = customBackgroundColorState.value
            backgroundPhoto = null
        }
    }

        if (selectedPage == null || selectedPage == "appearance") {
        val appearanceCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(appearanceCardInteraction, reduceMotion = reduceAnimationsState.value, pressedScale = 0.985f, label = "settingsAppearancePress")
                
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(glassSurfaceModifier)
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.055f), Color.Transparent, settingsAccent.copy(alpha = 0.045f))))
                .border(1.dp, visuals.edgeColor.copy(alpha = 0.38f), RoundedCornerShape(28.dp))
                
                .clickable(interactionSource = appearanceCardInteraction, indication = LocalIndication.current) { onSelectPage() },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.Palette, Color(0xFF9A78E8))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("THEME CENTER", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedPage == null) Text("Sfondi, accenti e fluidità", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Theme Center", tint = accentText)
                }
                }
                if (selectedPage == "appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsPageLead(Icons.Default.Palette, "La tua atmosfera", "Personalizza sfondo, accenti e comportamento visivo senza perdere coerenza tra le schermate.", edgeColor = visuals.edgeColor)
                Text("PERSONALIZZA IL VETRO", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                Text("Un sistema visivo coerente: sfondo, luce, accenti e superfici satin.", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                var themeCenterTab by remember { mutableStateOf("atmosphere") }
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceColor, RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f), RoundedCornerShape(22.dp))
                        .padding(4.dp),
                    space = 3.dp
                ) {
                    listOf("atmosphere" to "Sfondo", "colors" to "Accenti", "fluidity" to "Prestazioni").forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = themeCenterTab == item.first,
                            onClick = {
                                appearanceFeedbackView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                themeCenterTab = item.first
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, 3, RoundedCornerShape(16.dp)),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                activeContentColor = MaterialTheme.colorScheme.onSurface,
                                activeBorderColor = Color.Transparent,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = secondaryText,
                                inactiveBorderColor = Color.Transparent
                            )
                        ) { Text(item.second, maxLines = 1, fontWeight = if (themeCenterTab == item.first) FontWeight.SemiBold else FontWeight.Medium) }
                    }
                }
                if (themeCenterTab == "atmosphere") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(
                            Color(0xFF8FA5C5).copy(alpha = 0.14f),
                            Color(0xFF435673).copy(alpha = 0.20f),
                            Color(0xFF26364F).copy(alpha = 0.30f)
                        )))
                        .border(1.dp, visuals.edgeColor.copy(alpha = 0.34f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Atmosfera statica", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Scegli una sola atmosfera: resta attiva finché non decidi di cambiarla. Nessun cambio automatico in background.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                val activeAtmosphere = haliMeoAnimatedAtmosphere(backgroundColor, reduceAnimationsState.value)
                Box(
                    Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(26.dp))
                        .background(
                            it.halimeo.app.feature.auth.haliMeoAuthBackdrop(backgroundColor, reduceAnimationsState.value, visuals.dark)
                        )
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                ) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 18.dp).size(92.dp)
                            .background(Brush.radialGradient(listOf(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f), Color.Transparent)), CircleShape)
                    )
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ANTEPRIMA DEL VOSTRO SPAZIO", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
                        Row(
                            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(19.dp))
                                .then(glassSurfaceModifier)
                                .border(1.dp, Color(0xFFD8E5F8).copy(alpha = 0.34f), RoundedCornerShape(19.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("HaliMeo", color = if (visuals.dark) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("Un posto solo vostro.", color = if (visuals.dark) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = if (visuals.dark) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Atmosfera e profondità", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Regola quanto la luce colorata emerge dietro le superfici satin.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${(ambientLightState.floatValue * 100).toInt()}%", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                var ambientIntensity by remember { mutableFloatStateOf(ambientLightState.floatValue) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Soffice", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = ambientIntensity,
                        onValueChange = {
                            ambientIntensity = it
                            ambientLightState.floatValue = it
                        },
                        onValueChangeFinished = {
                            context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                .edit().putFloat("ambient_light_intensity", ambientIntensity).apply()
                        },
                        valueRange = 0f..1f,
                        steps = 8,
                        modifier = Modifier.weight(1f).height(40.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = secondaryText.copy(alpha = 0.28f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        )
                    )
                    Text("Avvolgente", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                }
                Text("Atmosfere", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Sfondi scuri e sfumature morbide, progettati per far emergere le schede traslucide.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                val atmosphereOptions = remember {
                    listOf(
                    "aurora" to "Aurora",
                    "deep_ocean" to "Oceano",
                    "sunset" to "Tramonto",
                    "forest" to "Foresta",
                    "amethyst" to "Ametista",
                    "graphite" to "Grafite",
                    "ruby" to "Rubino",
                    "citrus" to "Agrumi",
                    "arctic" to "Artico",
                    "copper" to "Rame",
                    "lavender_mist" to "Lavanda",
                    "emerald" to "Smeraldo"
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(atmosphereOptions, key = { it.first }) { option ->
                        val colors = remember(option.first) { haliMeoAtmosphere(option.first)!! }
                        Column(
                            modifier = Modifier.width(86.dp).clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    appearanceFeedbackView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    backgroundColor = option.first
                                    backgroundPhoto = null
                                    customBackgroundColorState.value = option.first
                                    customBackgroundUriState.value = null
                                    context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("background_color", option.first)
                                        .remove("background_photo")
                                        .apply()
                                }.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(20.dp))
                                    .background(Brush.linearGradient(listOf(colors.top, colors.primary, colors.secondary, colors.bottom)))
                                    .border(
                                        if (backgroundColor == option.first) 2.dp else 1.dp,
                                        if (backgroundColor == option.first) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f),
                                        RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(42.dp).background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.26f), Color.Transparent)), CircleShape))
                                Box(
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.82f).padding(bottom = 7.dp).height(13.dp)
                                        .clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.24f))
                                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                                )
                                if (backgroundColor == option.first) {
                                    Icon(Icons.Default.Check, contentDescription = "Selezionato", tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                            }
                            Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (backgroundColor == option.first) primaryText else secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                if (themeCenterTab == "colors") {
                Text("Colore d’accento", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val backgroundOptions = remember {
                    listOf(
                    "default" to "Predefinito", "blue" to "Blu", "lavender" to "Lavanda",
                    "mint" to "Menta", "rose" to "Rosa", "amber" to "Ambra",
                    "coral" to "Corallo", "red" to "Rosso", "orange" to "Arancione",
                    "yellow" to "Giallo", "green" to "Verde", "teal" to "Ottanio",
                    "cyan" to "Ciano", "indigo" to "Indaco", "violet" to "Viola",
                    "magenta" to "Magenta", "plum" to "Prugna", "turquoise" to "Turchese",
                    "lime" to "Lime", "gold" to "Oro", "navy" to "Blu notte",
                    "sky" to "Azzurro", "peach" to "Pesca", "fuchsia" to "Fucsia", "slate" to "Ardesia"
                    )
                }
                val accentSwatches = remember {
                    mapOf(
                    "blue" to Color(0xFF3E91FF), "lavender" to Color(0xFF8878FF),
                    "mint" to Color(0xFF2F9DAB), "rose" to Color(0xFFD66A9B),
                    "amber" to Color(0xFFFFB547), "coral" to Color(0xFFFF786B),
                    "red" to Color(0xFFFF525F), "orange" to Color(0xFFFF8A35),
                    "yellow" to Color(0xFFE3C84B), "green" to Color(0xFF58C98D),
                    "teal" to Color(0xFF31C7B3), "cyan" to Color(0xFF45C8E8),
                    "indigo" to Color(0xFF6575F5), "violet" to Color(0xFFB17CFF),
                    "magenta" to Color(0xFFE56CCB), "plum" to Color(0xFF9B59B6),
                    "turquoise" to Color(0xFF20B8AA), "lime" to Color(0xFF9ACD32),
                    "gold" to Color(0xFFD4A017), "navy" to Color(0xFF315A9B),
                    "sky" to Color(0xFF62B6E8), "peach" to Color(0xFFFFB38A),
                    "fuchsia" to Color(0xFFE84393), "slate" to Color(0xFF78909C)
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(backgroundOptions, key = { it.first }) { option ->
                        val swatch = accentSwatches[option.first] ?: MaterialTheme.colorScheme.primary
                        Column(
                            modifier = Modifier.width(64.dp).clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    backgroundColor = option.first
                                    backgroundPhoto = null
                                    customBackgroundColorState.value = option.first
                                    customBackgroundUriState.value = null
                                    context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("background_color", option.first)
                                        .remove("background_photo")
                                        .apply()
                                }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(42.dp).clip(CircleShape).background(swatch)
                                    .border(
                                        width = if (backgroundColor == option.first) 2.dp else 1.dp,
                                        color = if (backgroundColor == option.first) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (backgroundColor == option.first) {
                                    Icon(Icons.Default.Check, contentDescription = "Selezionato", tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                            }
                            Text(option.second, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (backgroundColor == option.first) primaryText else secondaryText, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text("L'accento colora icone, indicatori e controlli; lo sfondo resta stabile per mantenere profondità e contrasto.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                val iconChoices = remember {
                    listOf(
                    Triple("ocean", "Ametista", iconResources.getValue("ocean")),
                    Triple("pearl", "Perla", iconResources.getValue("pearl")),
                    Triple("graphite", "Grafite", iconResources.getValue("graphite")),
                    Triple("aurora", "Blu", iconResources.getValue("aurora")),
                    Triple("lavender", "Viola", iconResources.getValue("lavender")),
                    Triple("mint", "Laguna", iconResources.getValue("mint")),
                    Triple("rose", "Tramonto", iconResources.getValue("rose")),
                    Triple("orchid", "Orchidea", iconResources.getValue("orchid")),
                    Triple("starlight", "Stellata", iconResources.getValue("starlight"))
                    )
                }
                val selectedIconLabel = iconChoices.firstOrNull { it.first == selectedAppIcon }?.second ?: "Ametista"
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(visuals.surfaceColor)
                        .border(1.dp, visuals.edgeColor, RoundedCornerShape(24.dp))
                        .padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Icona HaliMeo", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Scegli come appare HaliMeo nella schermata Home.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                selectedIconLabel,
                                Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    iconChoices.chunked(3).forEach { choicesRow ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            choicesRow.forEach { (key, label, iconRes) ->
                                val selected = selectedAppIcon == key
                                Column(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                            RoundedCornerShape(18.dp)
                                        )
                                        .clickable {
                                            runCatching { applyLauncherIcon(context, key) }
                                                .onSuccess {
                                                    selectedAppIcon = key
                                                    generalPrefs.edit().putString("app_icon_variant", key).apply()
                                                    Toast.makeText(context, "Icona $label selezionata", Toast.LENGTH_SHORT).show()
                                                }
                                                .onFailure { error ->
                                                    android.util.Log.e("HaliMeoLauncher", "Cambio icona non riuscito per la variante $key", error)
                                                    Toast.makeText(context, "Non è stato possibile cambiare icona. Riprova.", Toast.LENGTH_LONG).show()
                                                }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    val iconPreview = remember(iconRes, context) {
                                        val drawable = requireNotNull(ContextCompat.getDrawable(context, iconRes)) {
                                            "Risorsa anteprima icona non disponibile"
                                        }
                                        android.graphics.Bitmap.createBitmap(
                                            192, 192, android.graphics.Bitmap.Config.ARGB_8888
                                        ).also { bitmap ->
                                            val canvas = android.graphics.Canvas(bitmap)
                                            drawable.setBounds(0, 0, canvas.width, canvas.height)
                                            drawable.draw(canvas)
                                        }.asImageBitmap()
                                    }
                                    Box(
                                        Modifier.size(66.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = iconPreview,
                                            contentDescription = "Icona HaliMeo $label",
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                        )
                                        if (selected) {
                                            Box(
                                                Modifier.align(Alignment.TopEnd)
                                                    .size(21.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Selezionata", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        label,
                                        color = if (selected) primaryText else secondaryText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                            repeat(3 - choicesRow.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Text("Il launcher potrebbe aggiornare l’icona dopo qualche secondo.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                if (themeCenterTab == "fluidity") {
                Text("Fluidità", color = primaryText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val prefs = context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE)
                var selectedRefreshRate by remember { mutableIntStateOf(prefs.getInt("preferred_refresh_rate", 0)) }
                var reduceAnimations by remember { mutableStateOf(prefs.getBoolean("reduce_animations", false)) }
                var reduceStaticEffects by remember { mutableStateOf(prefs.getBoolean("reduce_static_effects", false)) }
                Text("Frequenza di aggiornamento", color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceColor, RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                        .padding(4.dp),
                    space = 3.dp
                ) {
                    listOf(0, 48, 60, 90, 120).forEachIndexed { index, hz ->
                        SegmentedButton(
                            selected = selectedRefreshRate == hz,
                            onClick = {
                                selectedRefreshRate = hz
                                prefs.edit().putInt("preferred_refresh_rate", hz).apply()
                                activity.window.attributes = activity.window.attributes.apply { preferredRefreshRate = hz.toFloat() }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, 5, RoundedCornerShape(14.dp)),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                activeContentColor = MaterialTheme.colorScheme.onSurface,
                                activeBorderColor = Color.Transparent,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = secondaryText,
                                inactiveBorderColor = Color.Transparent
                            )
                        ) { Text(if (hz == 0) "Auto" else "$hz", maxLines = 1, fontWeight = if (selectedRefreshRate == hz) FontWeight.SemiBold else FontWeight.Medium) }
                    }
                }
                Text("Auto lascia a One UI la scelta dinamica della frequenza; i valori manuali possono aumentare i consumi.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Riduci le animazioni", color = primaryText, style = MaterialTheme.typography.bodyLarge)
                        Text("Transizioni più rapide e meno effetti di movimento.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = reduceAnimations, onCheckedChange = {
                        reduceAnimations = it
                        prefs.edit().putBoolean("reduce_animations", it).apply()
                        reduceAnimationsState.value = it
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        checkedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (visuals.dark) Color(0xFF555A63) else Color(0xFFD1D5DC),
                        uncheckedBorderColor = if (visuals.dark) Color(0xFF666C76) else Color(0xFFB8BEC8),
                        uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Riduci sfocatura e trasparenze", color = primaryText, style = MaterialTheme.typography.bodyLarge)
                        Text("Usa superfici più opache e leggere per migliorare la fluidità.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = reduceStaticEffects, onCheckedChange = {
                        reduceStaticEffects = it
                        prefs.edit().putBoolean("reduce_static_effects", it).apply()
                        reduceStaticEffectsState.value = it
                    }, colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        checkedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.96f),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = if (visuals.dark) Color(0xFF555A63) else Color(0xFFD1D5DC),
                        uncheckedBorderColor = if (visuals.dark) Color(0xFF666C76) else Color(0xFFB8BEC8),
                        uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ))
                }
                Text("Riduce gli effetti di sfocatura per privilegiare leggibilità e prestazioni.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    }
                }
            }
        }



        }
}
