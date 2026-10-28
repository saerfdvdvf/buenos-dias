package com.despiertaya.app.ui.checkup

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.despiertaya.app.R

enum class PermissionKind(@StringRes val title: Int, @StringRes val explanation: Int, val optional: Boolean = false) {
    NOTIFICATIONS(R.string.perm_notifications, R.string.perm_notifications_why),
    EXACT_ALARMS(R.string.perm_exact, R.string.perm_exact_why),
    FULL_SCREEN(R.string.perm_full_screen, R.string.perm_full_screen_why),
    BATTERY(R.string.perm_battery, R.string.perm_battery_why),
    CAMERA(R.string.perm_camera, R.string.perm_camera_why, optional = true),
}

data class PermissionStatus(val kind: PermissionKind, val granted: Boolean)

/** Current state of every permission the app needs, and the system screen that changes it. */
object Permissions {

    fun statuses(context: Context): List<PermissionStatus> = PermissionKind.entries.map { PermissionStatus(it, isGranted(context, it)) }

    fun isGranted(context: Context, kind: PermissionKind): Boolean = when (kind) {
        PermissionKind.NOTIFICATIONS -> NotificationManagerCompat.from(context).areNotificationsEnabled()
        PermissionKind.EXACT_ALARMS -> Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        PermissionKind.FULL_SCREEN -> Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        PermissionKind.BATTERY -> context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
        PermissionKind.CAMERA -> ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    /** Runtime permission to request in-app, or null when only a system screen can grant it. */
    fun runtimePermission(kind: PermissionKind): String? = when {
        kind == PermissionKind.CAMERA -> Manifest.permission.CAMERA
        kind == PermissionKind.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Manifest.permission.POST_NOTIFICATIONS
        else -> null
    }

    fun openSettings(context: Context, kind: PermissionKind) {
        val pkg = Uri.fromParts("package", context.packageName, null)
        val intent = when (kind) {
            PermissionKind.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            PermissionKind.EXACT_ALARMS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)
            } else {
                appDetails(pkg)
            }
            PermissionKind.FULL_SCREEN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)
            } else {
                appDetails(pkg)
            }
            // Direct system dialog for this app. The generic list is only a fallback: many phones
            // filter it so the app is hard to find there.
            PermissionKind.BATTERY -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg)
            PermissionKind.CAMERA -> appDetails(pkg)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallbacks = buildList {
            add(intent)
            if (kind == PermissionKind.BATTERY) {
                add(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            add(appDetails(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        // Some manufacturers remove or rename system screens: try each option in turn.
        for (candidate in fallbacks) {
            try {
                context.startActivity(candidate)
                return
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
    }

    private fun appDetails(pkg: Uri) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
}
