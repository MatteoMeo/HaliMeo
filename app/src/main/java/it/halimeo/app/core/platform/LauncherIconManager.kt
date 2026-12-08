package it.halimeo.app.core.platform

import android.content.Context
import android.os.Build

internal fun applyLauncherIcon(context: android.content.Context, variant: String) {
    // Alias class names come from the manifest namespace, not applicationId.
    // This matters for debug builds, whose applicationId has the ".debug" suffix.
    val aliases = linkedMapOf(
        "ocean" to "it.halimeo.app.LauncherOcean",
        "lavender" to "it.halimeo.app.LauncherLavender",
        "mint" to "it.halimeo.app.LauncherMint",
        "rose" to "it.halimeo.app.LauncherRose",
        "graphite" to "it.halimeo.app.LauncherGraphite",
        "aurora" to "it.halimeo.app.LauncherAurora",
        "pearl" to "it.halimeo.app.LauncherPearl",
        "orchid" to "it.halimeo.app.LauncherOrchid",
        "starlight" to "it.halimeo.app.LauncherStarlight"
    )
    val selected = if (variant in aliases) variant else "ocean"
    val packageManager = context.packageManager
    val components = aliases.mapValues { (_, className) ->
        android.content.ComponentName(context.packageName, className)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Android 13+: build API 33 settings only on supported versions and switch atomically.
        val changes = aliases.map { (key, _) ->
            android.content.pm.PackageManager.ComponentEnabledSetting(
                components.getValue(key),
                if (key == selected) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP
            )
        }
        packageManager.setComponentEnabledSettings(changes)
    } else {
        // Older Android versions: enable the new entry before disabling the others.
        val target = components.getValue(selected)
        packageManager.setComponentEnabledSetting(
            target,
            android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            android.content.pm.PackageManager.DONT_KILL_APP
        )
        components.filterValues { it != target }.values.forEach { component ->
            packageManager.setComponentEnabledSetting(
                component,
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP
            )
        }
    }
}
