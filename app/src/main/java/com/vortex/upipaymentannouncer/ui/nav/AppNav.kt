package com.vortex.upipaymentannouncer.ui.nav

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.vortex.upipaymentannouncer.service.SoundboxService
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.ui.screens.AppsScreen
import com.vortex.upipaymentannouncer.ui.screens.HealthScreen
import com.vortex.upipaymentannouncer.ui.screens.HelpScreen
import com.vortex.upipaymentannouncer.ui.screens.LegalScreen
import com.vortex.upipaymentannouncer.ui.screens.MainScreen
import com.vortex.upipaymentannouncer.ui.screens.OnboardingScreen
import com.vortex.upipaymentannouncer.ui.screens.QrScreen
import com.vortex.upipaymentannouncer.ui.screens.SetupScreen
import com.vortex.upipaymentannouncer.ui.screens.SplashScreen
import com.vortex.upipaymentannouncer.ui.theme.PayVaniTheme

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val SETUP = "setup"
    const val MAIN = "main"
    const val LEGAL = "legal/{doc}"
    const val QR = "qr"
    const val HEALTH = "health"
    const val APPS = "apps"
    const val HELP = "help"
    fun legal(doc: String) = "legal/$doc"
}

@Composable
fun AppRoot() {
    val g = PayVaniApp.graph
    val settings by g.settings.state.collectAsStateWithLifecycle()
    PayVaniTheme(settings.themeId, settings.darkMode) {
        val nav = rememberNavController()
        val resumed = { nav.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED }

        /**
         * Navigates forward. User-triggered navigation is ignored while a transition is still running
         * (current entry not RESUMED) — this stops double-taps from stacking two screens.
         * Flow navigation (splash → onboarding → setup → main) passes [force] so it can never get stuck.
         */
        fun go(route: String, popCurrent: String? = null, force: Boolean = false) {
            if (!force && !resumed()) return
            nav.navigate(route) {
                launchSingleTop = true
                if (popCurrent != null) popUpTo(popCurrent) { inclusive = true }
            }
        }

        /** Pops one screen. Ignored mid-transition so a double-tap on Back can't pop Main and blank the app. */
        fun back() {
            if (resumed() && nav.previousBackStackEntry != null) nav.popBackStack()
        }

        // Large screens / foldables / tablets (Android 17 ignores orientation & resizability opt-outs):
        // keep content at a readable width, centred, instead of stretching edge to edge.
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            NavHost(
                navController = nav,
                startDestination = Routes.SPLASH,
                modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize(),
                enterTransition = { slideInHorizontally(tween(320)) { it / 5 } + fadeIn(tween(320)) },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(250)) },
                popExitTransition = { slideOutHorizontally(tween(280)) { it / 5 } + fadeOut(tween(280)) },
            ) {
                composable(Routes.SPLASH, enterTransition = { fadeIn() }, exitTransition = { fadeOut(tween(350)) }) {
                    SplashScreen(returning = settings.setupDone) {
                        val s = g.settings.current
                        val next = when {
                            !s.onboardingDone -> Routes.ONBOARDING
                            !s.setupDone -> Routes.SETUP
                            else -> Routes.MAIN
                        }
                        go(next, Routes.SPLASH, force = true)
                    }
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen {
                        g.settings.update { it.copy(onboardingDone = true) }
                        go(Routes.SETUP, Routes.ONBOARDING, force = true)
                    }
                }
                composable(Routes.SETUP) {
                    val ctx = LocalContext.current
                    SetupScreen(onOpenLegal = { go(Routes.legal(it)) }) {
                        g.settings.update { it.copy(setupDone = true) }
                        SoundboxService.sync(ctx) // first chance to start always-on mode (app is visible)
                        go(Routes.MAIN, Routes.SETUP, force = true)
                    }
                }
                composable(Routes.MAIN) {
                    MainScreen(
                        onOpenLegal = { go(Routes.legal(it)) },
                        onOpenQr = { go(Routes.QR) },
                        onOpenHealth = { go(Routes.HEALTH) },
                        onOpenApps = { go(Routes.APPS) },
                        onOpenHelp = { go(Routes.HELP) },
                    )
                }
                composable(Routes.LEGAL) { entry ->
                    LegalScreen(entry.arguments?.getString("doc") ?: "terms", ::back)
                }
                composable(Routes.QR) { QrScreen(::back) }
                composable(Routes.HEALTH) { HealthScreen(::back) }
                composable(Routes.APPS) { AppsScreen(::back) }
                composable(Routes.HELP) { HelpScreen(onBack = ::back, onOpenHealth = { go(Routes.HEALTH) }) }
            }
        }
    }
}

/** Max width of app content on large screens. */
val MAX_CONTENT_WIDTH = 720.dp
