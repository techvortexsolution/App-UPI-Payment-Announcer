package com.vortex.upipaymentannouncer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.vortex.upipaymentannouncer.service.PaymentListenerService
import com.vortex.upipaymentannouncer.service.SoundboxService
import com.vortex.upipaymentannouncer.service.TodayWidgetProvider
import com.vortex.upipaymentannouncer.ui.nav.AppRoot
import com.vortex.upipaymentannouncer.util.Permissions

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot() }
    }

    override fun onResume() {
        super.onResume()
        // Reliability: nudge the system to re-bind our listener whenever the user opens the app.
        val access = Permissions.hasNotificationAccess(this)
        if (access) PaymentListenerService.ensureBound(this)
        // Android 17 background audio: (re)start the always-on soundbox while we are visible, so it gets
        // while-in-use audio access. Only after setup, so first-run users see the disclosure first.
        if (access && PayVaniApp.graph.settings.current.setupDone) SoundboxService.sync(this)
        TodayWidgetProvider.refresh(this)
    }
}
