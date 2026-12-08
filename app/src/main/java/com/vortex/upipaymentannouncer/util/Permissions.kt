package com.vortex.upipaymentannouncer.util

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.vortex.upipaymentannouncer.service.PaymentListenerService

/**
 * Permission checks + "open the right system screen" helpers.
 *
 * IMPORTANT: every system screen is launched through [start]. It launches from the Activity **without**
 * FLAG_ACTIVITY_NEW_TASK, so the settings page sits on top of PayVani's own task and Back returns straight
 * to PayVani. (With NEW_TASK, Android re-uses the Settings app's existing task and the user has to press
 * Back through 2–3 stale Settings screens.) It also ignores double-taps.
 */
object Permissions {
    private const val DEBOUNCE_MS = 1200L
    @Volatile private var lastLaunch = 0L

    fun hasNotificationAccess(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun canPostNotifications(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun isIgnoringBattery(ctx: Context): Boolean =
        (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)

    fun openNotificationAccess(ctx: Context) {
        val detail = if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                ComponentName(ctx, PaymentListenerService::class.java).flattenToString()
            )
        } else null
        start(ctx, detail, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun requestIgnoreBattery(ctx: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
        start(ctx, direct, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    fun openAppSettings(ctx: Context) = start(
        ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")), null
    )

    /** The app's own notification settings page (used when POST_NOTIFICATIONS was permanently denied). */
    fun openAppNotificationSettings(ctx: Context) = start(
        ctx,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )

    /**
     * Android 13+: ask for POST_NOTIFICATIONS through [launcher]. If the user already said "Don't allow" twice
     * the system dialog no longer appears, so we open the app's notification settings instead.
     */
    fun requestPostNotifications(ctx: Context, launcher: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < 33) { openAppNotificationSettings(ctx); return }
        val activity = ctx.findActivity()
        val prefs = ctx.getSharedPreferences("payvani_runtime", Context.MODE_PRIVATE)
        val askedBefore = prefs.getBoolean("askedPostNotif", false)
        val canShowDialog = activity == null ||
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (askedBefore && !canShowDialog) {
            openAppNotificationSettings(ctx)
        } else {
            prefs.edit().putBoolean("askedPostNotif", true).apply()
            launcher(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun openTtsSettings(ctx: Context) = start(ctx, Intent("com.android.settings.TTS_SETTINGS"), Intent(Settings.ACTION_SETTINGS))

    fun installTtsData(ctx: Context) = start(
        ctx, Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA), Intent("com.android.settings.TTS_SETTINGS")
    )

    /**
     * Starts [primary], or [fallback] if [primary] can't be resolved. From an Activity no task flags are added;
     * NEW_TASK is used only when there is no Activity (e.g. a Service context). Returns true if something opened.
     */
    fun start(ctx: Context, primary: Intent?, fallback: Intent?): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunch < DEBOUNCE_MS) return false
        val activity = ctx.findActivity()
        for (i in listOfNotNull(primary, fallback)) {
            try {
                if (activity != null) activity.startActivity(i)
                else ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                lastLaunch = now
                return true
            } catch (_: Exception) {
                // ActivityNotFoundException / SecurityException on some OEM ROMs → try the fallback.
            }
        }
        return false
    }
}

/** Unwraps Compose's LocalContext (often a ContextWrapper) to the hosting Activity, if any. */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
