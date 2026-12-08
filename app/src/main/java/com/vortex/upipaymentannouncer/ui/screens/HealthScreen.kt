package com.vortex.upipaymentannouncer.ui.screens

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.engine.Phrases
import com.vortex.upipaymentannouncer.service.Health
import com.vortex.upipaymentannouncer.service.PaymentListenerService
import com.vortex.upipaymentannouncer.service.SoundboxService
import com.vortex.upipaymentannouncer.data.NEEDS_ALWAYS_ON
import com.vortex.upipaymentannouncer.ui.components.GradientCard
import com.vortex.upipaymentannouncer.ui.components.ProgressRing
import com.vortex.upipaymentannouncer.ui.components.PvTopBar
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.OemHelper
import com.vortex.upipaymentannouncer.util.Permissions

private enum class Level { OK, WARN, FAIL }
private data class Check(val title: String, val detail: String, val level: Level, val action: String? = null, val fix: (() -> Unit)? = null)

@Composable
fun HealthScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val brand = LocalBrand.current
    val s by g.settings.state.collectAsStateWithLifecycle()
    val connected by Health.connected.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val soundbox by SoundboxService.running.collectAsStateWithLifecycle()

    val checks = remember(tick, s, connected, soundbox) {
        buildChecks(ctx, s.announceEnabled, s.language, s.maxVolume, connected, s.alwaysOn, soundbox) {
            Permissions.requestPostNotifications(ctx) { notifLauncher.launch(it) }
        }
    }
    val score = checks.count { it.level == Level.OK } / checks.size.toFloat()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PvTopBar("Health check", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp)) {
            GradientCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(score, Modifier.size(84.dp)) {
                        Text("${(score * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            when {
                                checks.any { it.level == Level.FAIL } -> "Action needed"
                                checks.any { it.level == Level.WARN } -> "Almost perfect"
                                else -> "All systems go!"
                            },
                            color = Color.White, style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "Last listener connection: " + Health.lastConnected(ctx).let { if (it == 0L) "never" else Dates.full(it) },
                            color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "Last payment detected: " + Health.lastEvent(ctx).let { if (it == 0L) "none yet" else Dates.full(it) },
                            color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            checks.forEach { c -> CheckRow(c) }
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = brand.warning.copy(alpha = 0.12f)) {
                Row(Modifier.padding(14.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = brand.warning)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${OemHelper.brandLabel} phones", style = MaterialTheme.typography.titleSmall)
                        Text(OemHelper.tips, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { g.processor.simulate() }, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Text("Run end-to-end test (demo payment)")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun buildChecks(
    ctx: Context, announce: Boolean, lang: String, boost: Boolean, connected: Boolean,
    alwaysOn: Boolean, soundbox: Boolean, askNotif: () -> Unit,
): List<Check> {
    val g = PayVaniApp.graph
    val access = Permissions.hasNotificationAccess(ctx)
    val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val langOk = g.announcer.isLanguageSupported(lang)
    val turnOnSoundbox = {
        g.settings.update { it.copy(alwaysOn = true) }
        SoundboxService.sync(ctx)
    }
    // Android 17+: without the always-on foreground service, background announcements are silenced.
    val background = when {
        alwaysOn && soundbox -> Check("Background audio", "Always-on soundbox is running", Level.OK)
        NEEDS_ALWAYS_ON -> Check(
            "Background audio", "Android 17 silences apps in the background. Turn on always-on mode.",
            Level.FAIL, "Turn on", turnOnSoundbox,
        )
        alwaysOn -> Check("Background audio", "Always-on mode is starting…", Level.WARN, "Start", turnOnSoundbox)
        else -> Check("Background audio", "Works on this Android version · always-on mode is optional", Level.OK)
    }
    return listOf(
        Check("Notification access", if (access) "Granted" else "PayVani can't see payment alerts", if (access) Level.OK else Level.FAIL, "Allow") { Permissions.openNotificationAccess(ctx) },
        Check(
            "Listener connected", if (connected) "Receiving notifications right now" else "Not connected yet — tap Reconnect",
            if (connected) Level.OK else if (access) Level.WARN else Level.FAIL, "Reconnect",
        ) { PaymentListenerService.ensureBound(ctx) },
        background,
        Check("Announcements", if (announce) "On" else "Muted", if (announce) Level.OK else Level.WARN, "Unmute") {
            g.settings.update { it.copy(announceEnabled = true) }
        },
        Check("Battery optimisation", if (Permissions.isIgnoringBattery(ctx)) "Unrestricted" else "Restricted — Android may stop PayVani",
            if (Permissions.isIgnoringBattery(ctx)) Level.OK else Level.WARN, "Fix") { Permissions.requestIgnoreBattery(ctx) },
        Check("App notifications", if (Permissions.canPostNotifications(ctx)) "Allowed" else "Blocked",
            if (Permissions.canPostNotifications(ctx)) Level.OK else Level.WARN, "Allow",
            askNotif),
        Check(
            "Media volume", "${vol * 100 / max.coerceAtLeast(1)}%" + if (boost) " · auto-boost on" else "",
            if (boost || vol * 2 >= max) Level.OK else Level.WARN, "Boost",
        ) { g.settings.update { it.copy(maxVolume = true) } },
        Check(
            "Voice for ${Phrases.lang(lang).label}", if (langOk) "Installed" else "Not installed — English will be used",
            if (langOk) Level.OK else Level.WARN, "Install",
        ) { Permissions.installTtsData(ctx) },
        Check("Auto-start", "Some phones block background apps. Open to allow.", Level.OK, "Open") { OemHelper.openAutostart(ctx) },
    )
}

@Composable
private fun CheckRow(c: Check) {
    val brand = LocalBrand.current
    val color = when (c.level) { Level.OK -> brand.success; Level.WARN -> brand.warning; Level.FAIL -> brand.danger }
    Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).background(color.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (c.level == Level.OK) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, style = MaterialTheme.typography.titleSmall)
                Text(c.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (c.level != Level.OK && c.fix != null) FilledTonalButton(onClick = c.fix) { Text(c.action ?: "Fix") }
            else if (c.title == "Auto-start" && c.fix != null) FilledTonalButton(onClick = c.fix) { Text(c.action ?: "Open") }
        }
    }
}
