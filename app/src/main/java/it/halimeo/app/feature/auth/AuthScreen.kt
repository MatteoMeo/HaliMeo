package it.halimeo.app.feature.auth

import it.halimeo.app.MainActivity
import it.halimeo.app.R

import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*
import it.halimeo.app.ui.backgrounds.*
import android.webkit.*
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.SurfaceProfile
import androidx.compose.ui.graphics.compositeOver
import androidx.credentials.exceptions.GetCredentialException
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@Composable
internal fun AuthScreen(
    onLogin: (String, String, (String) -> Unit) -> Unit,
    onRegister: (String, String, String, (String) -> Unit) -> Unit,
    onSocialLogin: (String, String, String?, String?, (String) -> Unit) -> Unit,
    backgroundChoice: String,
    reduceAnimations: Boolean,
    dark: Boolean,
    strongSurfaceColor: Color
) {
    val authHaze = rememberHazeState()
    val prismalBackdrop = com.styropyr0.prismal.sources.rememberPrismalGlassLayer()
    val prismalDensity = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val fieldShape = RoundedCornerShape(50.dp)
    val authSurfaceTint = strongSurfaceColor
    val authCardBlurStyle = remember(accent, authSurfaceTint) {
        HazeBlurStyle {
            // Keep the same backdrop diffusion, but neutralize the milky veil
            // with a restrained blue-slate base underneath the glass.
            backgroundColor(Color(0xFF26344B).copy(alpha = 0.80f))
            colorEffects(listOf(HazeColorEffect.tint(accent.copy(alpha = 0.055f))))
            fallbackColorEffect(HazeColorEffect.tint(Color(0xFF202C42).copy(alpha = 0.86f)))
        }
    }
    // Inputs share the card's softer haze, but keep the satin finish of the
    // "Torna all'accesso" control: filled, matte and almost flat, never pill-3D.
    val authFieldBlurStyle = remember(accent, authSurfaceTint) {
        HazeBlurStyle {
            backgroundColor(Color(0xFF40516E).copy(alpha = 0.84f))
            colorEffects(listOf(HazeColorEffect.tint(accent.copy(alpha = 0.055f))))
            fallbackColorEffect(HazeColorEffect.tint(Color(0xFF34445F).copy(alpha = 0.94f)))
        }
    }

    val authFieldModifier = Modifier.fillMaxWidth()
        .heightIn(min = 58.dp)
        .clip(fieldShape)
        .hazeBlur(HazeInput.Sources(authHaze), authFieldBlurStyle)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF647695).copy(alpha = 0.30f),
                    Color(0xFF465A79).copy(alpha = 0.50f),
                    Color(0xFF2D405F).copy(alpha = 0.68f)
                )
            ),
            fieldShape
        )
        .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.24f), fieldShape)
    val authCardModifier = Modifier.fillMaxWidth()
        .shadow(20.dp, RoundedCornerShape(36.dp), ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
        .clip(RoundedCornerShape(36.dp))
        .hazeBlur(HazeInput.Sources(authHaze), authCardBlurStyle)
        .background(Brush.verticalGradient(listOf(Color(0xFF536681).copy(alpha = 0.34f), Color(0xFF344762).copy(alpha = 0.48f), Color(0xFF202F49).copy(alpha = 0.62f))))
        .border(1.dp, Color(0xFFB9C8E2).copy(alpha = 0.18f), RoundedCornerShape(36.dp))
        .drawPrismalGlass(
            backdrop = prismalBackdrop,
            shape = { com.styropyr0.prismal.shapes.PrismalRoundedRectangle(36.dp) },
            effects = prismalGlassEffects(prismalDensity, adaptiveLuminance = true, luminance = 0.12f),
            onDrawSurface = {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF9AA8C5).copy(alpha = 0.018f), accent.copy(alpha = 0.045f), Color(0xFF1D2A40).copy(alpha = 0.40f))))
            }
        )
    val authPrimaryButtonBrush = Brush.linearGradient(
        listOf(
            accent.copy(alpha = 0.98f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.94f),
            accent.copy(alpha = 0.90f)
        )
    )
    val glassStyle = remember {
        GlassStyle {
            backgroundColor(Color(0xFF34415D).copy(alpha = 0.42f))
            tint(Color(0xFF687895).copy(alpha = 0.16f))
            optics(
                GlassOptics.regular.copy(
                    blurRadius = OpticalSizeValue.Fixed(30.dp),
                    refractionStrength = 0.92f,
                    refractionHeightFraction = 0.38f,
                    depth = OpticalSizeValue.Fixed(0.72f)
                )
            )
            edgeSoftness(15.dp)
            shape(RoundedCornerShape(36.dp))
            surfaceProfile(SurfaceProfile.Squircle)
            lightPosition(Alignment.TopStart)
            edgeShadow(Color.Black.copy(alpha = 0.30f))
            specularIntensity(0.82f)
            ambientResponse(0.68f)
        }
    }
    val fieldGlassStyle = remember {
        GlassStyle {
            backgroundColor(Color(0xFF43516D).copy(alpha = 0.34f))
            tint(Color(0xFF7786A4).copy(alpha = 0.13f))
            optics(
                GlassOptics.regular.copy(
                    blurRadius = OpticalSizeValue.Fixed(24.dp),
                    refractionStrength = 0.90f,
                    refractionHeightFraction = 0.36f,
                    depth = OpticalSizeValue.Fixed(0.68f)
                )
            )
            specularIntensity(0.82f)
            ambientResponse(0.78f)
            edgeSoftness(13.dp)
            shape(fieldShape)
            surfaceProfile(SurfaceProfile.Squircle)
            lightPosition(Alignment.TopStart)
            edgeShadow(Color.Black.copy(alpha = 0.28f))
        }
    }
    var redeem by remember { mutableStateOf(false) }
    var recovery by remember { mutableStateOf(false) }
    var resetCodeSent by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val authActivity = LocalActivity.current as? ComponentActivity ?: return
    var socialBusy by remember { mutableStateOf(false) }
    var serverOnline by remember { mutableStateOf<Boolean?>(null) }
    var serverMessage by remember { mutableStateOf("Verifica connessione…") }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                ApiClient.api.health()
                serverOnline = true
                serverMessage = "HaliMeo è online"
            } catch (_: Exception) {
                serverOnline = false
                serverMessage = "Server non raggiungibile"
            }
            delay(15000)
        }
    }

    val dark = dark

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(haliMeoAuthBackdrop(backgroundChoice, reduceAnimations, dark)).prismalGlassLayer(prismalBackdrop).hazeSource(authHaze)) {
        // Layered, theme-aware ambient waves inspired by the concept artwork.
        val atmosphere = haliMeoAnimatedAtmosphere(backgroundChoice, reduceAnimations)
        val waveA = atmosphere?.primary ?: accent
        val waveB = atmosphere?.secondary ?: MaterialTheme.colorScheme.secondary
        val waveC = MaterialTheme.colorScheme.tertiary
        if (dark) {
            // Static aurora composition: overlapping colour fields, long flowing
            // ribbons and fine luminous edges create motion without animation.
            Box(
                Modifier.align(Alignment.TopStart)
                    .offset(x = (-190).dp, y = 35.dp)
                    .size(500.dp, 470.dp)
                    .background(
                        Brush.radialGradient(
                            0f to waveB.copy(alpha = 0.96f),
                            0.42f to waveA.copy(alpha = 0.70f),
                            1f to Color.Transparent
                        ),
                        CircleShape
                    )
                    .blur(42.dp)
            )
            Box(
                Modifier.align(Alignment.TopEnd)
                    .offset(x = 190.dp, y = 165.dp)
                    .size(460.dp, 560.dp)
                    .background(
                        Brush.radialGradient(
                            0f to waveA.copy(alpha = 0.82f),
                            0.48f to waveC.copy(alpha = 0.58f),
                            1f to Color.Transparent
                        ),
                        CircleShape
                    )
                    .blur(44.dp)
            )
            Box(
                Modifier.align(Alignment.Center)
                    .offset(x = 18.dp, y = -8.dp)
                    .size(700.dp, 245.dp)
                    .graphicsLayer { rotationZ = -17f }
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.18f to waveB.copy(alpha = 0.28f),
                            0.42f to waveA.copy(alpha = 0.76f),
                            0.72f to waveC.copy(alpha = 0.66f),
                            1f to Color.Transparent
                        ),
                        RoundedCornerShape(50)
                    )
                    .blur(20.dp)
            )
            Box(
                Modifier.align(Alignment.Center)
                    .offset(x = (-28).dp, y = 48.dp)
                    .size(650.dp, 112.dp)
                    .graphicsLayer { rotationZ = -17f }
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.28f to waveC.copy(alpha = 0.30f),
                            0.52f to waveB.copy(alpha = 0.82f),
                            0.78f to waveA.copy(alpha = 0.52f),
                            1f to Color.Transparent
                        ),
                        RoundedCornerShape(50)
                    )
                    .blur(12.dp)
            )
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = (-190).dp, y = 205.dp)
                    .size(390.dp, 260.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(waveC.copy(alpha = 0.72f), waveB.copy(alpha = 0.44f), Color.Transparent)
                        ),
                        CircleShape
                    )
                    .blur(38.dp)
            )
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .offset(x = 185.dp, y = 110.dp)
                    .size(490.dp, 420.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(waveB.copy(alpha = 0.82f), waveA.copy(alpha = 0.52f), Color.Transparent)
                        ),
                        CircleShape
                    )
                    .blur(42.dp)
            )
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset(x = (-100).dp, y = 165.dp)
                    .size(620.dp, 125.dp)
                    .graphicsLayer { rotationZ = -12f }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, waveA.copy(alpha = 0.42f), waveC.copy(alpha = 0.56f), waveB.copy(alpha = 0.18f), Color.Transparent)
                        ),
                        RoundedCornerShape(50)
                    )
                    .blur(12.dp)
            )
            Box(
                Modifier.align(Alignment.Center)
                    .offset(x = 10.dp, y = 10.dp)
                    .size(720.dp, 3.dp)
                    .graphicsLayer { rotationZ = -17f }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, waveB.copy(alpha = 0.10f), waveA.copy(alpha = 0.94f), waveC.copy(alpha = 0.76f), Color.Transparent)
                        ),
                        RoundedCornerShape(50)
                    )
                    .blur(3.dp)
            )
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset(x = (-80).dp, y = 155.dp)
                    .size(660.dp, 2.dp)
                    .graphicsLayer { rotationZ = -12f }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, waveA.copy(alpha = 0.82f), waveC.copy(alpha = 0.92f), waveB.copy(alpha = 0.40f), Color.Transparent)
                        ),
                        RoundedCornerShape(50)
                    )
                    .blur(2.dp)
            )

        } else {
            // Light theme keeps the same flowing composition, with softer opacity.
            Box(
                Modifier.align(Alignment.TopStart)
                    .offset(x = (-160).dp, y = 70.dp)
                    .size(390.dp)
                    .background(
                        Brush.radialGradient(listOf(waveB.copy(alpha = 0.30f), waveA.copy(alpha = 0.16f), Color.Transparent)),
                        CircleShape
                    )
                    .blur(54.dp)
            )
            Box(
                Modifier.align(Alignment.TopEnd)
                    .offset(x = 150.dp, y = 210.dp)
                    .size(380.dp, 470.dp)
                    .background(
                        Brush.radialGradient(listOf(waveA.copy(alpha = 0.24f), waveC.copy(alpha = 0.15f), Color.Transparent)),
                        CircleShape
                    )
                    .blur(56.dp)
            )
            Box(
                Modifier.align(Alignment.Center)
                    .offset(y = 12.dp)
                    .size(640.dp, 190.dp)
                    .graphicsLayer { rotationZ = -15f }
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, waveB.copy(alpha = 0.12f), waveA.copy(alpha = 0.24f), waveC.copy(alpha = 0.18f), Color.Transparent)),
                        RoundedCornerShape(50)
                    )
                    .blur(32.dp)
            )
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .offset(x = 140.dp, y = 100.dp)
                    .size(430.dp)
                    .background(
                        Brush.radialGradient(listOf(waveC.copy(alpha = 0.24f), waveB.copy(alpha = 0.12f), Color.Transparent)),
                        CircleShape
                    )
                    .blur(58.dp)
            )
        }
        }
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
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

            Card(
                modifier = authCardModifier,
                shape = RoundedCornerShape(36.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (recovery) 11.dp else 7.dp)
                ) {
                    if (recovery || redeem) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (recovery) Icons.Default.Key else if (redeem) Icons.Default.PersonAdd else Icons.Default.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                if (recovery) "RECUPERO ACCOUNT" else if (redeem) "NUOVO ACCOUNT" else "ACCESSO RISERVATO",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.25.sp,
                                color = accent
                            )
                        }
                    }
                    if (recovery) {
                        Text(
                            if (resetCodeSent)
                                "Inserisci il codice ricevuto via email e scegli una nuova password."
                            else
                                "Ti invieremo un codice temporaneo all'indirizzo associato al tuo account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it.trim() },
                            placeholder = { Text("Email") },
                            leadingIcon = { Icon(Icons.Default.MailOutline, null) },
                            modifier = authFieldModifier,
                            shape = fieldShape,
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
                            ),
                            colors = authTextFieldColors(accent)
                        )
                        if (resetCodeSent) {
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it.filter(Char::isDigit).take(8) },
                                label = { Text("Codice di verifica") },
                                leadingIcon = { Icon(Icons.Default.Pin, null) },
                                modifier = authFieldModifier,
                                shape = fieldShape,
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                ),
                                colors = authTextFieldColors(accent)
                            )
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("Nuova password") },
                                leadingIcon = { Icon(Icons.Default.Lock, null) },
                                modifier = authFieldModifier,
                                shape = fieldShape,
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                                ),
                                colors = authTextFieldColors(accent)
                            )
                        }
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        if (info.isNotBlank()) Text(info, color = accent)
                        Button(
                            enabled = !busy && email.contains("@") &&
                                (!resetCodeSent || (code.length == 8 && newPassword.length >= 10)),
                            onClick = {
                                busy = true
                                error = ""
                                info = ""
                                scope.launch {
                                    try {
                                        if (!resetCodeSent) {
                                            val result = ApiClient.api.requestPasswordReset(PasswordResetRequest(email))
                                            resetCodeSent = true
                                            info = result.message
                                        } else {
                                            val result = ApiClient.api.confirmPasswordReset(
                                                PasswordResetConfirmRequest(email, code, newPassword)
                                            )
                                            info = result.message
                                            recovery = false
                                            resetCodeSent = false
                                            code = ""
                                            newPassword = ""
                                            pass = ""
                                        }
                                    } catch (e: Exception) {
                                        error = e.message?.substringAfter(": ").orEmpty()
                                            .ifBlank { "Operazione non riuscita. Riprova." }
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                                .shadow(16.dp, RoundedCornerShape(50.dp), ambientColor = accent.copy(alpha = 0.30f), spotColor = Color.Black.copy(alpha = 0.24f))
                                .clip(RoundedCornerShape(50.dp))
                                .background(authPrimaryButtonBrush)
                                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50.dp)),
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                            else Icon(if (resetCodeSent) Icons.Default.LockReset else Icons.Default.MarkEmailRead, null)
                            Spacer(Modifier.width(9.dp))
                            Text(if (resetCodeSent) "REIMPOSTA PASSWORD" else "INVIA CODICE")
                        }
                        TextButton(
                            onClick = {
                                recovery = false
                                resetCodeSent = false
                                error = ""
                                info = ""
                            },
                            modifier = Modifier.clip(RoundedCornerShape(50.dp))
                                 .background(Brush.verticalGradient(listOf(Color(0xFF647695).copy(alpha = 0.28f), Color(0xFF2D405F).copy(alpha = 0.66f))))
                                .border(1.dp, Color(0xFFB7C7E0).copy(alpha = 0.20f), RoundedCornerShape(50.dp)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Torna all'accesso", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        if (redeem) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = { Text("Come vuoi essere chiamato?") },
                                leadingIcon = { Icon(Icons.Default.PersonOutline, null) },
                                modifier = authFieldModifier,
                                shape = fieldShape,
                                singleLine = true,
                                colors = authTextFieldColors(accent)
                            )
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it.trim() },
                            placeholder = { Text("Email") },
                            leadingIcon = { Icon(Icons.Default.MailOutline, null) },
                            modifier = authFieldModifier,
                            shape = fieldShape,
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
                            ),
                            colors = authTextFieldColors(accent)
                        )
                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            placeholder = { Text("Password") },
                            leadingIcon = { Icon(Icons.Default.Lock, null) },
                            modifier = authFieldModifier,
                            shape = fieldShape,
                            singleLine = true,
                            visualTransformation = if (passwordVisible)
                                androidx.compose.ui.text.input.VisualTransformation.None
                            else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (passwordVisible) "Nascondi password" else "Mostra password",
                                        modifier = Modifier.size(22.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = authTextFieldColors(accent)
                        )
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        if (info.isNotBlank()) Text(info, color = accent)

                        if (!redeem) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { recovery = true; error = ""; info = "" },
                                    modifier = Modifier.clip(RoundedCornerShape(50.dp))
                                        .hazeBlur(HazeInput.Sources(authHaze), authFieldBlurStyle)
                                        .background(Brush.verticalGradient(listOf(Color(0xFF647695).copy(alpha = 0.28f), Color(0xFF2D405F).copy(alpha = 0.66f))))
                                        .border(1.dp, Color(0xFFB7C7E0).copy(alpha = 0.20f), RoundedCornerShape(50.dp)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                ) { Text("Hai dimenticato la password?", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }

                        val canSubmit = !busy && email.contains("@") && pass.length >= 10 &&
                            (!redeem || name.isNotBlank())
                        Box(
                            Modifier.fillMaxWidth()
                                .height(56.dp)
                                .shadow(16.dp, RoundedCornerShape(50), ambientColor = accent.copy(alpha = 0.34f), spotColor = Color.Black.copy(alpha = 0.30f))
                                .clip(RoundedCornerShape(50))
                                .background(authPrimaryButtonBrush)
                                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))

                                .clickable(enabled = canSubmit) {
                                    busy = true
                                    val fail: (String) -> Unit = { error = it; busy = false }
                                    if (redeem) onRegister(name, email, pass, fail)
                                    else onLogin(email, pass, fail)
                                }
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (busy) {
                                CircularProgressIndicator(Modifier.size(19.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    if (redeem) "Crea account" else "Accedi",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }

                        if (!recovery) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Divider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                Text(
                                    "oppure continua con",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Divider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                            SocialAuthButton(
                                provider = "google",
                                label = if (redeem) "Continua con Google" else "Accedi con Google",
                                enabled = !busy && !socialBusy,
                                loading = socialBusy,
                                onClick = {
                                    socialBusy = true
                                    error = ""
                                    info = ""
                                    scope.launch {
                                        try {
                                            val googleCredential = requestGoogleCredential(authActivity)
                                            onSocialLogin(
                                                "google",
                                                googleCredential.idToken,
                                                null,
                                                if (redeem) name.trim().takeIf { it.isNotBlank() } else googleCredential.displayName?.takeIf { it.isNotBlank() }
                                            ) { message -> error = message; socialBusy = false }
                                        } catch (e: GetCredentialException) {
                                            error = e.message?.takeIf { it.isNotBlank() } ?: "Impossibile accedere con Google."
                                            socialBusy = false
                                        } catch (e: Exception) {
                                            error = e.message?.takeIf { it.isNotBlank() } ?: "Impossibile accedere con Google."
                                            socialBusy = false
                                        }
                                    }
                                }
                            )
                            SocialAuthButton(
                                provider = "facebook",
                                label = if (redeem) "Continua con Facebook" else "Accedi con Facebook",
                                enabled = !busy && !socialBusy,
                                loading = socialBusy,
                                onClick = {
                                    socialBusy = true
                                    error = ""
                                    info = ""
                                    val hostActivity = authActivity as? MainActivity
                                    if (hostActivity == null) {
                                        error = "Accesso Facebook non disponibile."
                                        socialBusy = false
                                    } else {
                                        hostActivity.startFacebookLogin(
                                            onToken = { token ->
                                                onSocialLogin(
                                                    "facebook",
                                                    token,
                                                    null,
                                                    if (redeem) name.trim().takeIf { it.isNotBlank() } else null
                                                ) { message -> error = message; socialBusy = false }
                                            },
                                            onFacebookCancel = { socialBusy = false },
                                            onFacebookError = { message -> error = message; socialBusy = false }
                                        )
                                    }
                                }
                            )

                        }

                        if (redeem) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.08f)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Shield, null, tint = accent)
                                Text(
                                    "Dopo la creazione dell'account, inserirai il codice d'invito per attivarlo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(50.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF647695).copy(alpha = 0.28f), Color(0xFF2D405F).copy(alpha = 0.66f))))
                                .border(1.dp, Color(0xFFC3D0E7).copy(alpha = 0.24f), RoundedCornerShape(50.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (redeem) "Hai già un account? " else "Non hai un account? ",
                                color = Color(0xFFD6D2E8),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                if (redeem) "Accedi" else "Registrati",
                                color = accent,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                    redeem = !redeem
                                    error = ""
                                    info = ""
                                    pass = ""
                                }.padding(horizontal = 4.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
