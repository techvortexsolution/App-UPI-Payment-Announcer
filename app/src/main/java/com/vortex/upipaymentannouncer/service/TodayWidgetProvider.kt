package com.vortex.upipaymentannouncer.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.vortex.upipaymentannouncer.MainActivity
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.R
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.Money
import com.vortex.upipaymentannouncer.util.Permissions

class TodayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    companion object {
        fun refresh(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val g = PayVaniApp.graph
            val today = g.payments.todayPayments()
            val last = today.firstOrNull()
            val live = Permissions.hasNotificationAccess(ctx) && g.settings.current.announceEnabled
            val views = RemoteViews(ctx.packageName, R.layout.widget_today).apply {
                setTextViewText(R.id.widget_total, Money.format(today.sumOf { it.amountPaise }, showPaise = false))
                setTextViewText(R.id.widget_count, "${today.size} payment${if (today.size == 1) "" else "s"}")
                setTextViewText(
                    R.id.widget_last,
                    last?.let { "Last: ${Money.format(it.amountPaise)} · ${it.sender ?: it.appName} · ${Dates.time(it.timestamp)}" }
                        ?: "Waiting for payments…",
                )
                setTextViewText(R.id.widget_status, if (live) "● Live" else "● Paused")
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        ctx, 1, Intent(ctx, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
