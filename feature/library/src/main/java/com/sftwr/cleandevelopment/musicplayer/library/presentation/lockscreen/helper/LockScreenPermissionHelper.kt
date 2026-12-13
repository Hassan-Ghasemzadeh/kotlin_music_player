package com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Helper object providing permission check and request utilities for the Lock Screen Player feature.
 * Handles normal runtime permissions (POST_NOTIFICATIONS), cross-OEM lock-screen/background permissions
 * ("Show on Lock screen", "Open new windows in background", overlay), and battery optimization exemptions
 * across all Android device skins (MIUI/HyperOS, ColorOS, Vivo/Funtouch, One UI, Pixel/AOSP).
 */
object LockScreenPermissionHelper {
    /**
     * Safely opens "Display over other apps" (System Alert Window) settings for the current package,
     * falling back to App Details Settings if unsupported or blocked on the device.
     */
    fun openDisplayOverOtherAppsSettings(context: Context): Boolean {
        val packageName = context.packageName

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val overlayIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.fromParts("package", packageName, null)
                )
                if (safeStartIntent(context, overlayIntent)) {
                    return true
                }
            } catch (_: Exception) {
            }

            try {
                val fallbackUriIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                if (safeStartIntent(context, fallbackUriIntent)) {
                    return true
                }
            } catch (_: Exception) {
            }

            try {
                val generalOverlayIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                if (safeStartIntent(context, generalOverlayIntent)) {
                    return true
                }
            } catch (_: Exception) {
            }
        }

        return openAppDetailsSettings(context)
    }


    /**
     * Safely attempts launching an intent with fallback logic and Context activity check.
     * Avoids unconditionally adding FLAG_ACTIVITY_NEW_TASK when context is already an Activity.
     */
    private fun safeStartIntent(context: Context, intent: Intent): Boolean {
        return try {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pm = context.packageManager
            if (intent.resolveActivity(pm) != null) {
                context.startActivity(intent)
                true
            } else {
                // Direct attempt fallback for Android 11+ package visibility filtering
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Checks if notification permission (POST_NOTIFICATIONS) is granted on Android 13+ (API 33+).
     */
    fun isNotificationPermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Checks if System Alert Window (Overlay) permission is granted.
     * While standard lock screen activity flags (setShowWhenLocked/setTurnScreenOn) handle standard keyguard display,
     * overlay permission is recommended on vendor Android ROMs (e.g. MIUI, ColorOS) for background launch.
     */
    fun isOverlayPermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    /**
     * Checks if battery optimization exemption ("No restrictions") is granted on Android M+ (API 23+).
     */
    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } else {
            true
        }
    }

    /**
     * Detects if the current device is running Xiaomi MIUI or HyperOS firmware.
     */
    fun isMiuiOrHyperOs(): Boolean {
        val manufacturer = (Build.MANUFACTURER ?: "").lowercase(Locale.ROOT)
        val brand = (Build.BRAND ?: "").lowercase(Locale.ROOT)
        val fingerprint = (Build.FINGERPRINT ?: "").lowercase(Locale.ROOT)
        if (manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") ||
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")
        ) {
            return true
        }
        try {
            val sysPropClass = Class.forName("android.os.SystemProperties")
            val getMethod = sysPropClass.getMethod("get", String::class.java)
            val miuiVersion = getMethod.invoke(null, "ro.miui.ui.version.name") as? String
            val hyperOsVersion = getMethod.invoke(null, "ro.hyperos.build.version.security_patch") as? String
            if (!miuiVersion.isNullOrEmpty() || !hyperOsVersion.isNullOrEmpty()) {
                return true
            }
        } catch (_: Exception) {
        }
        return fingerprint.contains("xiaomi") || fingerprint.contains("miui")
    }

    /**
     * Checks whether all recommended lock screen permissions and battery optimization exemptions are configured.
     */
    fun hasAllLockScreenPermissions(context: Context): Boolean {
        return isNotificationPermissionGranted(context) &&
                isOverlayPermissionGranted(context) &&
                isBatteryOptimizationIgnored(context)
    }

    /**
     * Safely launches app permission settings screen across Android device skins
     * (trying vendor permission editor intents for MIUI/HyperOS, ColorOS, Vivo, and standard Android
     * direct permission manager intents, falling back cleanly to App Info / Application Details Settings).
     */
    fun openAppPermissionSettings(context: Context): Boolean {
        val packageName = context.packageName

        // 1. MIUI / HyperOS permission editor intent
        try {
            val miuiIntent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", packageName)
            }
            if (safeStartIntent(context, miuiIntent)) {
                return true
            }
        } catch (_: Exception) {
        }

        // 2. MIUI Security Center permission editor components
        val miuiComponents = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity"),
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.permissions.AppPermissionsEditorActivity")
        )
        for (component in miuiComponents) {
            try {
                val intent = Intent().apply {
                    setComponent(component)
                    putExtra("extra_pkgname", packageName)
                }
                if (safeStartIntent(context, intent)) {
                    return true
                }
            } catch (_: Exception) {
            }
        }

        // 3. ColorOS / Oppo / Realme permission manager
        val colorOsComponents = listOf(
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.PermissionManagerActivity"),
            ComponentName("com.oppo.safe", "com.oppo.safe.permission.PermissionManagerActivity")
        )
        for (component in colorOsComponents) {
            try {
                val intent = Intent().apply {
                    setComponent(component)
                    putExtra("packageName", packageName)
                }
                if (safeStartIntent(context, intent)) {
                    return true
                }
            } catch (_: Exception) {
            }
        }

        // 4. Vivo / Funtouch OS permission manager
        val vivoComponents = listOf(
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.PurviewTabActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.FloatWindowManager")
        )
        for (component in vivoComponents) {
            try {
                val intent = Intent().apply {
                    setComponent(component)
                    putExtra("packagename", packageName)
                }
                if (safeStartIntent(context, intent)) {
                    return true
                }
            } catch (_: Exception) {
            }
        }

        // 5. Direct Android App Permissions screen intents (AOSP / Pixel / One UI / General)
        try {
            val directPermIntent = Intent("android.intent.action.MANAGE_APP_PERMISSIONS").apply {
                putExtra("android.intent.extra.PACKAGE_NAME", packageName)
                putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            }
            if (safeStartIntent(context, directPermIntent)) {
                return true
            }
        } catch (_: Exception) {
        }

        val permissionControllers = listOf(
            ComponentName("com.android.permissioncontroller", "com.android.permissioncontroller.permission.ui.ManagePermissionsActivity"),
            ComponentName("com.google.android.permissioncontroller", "com.android.permissioncontroller.permission.ui.ManagePermissionsActivity")
        )
        for (component in permissionControllers) {
            try {
                val intent = Intent().apply {
                    setComponent(component)
                    putExtra("android.intent.extra.PACKAGE_NAME", packageName)
                    putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
                }
                if (safeStartIntent(context, intent)) {
                    return true
                }
            } catch (_: Exception) {
            }
        }

        // 6. Fall back cleanly to App Details Settings (package:<applicationId>)
        return openAppDetailsSettings(context)
    }

    /**
     * Legacy alias for [openAppPermissionSettings].
     */
    fun openOemPermissionSettings(context: Context): Boolean {
        return openAppPermissionSettings(context)
    }

    /**
     * Legacy alias for [openAppPermissionSettings].
     */
    fun openOverlayPermissionSettings(context: Context): Boolean {
        return openAppPermissionSettings(context)
    }

    /**
     * Safely opens Battery Optimization Settings / REQUEST_IGNORE_BATTERY_OPTIMIZATIONS with fallback to App Details.
     */
    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val packageName = context.packageName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val requestIntent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
                if (safeStartIntent(context, requestIntent)) {
                    return true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                if (safeStartIntent(context, listIntent)) {
                    return true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return openAppDetailsSettings(context)
    }

    /**
     * Safely opens Application Details Settings ("App info") screen for AraTune package.
     */
    fun openAppDetailsSettings(context: Context): Boolean {
        return try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            safeStartIntent(context, intent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                )
                safeStartIntent(context, fallbackIntent)
            } catch (_: Exception) {
                false
            }
        }
    }
}
