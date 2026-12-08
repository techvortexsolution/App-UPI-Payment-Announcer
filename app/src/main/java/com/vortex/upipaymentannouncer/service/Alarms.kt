package com.vortex.upipaymentannouncer.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.NEEDS_ALWAYS_ON
import java.util.Calendar

object Alarms {
    private fun pi(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 7, Intent(ctx, DailySummaryReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Schedules (inexact, battery friendly) the next daily summary, or cancels it. */
    fun scheduleDailySummary(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val s = PayVaniApp.graph.settings.current
        am.cancel(pi(ctx))
        if (!s.dailySummary) return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, s.summaryMinutes / 60)
            set(Calendar.MINUTE, s.summaryMinutes % 60)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 60_000) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        am.setWindow(AlarmManager.RTC_WAKEUP, next, 10 * 60_000L, pi(ctx))
    }
}

class DailySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val g = PayVaniApp.graph
        val today = g.payments.todayPayments()
        Notifications.dailySummary(context, today.sumOf { it.amountPaise }, today.size)
        Alarms.scheduleDailySummary(context)
    }
}

/** Runs after reboot and after PayVani is updated (MY_PACKAGE_REPLACED). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Alarms.scheduleDailySummary(context)
        PaymentListenerService.ensureBound(context)
        TodayWidgetProvider.refresh(context)
        // Android 17+: background audio needs the always-on service, which can't be started from here
        // (mediaPlayback FGS is not allowed from BOOT_COMPLETED). Ask the user for one tap instead.
        val s = PayVaniApp.graph.settings.current
        if (NEEDS_ALWAYS_ON && s.alwaysOn && s.setupDone && com.vortex.upipaymentannouncer.util.Permissions.hasNotificationAccess(context)) {
            Notifications.resumeSoundbox(context)
        }
    }
}
