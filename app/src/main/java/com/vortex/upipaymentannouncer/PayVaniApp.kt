package com.vortex.upipaymentannouncer

import android.app.Application
import android.content.Context
import com.vortex.upipaymentannouncer.data.PaymentRepository
import com.vortex.upipaymentannouncer.data.SettingsRepository
import com.vortex.upipaymentannouncer.engine.Announcer
import com.vortex.upipaymentannouncer.service.Alarms
import com.vortex.upipaymentannouncer.service.Notifications
import com.vortex.upipaymentannouncer.service.PaymentProcessor

/** Manual dependency graph: a handful of process-wide singletons. */
class AppGraph(context: Context) {
    val settings = SettingsRepository(context)
    val payments = PaymentRepository(context)
    val announcer = Announcer(context, settings)
    val processor = PaymentProcessor(context, settings, payments, announcer)
}

class PayVaniApp : Application() {
    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        deleteSharedPreferences("payvani_store") // legacy coin data from early builds
        Notifications.createChannels(this)
        Alarms.scheduleDailySummary(this)
    }

    companion object {
        lateinit var graph: AppGraph
            private set
    }
}
