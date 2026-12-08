package com.vortex.upipaymentannouncer.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vortex.upipaymentannouncer.MainActivity
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.R
import com.vortex.upipaymentannouncer.util.Money
import com.vortex.upipaymentannouncer.util.Permissions

object Notifications {
    private const val CH_SUMMARY = "daily_summary"
    private const val CH_GOALS = "goals"
    private const val CH_STATUS = "soundbox_status"

    const val ID_SUMMARY = 1001
    const val ID_TARGET = 1002
    const val ID_SOUNDBOX = 1003
    const val ID_RESUME = 1004

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_SUMMARY, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_GOALS, "Daily target", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(
            NotificationChannel(CH_STATUS, "Soundbox status", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while always-on mode keeps announcements working in the background"
                setShowBadge(false)
            }
        )
    }

    private fun open(ctx: Context) = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    private fun post(ctx: Context, id: Int, channel: String, title: String, text: String) {
        if (!Permissions.canPostNotifications(ctx)) return
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_payvani)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open(ctx))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    fun dailySummary(ctx: Context, totalPaise: Long, count: Int) = post(
        ctx, ID_SUMMARY, CH_SUMMARY, "Today: ${Money.format(totalPaise)}",
        if (count == 0) "No UPI payments received today." else "$count payments received today. Tap for insights.",
    )

    fun targetReached(ctx: Context, totalPaise: Long) = post(
        ctx, ID_TARGET, CH_GOALS, "🎯 Daily target achieved!", "You've collected ${Money.format(totalPaise)} today. Great going!",
    )

    /** Ongoing notification of the always-on [SoundboxService]. */
    fun soundbox(ctx: Context): Notification {
        val g = PayVaniApp.graph
        val today = g.payments.todayPayments()
        val on = g.settings.current.announceEnabled
        val toggle = PendingIntent.getBroadcast(
            ctx, 11, Intent(ctx, SoundboxActionReceiver::class.java).setAction(SoundboxActionReceiver.ACTION_TOGGLE_MUTE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(ctx, CH_STATUS)
            .setSmallIcon(R.drawable.ic_stat_payvani)
            .setContentTitle(if (on) "Listening for UPI payments" else "Announcements muted")
            .setContentText("Today ${Money.format(today.sumOf { it.amountPaise })} · ${today.size} payment${if (today.size == 1) "" else "s"}")
            .setContentIntent(open(ctx))
            .addAction(0, if (on) "Mute" else "Unmute", toggle)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * After a reboot / app update on Android 17+, a mediaPlayback foreground service may not start by itself
     * (BOOT_COMPLETED cannot launch it and it would not get while-in-use audio access anyway). Tapping this
     * notification is a user interaction, which *does* allow starting it with audio access.
     */
    @SuppressLint("MissingPermission")
    fun resumeSoundbox(ctx: Context) {
        if (!Permissions.canPostNotifications(ctx)) return
        val start = PendingIntent.getForegroundService(
            ctx, 12, Intent(ctx, SoundboxService::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CH_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_payvani)
            .setContentTitle("Tap to turn on payment announcements")
            .setContentText("Android needs one tap after a restart before PayVani can speak payments.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Android needs one tap after a restart before PayVani can speak payments in the background."))
            .setContentIntent(start)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(ID_RESUME, n)
    }

    fun cancel(ctx: Context, id: Int) = NotificationManagerCompat.from(ctx).cancel(id)
}
