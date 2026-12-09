package it.halimeo.app.feature.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import it.halimeo.app.MainActivity
import it.halimeo.app.decodeScaledBitmap
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.data.SessionStore
import it.halimeo.app.frostedEdgeColor
import it.halimeo.app.feature.auth.requestGoogleCredential
import it.halimeo.app.haliMeoPressScale
import it.halimeo.app.network.*
import it.halimeo.app.ui.components.SettingsCategoryIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsProfileSection(
    displayName: String,
    session: SessionStore,
    repo: DiaryRepository,
    activity: ComponentActivity,
    context: android.content.Context,
    reduceAnimations: Boolean,
    sharedState: SettingsScreenState,
    visuals: SettingsScreenVisuals,
    selectedPage: String?,
    onSelectPage: () -> Unit,
    glassSurfaceModifier: Modifier
) {
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = MaterialTheme.colorScheme.primary
    var accountEmail by remember { mutableStateOf("") }
    var linkedSocialIdentities by remember { mutableStateOf<List<SocialIdentity>>(emptyList()) }
    var accountSecurityBusy by remember { mutableStateOf(false) }
    var profileAccountId by remember { mutableStateOf("") }
    val generalPrefs = remember { context.getSharedPreferences("halimeo_preferences", android.content.Context.MODE_PRIVATE) }
    LaunchedEffect(Unit) {
        profileAccountId = session.userId()
        val token = session.token()
        if (!token.isNullOrBlank()) {
            runCatching { ApiClient.api.socialIdentities("Bearer $token") }
                .onSuccess {
                    accountEmail = it.email
                    linkedSocialIdentities = it.identities
                }
                .onFailure {
                    accountEmail = ""
                    linkedSocialIdentities = emptyList()
                }
        }
    }

        val profilePrefs = remember(profileAccountId) {
            context.getSharedPreferences("halimeo_profile_$profileAccountId", android.content.Context.MODE_PRIVATE)
        }
        var profilePhotoUri by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_photo_uri", null)) }
        var profilePhotoUploadedUri by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_photo_uploaded_uri", null)) }
        var profileUploadBusy by remember { mutableStateOf(false) }
        var profileNickname by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_nickname", displayName) ?: displayName) }
        var profileAbout by remember(profileAccountId) { mutableStateOf(profilePrefs.getString("profile_about", "") ?: "") }
        var isProfileEditing by remember(profileAccountId) {
            mutableStateOf(
                !profilePrefs.getBoolean(
                    "profile_saved",
                    profilePrefs.contains("profile_nickname") || profilePrefs.contains("profile_about") || profilePrefs.contains("profile_photo_uri")
                )
            )
        }
    
        LaunchedEffect(profileAccountId) {
            if (profileAccountId.isBlank()) return@LaunchedEffect
            val token = session.token() ?: return@LaunchedEffect
            if (!profilePrefs.getBoolean("profile_migrated", false)) {
                val legacyNickname = generalPrefs.getString("profile_nickname", null)
                val legacyAbout = generalPrefs.getString("profile_about", null)
                val legacyPhoto = generalPrefs.getString("profile_photo_uri", null)
                if (legacyNickname != null || legacyAbout != null || legacyPhoto != null) {
                    val migratedNickname = legacyNickname?.takeIf { it.isNotBlank() } ?: displayName
                    val migratedAbout = legacyAbout.orEmpty()
                    profilePrefs.edit()
                        .putString("profile_nickname", migratedNickname)
                        .putString("profile_about", migratedAbout)
                        .putString("profile_photo_uri", legacyPhoto)
                        .putBoolean("profile_saved", true)
                        .apply()
                    profileNickname = migratedNickname
                    profileAbout = migratedAbout
                    profilePhotoUri = legacyPhoto
                    runCatching {
                        ApiClient.api.updateProfile(
                            "Bearer $token",
                            ProfileUpdateRequest(migratedNickname, migratedAbout)
                        )
                    }
                }
                generalPrefs.edit()
                    .remove("profile_nickname")
                    .remove("profile_about")
                    .remove("profile_photo_uri")
                    .remove("profile_photo_uploaded_uri")
                    .remove("profile_saved")
                    .apply()
                profilePrefs.edit().putBoolean("profile_migrated", true).apply()
            }
            runCatching { ApiClient.api.profile("Bearer $token") }
                .onSuccess { profile ->
                    profileNickname = profile.nickname
                    profileAbout = profile.about
                    profilePrefs.edit()
                        .putString("profile_nickname", profile.nickname)
                        .putString("profile_about", profile.about)
                        .apply()
                }
        }
        val profilePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                profilePhotoUri = uri.toString()
                profilePrefs.edit().putString("profile_photo_uri", uri.toString()).apply()
            }
        }
        val profilePhotoBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, profilePhotoUri, context) {
            value = if (selectedPage == "profile") profilePhotoUri?.let { decodeScaledBitmap(context, it, maxDimension = 320) } else null
        }

        if (selectedPage == null || selectedPage == "profile") {
        val profileCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(profileCardInteraction, reduceMotion = reduceAnimations, pressedScale = 0.985f, label = "settingsProfilePress")
                
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(glassSurfaceModifier)
                .clickable(interactionSource = profileCardInteraction, indication = LocalIndication.current) { onSelectPage() }
                .border(1.dp, frostedEdgeColor().copy(alpha = 0.42f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.AccountCircle, Color(0xFF4389E8))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("PROFILO E ACCOUNT", color = accentText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        if (selectedPage == null) Text("Il vostro account e la foto profilo", color = secondaryText, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Profilo e account", tint = accentText)
                }
                }
                if (selectedPage == "profile") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsPageLead(Icons.Default.Person, "Il tuo profilo", "Gestisci la tua identità, la foto e le informazioni associate all’account.")
                // Profile hero: a larger portrait and clearer identity hierarchy, matching the login glass language.
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            settingsGlassBrush()
                        )
                        .border(1.dp, frostedEdgeColor().copy(alpha = 0.30f), RoundedCornerShape(30.dp))
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        modifier = Modifier.size(112.dp).clickable(enabled = isProfileEditing) { profilePhotoPicker.launch(arrayOf("image/*")) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (profilePhotoBitmap != null) {
                                Image(bitmap = profilePhotoBitmap!!.asImageBitmap(), contentDescription = "Foto profilo", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                            } else {
                                Icon(Icons.Default.AddAPhoto, contentDescription = "Aggiungi foto profilo", tint = accentText, modifier = Modifier.size(38.dp))
                            }
                        }
                    }
                    if (isProfileEditing) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(accentText)
                                .border(2.dp, Color(0xFF26344B), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Cambia foto profilo", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(17.dp))
                        }
                    }
                    }
                    Text(
                        if (profileNickname.isBlank()) displayName else profileNickname,
                        color = primaryText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        accountEmail.ifBlank { "Account HaliMeo" },
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (isProfileEditing) "Tocca la foto per cambiarla" else "Profilo personale",
                        color = accentText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text("I ricordi vengono salvati sul dispositivo prima della sincronizzazione.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                if (isProfileEditing) {
                    OutlinedTextField(value = profileNickname, onValueChange = { profileNickname = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), label = { Text("Nome o soprannome") }, singleLine = true,
                        colors = visuals.textFieldColors)
                    OutlinedTextField(value = profileAbout, onValueChange = { profileAbout = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), label = { Text("Una piccola descrizione") }, placeholder = { Text("Es. collezionisti di ricordi dal 2024") }, minLines = 2, maxLines = 3,
                        colors = visuals.textFieldColors)
                    Button(
                        enabled = !profileUploadBusy,
                        onClick = {
                            profileUploadBusy = true
                            activity.lifecycleScope.launch {
                                val result = runCatching {
                                    profilePrefs.edit()
                                        .putString("profile_nickname", profileNickname.trim())
                                        .putString("profile_about", profileAbout.trim())
                                        .putBoolean("profile_saved", true)
                                        .apply()
                                    val token = session.token() ?: throw IllegalStateException("Sessione non disponibile.")
                                    ApiClient.api.updateProfile(
                                        "Bearer $token",
                                        ProfileUpdateRequest(profileNickname.trim(), profileAbout.trim())
                                    )
                                    val selectedPhoto = profilePhotoUri
                                    if (!selectedPhoto.isNullOrBlank() && selectedPhoto != profilePhotoUploadedUri) {
                                        repo.uploadProfilePhoto(selectedPhoto)
                                        profilePhotoUploadedUri = selectedPhoto
                                        profilePrefs.edit().putString("profile_photo_uploaded_uri", selectedPhoto).apply()
                                        sharedState.profilePhotoRefresh.value++
                                    }
                                }
                                result.onSuccess {
                                    isProfileEditing = false
                                    Toast.makeText(context, "Profilo e foto sincronizzati", Toast.LENGTH_SHORT).show()
                                }.onFailure { error ->
                                    Toast.makeText(context, "Impossibile sincronizzare la foto profilo: ${error.localizedMessage ?: "errore"}", Toast.LENGTH_LONG).show()
                                }
                                profileUploadBusy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (profileUploadBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (profileUploadBusy) "Sincronizzazione…" else "Salva profilo")
                    }
                    Text("La foto profilo viene sincronizzata e mostrata accanto ai ricordi pubblicati da questo account.", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                } else {
                    if (profileAbout.isNotBlank()) {
                        Text(profileAbout, color = secondaryText, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { isProfileEditing = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Modifica profilo")
                    }
                }
                // Account security lives with the profile, not in a separate legacy settings page.
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceColor)
                        .border(1.dp, visuals.edgeColor.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = accentText)
                        Text("ACCESSO E SICUREZZA", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("Email dell'account", color = secondaryText, style = MaterialTheme.typography.labelSmall)
                    Text(
                        accountEmail.ifBlank { "Informazioni account non disponibili" },
                        color = primaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Text("ACCOUNT COLLEGATI", color = secondaryText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    listOf("google" to "Google", "facebook" to "Facebook").forEach { (provider, label) ->
                        val identity = linkedSocialIdentities.firstOrNull { it.provider.equals(provider, ignoreCase = true) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (provider == "google") "G" else "f", color = accentText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(label, color = primaryText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(identity?.email ?: "Nessun account collegato", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (identity != null) Color(0xFF55B98A) else MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    if (identity != null) "Collegato" else "Non collegato",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = if (identity != null) Color(0xFF55B98A) else secondaryText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (linkedSocialIdentities.none { it.provider.equals("facebook", ignoreCase = true) }) {
                        OutlinedButton(
                            enabled = !accountSecurityBusy,
                            onClick = {
                                val hostActivity = activity as? MainActivity
                                if (hostActivity == null) {
                                    Toast.makeText(context, "Accesso Facebook non disponibile.", Toast.LENGTH_SHORT).show()
                                } else {
                                    accountSecurityBusy = true
                                    hostActivity.startFacebookLogin(
                                        onToken = { token ->
                                            activity.lifecycleScope.launch {
                                                runCatching {
                                                    ApiClient.api.linkSocialIdentity(
                                                        "Bearer ${session.token().orEmpty()}",
                                                        "facebook",
                                                        SocialLoginRequest(token, displayName = displayName)
                                                    )
                                                    ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}")
                                                }.onSuccess {
                                                    accountEmail = it.email
                                                    linkedSocialIdentities = it.identities
                                                    Toast.makeText(context, "Account Facebook collegato", Toast.LENGTH_SHORT).show()
                                                }.onFailure { error ->
                                                    Toast.makeText(context, error.localizedMessage ?: "Impossibile collegare Facebook", Toast.LENGTH_LONG).show()
                                                }
                                                accountSecurityBusy = false
                                            }
                                        },
                                        onFacebookCancel = { accountSecurityBusy = false },
                                        onFacebookError = { message ->
                                            accountSecurityBusy = false
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Collega account Facebook")
                        }
                    }
                    if (linkedSocialIdentities.none { it.provider.equals("google", ignoreCase = true) }) {
                        OutlinedButton(
                            enabled = !accountSecurityBusy,
                            onClick = {
                                accountSecurityBusy = true
                                activity.lifecycleScope.launch {
                                    runCatching {
                                        val googleCredential = requestGoogleCredential(activity)
                                        ApiClient.api.linkSocialIdentity(
                                            "Bearer ${session.token().orEmpty()}",
                                            "google",
                                            SocialLoginRequest(googleCredential.idToken, displayName = googleCredential.displayName)
                                        )
                                        ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}")
                                    }.onSuccess {
                                        accountEmail = it.email
                                        linkedSocialIdentities = it.identities
                                        Toast.makeText(context, "Account Google collegato", Toast.LENGTH_SHORT).show()
                                    }.onFailure { error ->
                                        Toast.makeText(context, error.localizedMessage ?: "Impossibile collegare Google", Toast.LENGTH_LONG).show()
                                    }
                                    accountSecurityBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Collega account Google")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            accountSecurityBusy = true
                            activity.lifecycleScope.launch {
                                runCatching { ApiClient.api.socialIdentities("Bearer ${session.token().orEmpty()}") }
                                    .onSuccess {
                                        accountEmail = it.email
                                        linkedSocialIdentities = it.identities
                                    }
                                    .onFailure {
                                        Toast.makeText(context, "Impossibile aggiornare lo stato degli account collegati", Toast.LENGTH_SHORT).show()
                                    }
                                accountSecurityBusy = false
                            }
                        },
                        enabled = !accountSecurityBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (accountSecurityBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Aggiorna stato account")
                    }
                    Text(
                        "Il recupero password avviene dalla schermata di accesso. I collegamenti social saranno gestibili da qui dopo l'attivazione dei provider nell'app.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                    }
                }
            }
        }


        }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsInvitesSection(
    isOwner: Boolean?,
    session: SessionStore,
    activity: ComponentActivity,
    context: android.content.Context,
    reduceAnimations: Boolean,
    visuals: SettingsScreenVisuals,
    selectedPage: String?,
    onSelectPage: () -> Unit,
    glassSurfaceModifier: Modifier
) {
    val settingsAccent = MaterialTheme.colorScheme.primary
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentText = MaterialTheme.colorScheme.primary
    var inviteCode by remember { mutableStateOf("") }
    var inviteBusy by remember { mutableStateOf(false) }
    var inviteMessage by remember { mutableStateOf("") }

        if (isOwner == true && (selectedPage == null || selectedPage == "invites")) {
        val invitesCardInteraction = remember { MutableInteractionSource() }
        Card(
            modifier = Modifier.fillMaxWidth()
                .haliMeoPressScale(invitesCardInteraction, reduceMotion = reduceAnimations, pressedScale = 0.985f, label = "settingsInvitesPress")
                
                .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(28.dp))
                .then(glassSurfaceModifier)
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.045f), Color.Transparent, settingsAccent.copy(alpha = 0.035f))))
                .clickable(interactionSource = invitesCardInteraction, indication = LocalIndication.current) { onSelectPage() }
                .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.24f), RoundedCornerShape(28.dp))
                ,
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedPage == null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsCategoryIcon(Icons.Default.MarkEmailRead, Color(0xFFEA9842))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("INVITI", color = accentText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        if (selectedPage == null) Text("Crea e condividi un invito privato", color = secondaryText, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Apri Inviti", tint = accentText)
                }
                }
                if (selectedPage == "invites") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsPageLead(Icons.Default.MarkEmailRead, "Accesso su invito", "Crea un codice privato, condividilo e controlla chi può entrare nel vostro spazio.")
                Text("Crea un codice monouso valido 7 giorni e condividilo direttamente dal telefono.", color = secondaryText)

                when (isOwner) {
                    null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Verifica dei permessi…", color = secondaryText)
                    }
                    true -> {
                        Button(
                            enabled = !inviteBusy,
                            onClick = {
                                inviteBusy = true
                                inviteMessage = ""
                                inviteCode = ""
                                activity.lifecycleScope.launch {
                                    val token = session.token()
                                    if (token.isNullOrBlank()) {
                                        inviteMessage = "Sessione scaduta. Accedi di nuovo."
                                        inviteBusy = false
                                    } else {
                                        runCatching { ApiClient.api.createInvite("Bearer $token", InviteRequest()) }
                                            .onSuccess {
                                                inviteCode = it.inviteCode
                                                inviteMessage = "Invito creato. Valido per 7 giorni e utilizzabile una sola volta."
                                            }
                                            .onFailure {
                                                inviteMessage = "Non sono riuscito a creare l'invito. Controlla la connessione e riprova."
                                            }
                                        inviteBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (inviteBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (inviteBusy) "Creo l'invito…" else "Genera codice d'invito")
                        }

                        if (inviteCode.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(1.dp, visuals.edgeColor, RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = visuals.strongSurfaceColor)
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("IL TUO CODICE", color = accentText, style = MaterialTheme.typography.labelLarge)
                                    SelectionContainer { Text(inviteCode, color = primaryText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Codice invito HaliMeo", inviteCode))
                                                Toast.makeText(context, "Codice copiato", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copia")
                                        }
                                        Button(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "Ti invito su HaliMeo! Inserisci questo codice nell'app per registrarti: $inviteCode")
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Condividi invito HaliMeo"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Condividi")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    false -> Text(
                        if (inviteMessage.isNotBlank()) inviteMessage else "La creazione degli inviti è riservata al proprietario.",
                        color = secondaryText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                    }
                }

                if (inviteMessage.isNotBlank() && isOwner != false) {
                    Text(inviteMessage, color = if (inviteCode.isNotBlank()) accentText else secondaryText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        }
}
