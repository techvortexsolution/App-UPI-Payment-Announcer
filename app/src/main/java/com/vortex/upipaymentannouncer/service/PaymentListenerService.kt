package com.vortex.upipaymentannouncer.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.engine.UpiApps
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Receives every posted notification from the system but immediately discards anything that is not
 * from the UPI allow-list. Only parsed payment events are stored; raw notifications are never kept.
 *
 * Callbacks arrive on the main thread, so the parse → DB → announce pipeline runs on a single worker thread
 * (keeps the UI smooth and keeps payments strictly in arrival order).
 */
class PaymentListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        Health.setConnected(this, true)
        TodayWidgetProvider.refresh(this)
    }

    override fun onListenerDisconnected() {
        Health.setConnected(this, false)
        TodayWidgetProvider.refresh(this)
        runCatching { requestRebind(ComponentName(this, PaymentListenerService::class.java)) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (UpiApps.find(pkg) == null) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras ?: return
        // Copy everything we need now; the StatusBarNotification must not be used off the binder callback.
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val big = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val key = sbn.key
        val postTime = sbn.postTime
        val whenTime = n.`when`
        worker.execute {
            runCatching {
                PayVaniApp.graph.processor.onNotification(pkg, key, title, text, big, postTime, whenTime)
            }
        }
    }

    companion object {
        private val worker: ExecutorService = Executors.newSingleThreadExecutor { r -> Thread(r, "payvani-listener") }

        /** Asks the system to re-bind the listener if it was killed (common on aggressive OEMs). */
        fun ensureBound(ctx: Context) {
            runCatching { requestRebind(ComponentName(ctx, PaymentListenerService::class.java)) }
        }
    }
}
