package com.vortex.upipaymentannouncer.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.vortex.upipaymentannouncer.PayVaniApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * "Always-on soundbox": a foreground service of type mediaPlayback that keeps PayVani allowed to play audio
 * while it is in the background.
 *
 * Why it exists — Android 17 (API 37) background-audio hardening: an app that is not visible may only start
 * playback, request audio focus or change volume while it runs a foreground service, and (for apps targeting
 * API 37) that service must have *while-in-use* capability. A service started while an Activity is visible,
 * or from a notification tap, gets it. A service started from BOOT_COMPLETED or a listener callback does not.
 * So the service is only ever started from:
 *  1. [com.vortex.upipaymentannouncer.MainActivity.onResume] (app visible),
 *  2. the Settings / Health check toggle (app visible),
 *  3. the "Tap to turn on" notification posted after a reboot or app update ([Notifications.resumeSoundbox]).
 *
 * It does no work itself: the NotificationListenerService + [PaymentProcessor] + Announcer do the speaking;
 * this only holds the foreground state and shows today's total in its ongoing notification.
 */
class SoundboxService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must call startForeground() promptly after startForegroundService(), even if we stop right away.
        val ok = try {
            ServiceCompat.startForeground(
                this, Notifications.ID_SOUNDBOX, Notifications.soundbox(this),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
            true
        } catch (_: Exception) {
            // ForegroundServiceStartNotAllowedException (started from background) or similar.
            false
        }
        if (!ok || !PayVaniApp.graph.settings.current.alwaysOn) {
            stop()
            return START_NOT_STICKY
        }
        _running.value = true
        Notifications.cancel(this, Notifications.ID_RESUME)
        return START_STICKY
    }

    private fun stop() {
        _running.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        _running.value = false
        super.onDestroy()
    }

    companion object {
        private val _running = MutableStateFlow(false)
        /** True while the foreground service is up. Observed by Home / Health check / Settings. */
        val running: StateFlow<Boolean> = _running

        /** Call only while PayVani is visible (see class docs). Returns false if Android refused. */
        fun start(ctx: Context): Boolean = runCatching {
            ContextCompat.startForegroundService(ctx, Intent(ctx, SoundboxService::class.java))
            true
        }.getOrDefault(false)

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, SoundboxService::class.java))
            _running.value = false
        }

        /** Starts or stops the service to match the "Always-on soundbox" setting. Call from the foreground. */
        fun sync(ctx: Context) {
            if (PayVaniApp.graph.settings.current.alwaysOn) {
                if (!_running.value) start(ctx)
            } else if (_running.value) {
                stop(ctx)
            }
        }

        /** Re-renders the ongoing notification (today's total / mute state) if the service is running. */
        @SuppressLint("MissingPermission")
        fun refresh(ctx: Context) {
            if (!_running.value) return
            runCatching { NotificationManagerCompat.from(ctx).notify(Notifications.ID_SOUNDBOX, Notifications.soundbox(ctx)) }
        }
    }
}

/** Handles the "Mute / Unmute" action on the always-on notification. */
class SoundboxActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE_MUTE) return
        PayVaniApp.graph.settings.update { it.copy(announceEnabled = !it.announceEnabled) }
        SoundboxService.refresh(context)
        TodayWidgetProvider.refresh(context)
    }

    companion object {
        const val ACTION_TOGGLE_MUTE = "com.vortex.upipaymentannouncer.action.TOGGLE_MUTE"
    }
}
