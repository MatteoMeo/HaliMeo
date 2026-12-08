package it.halimeo.app

import it.halimeo.app.core.time.*
import it.halimeo.app.feature.diary.*
import it.halimeo.app.ui.backgrounds.*
import android.content.Intent
import android.os.Bundle
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.blur.hazeBlur
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import androidx.lifecycle.lifecycleScope
import androidx.metrics.performance.JankStats
import androidx.navigation.compose.*
import it.halimeo.app.data.*
import it.halimeo.app.network.*
import it.halimeo.app.sync.SyncScheduler
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity:ComponentActivity() {
    private val facebookCallbackManager = CallbackManager.Factory.create()

    fun startFacebookLogin(onToken: (String) -> Unit, onFacebookCancel: () -> Unit, onFacebookError: (String) -> Unit) {
        LoginManager.getInstance().registerCallback(facebookCallbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onToken(result.accessToken.token)
            }
            override fun onCancel() {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onFacebookCancel()
            }
            override fun onError(error: FacebookException) {
                LoginManager.getInstance().unregisterCallback(facebookCallbackManager)
                onFacebookError(error.localizedMessage ?: "Accesso Facebook non riuscito.")
            }
        })
        LoginManager.getInstance().logInWithReadPermissions(this, listOf("email", "public_profile"))
    }

    @Deprecated("Facebook SDK result forwarding")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        facebookCallbackManager.onActivityResult(requestCode, resultCode, data)
    }

    private var frameStats: JankStats? = null
    private var lastForegroundUpdateCheckAt: Long = 0L

    override fun onStart() {
        super.onStart()
        val now = System.currentTimeMillis()
        // Check on each meaningful app opening/resume, but avoid repeating the request
        // when Android briefly backgrounds the activity for a permission/installer dialog.
        if (now - lastForegroundUpdateCheckAt >= 5 * 60 * 1000L) {
            lastForegroundUpdateCheckAt = now
            lifecycleScope.launch { checkForUpdatesOnLaunch(applicationContext) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            trimScaledBitmapCache()
        }
    }

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 17 can use Haze's native same-window backdrop path.
        // Enable it before Compose attaches any hazeBlur nodes; older Android
        // versions automatically retain the source-backed fallback.
        HazeFeatureFlags.isPlatformBackdropEnabled = true
        // Reclaim only APKs from updater releases already installed; do not wipe
        // the app cache on every launch or disturb a pending newer download.
        cleanupInstalledUpdateApks(applicationContext)
        SyncScheduler.schedule(this)
        UpdateCheckScheduler.schedule(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.isNavigationBarContrastEnforced = false
        window.isStatusBarContrastEnforced = false
        // Leave refresh-rate selection to Android by default. Samsung can then
        // switch dynamically between 120/96/90/60Hz based on content and power.
        lastSyncAtState.value = getSharedPreferences("halimeo_preferences", MODE_PRIVATE).getLong("last_sync_at", 0L)
        setContent { HaliMeoTheme { HaliMeoRoot() } }
        // Ask for notification permission once on first launch, before login.
        // Update discovery and notification actions do not depend on an account session.
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            val prefs = getSharedPreferences("halimeo_preferences", MODE_PRIVATE)
            if (!prefs.getBoolean("update_notifications_permission_requested", false)) {
                prefs.edit().putBoolean("update_notifications_permission_requested", true).apply()
                window.decorView.post {
                    if (!isFinishing && !isDestroyed) {
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7302)
                    }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            // Wait until Android has created the window decor before attaching JankStats.
            // Keep diagnostics best-effort: they must never prevent the app from launching.
            window.decorView.post {
                if (!isFinishing && !isDestroyed && frameStats == null) {
                    frameStats = runCatching {
                        JankStats.createAndTrack(window) { frame ->
                            if (frame.isJank) {
                                android.util.Log.d(
                                    "HaliMeoFrames",
                                    "Janky frame: ${frame.frameDurationUiNanos / 1_000_000} ms"
                                )
                            }
                        }
                    }.onFailure { error ->
                        android.util.Log.w("HaliMeoFrames", "Unable to start frame diagnostics", error)
                    }.getOrNull()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7302 && grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            lifecycleScope.launch { checkForUpdatesOnLaunch(applicationContext) }
        }
    }

    override fun onDestroy() {
        frameStats?.isTrackingEnabled = false
        frameStats = null
        super.onDestroy()
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
