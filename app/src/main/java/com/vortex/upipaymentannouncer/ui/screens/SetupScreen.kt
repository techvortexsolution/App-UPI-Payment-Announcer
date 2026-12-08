package com.vortex.upipaymentannouncer.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.engine.Phrases
import com.vortex.upipaymentannouncer.ui.components.IconBubble
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Permissions

/** Prominent disclosure + permission checklist. Continue unlocks only once notification access is granted. */
@Composable
fun SetupScreen(onOpenLegal: (String) -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val brand = LocalBrand.current
    val settings by g.settings.state.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }

    val access = remember(tick) { Permissions.hasNotificationAccess(ctx) }
    val notif = remember(tick) { Permissions.canPostNotifications(ctx) }
    val battery = remember(tick) { Permissions.isIgnoringBattery(ctx) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text("Let's set up your soundbox", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text("Takes less than a minute. Only the first step is required.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))

            // Prominent disclosure (Play User Data policy)
            Surface(shape = RoundedCornerShape(22.dp), color = brand.success.copy(alpha = 0.10f)) {
                Row(Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = brand.success)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("How PayVani uses notification access: ") }
                            append("it reads notifications only from the UPI apps you allow (Google Pay, PhonePe, Paytm and others) to detect money received and speak it aloud. ")
                            append("Other notifications, including OTPs and chats, are ignored and never stored. Payment details stay on this phone. PayVani has no internet access.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            StepCard(1, Icons.Rounded.NotificationsActive, "Allow notification access", "Required · lets PayVani hear payment alerts", access, "Allow") {
                Permissions.openNotificationAccess(ctx)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                StepCard(2, Icons.Rounded.NotificationsActive, "Show notifications", "Recommended · daily total, target and soundbox status", notif, "Allow") {
                    Permissions.requestPostNotifications(ctx) { notifLauncher.launch(it) }
                }
            }
            StepCard(if (Build.VERSION.SDK_INT >= 33) 3 else 2, Icons.Rounded.BatteryChargingFull, "Keep running in background", "Recommended · stops the phone from silencing PayVani", battery, "Allow") {
                Permissions.requestIgnoreBattery(ctx)
            }

            Surface(Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(Icons.Rounded.Translate, MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Announcement language", style = MaterialTheme.typography.titleSmall)
                            Text("You can change it any time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Phrases.languages.forEach { l ->
                            FilterChip(
                                selected = settings.language == l.code,
                                onClick = { g.settings.update { it.copy(language = l.code) } },
                                label = { Text(l.native) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(onClick = { g.processor.speakTest() }) {
                        Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Play test announcement")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                buildAnnotatedString {
                    append("By continuing you agree to the ")
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)) { append("Terms & Conditions") }
                    append(" and ")
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)) { append("Privacy Policy") }
                    append(".")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.TextButton(onClick = { onOpenLegal("terms") }) { Text("Read terms") }
                androidx.compose.material3.TextButton(onClick = { onOpenLegal("privacy") }) { Text("Read privacy policy") }
            }
            Spacer(Modifier.height(12.dp))
        }
        Button(
            onClick = onDone,
            enabled = access,
            modifier = Modifier.fillMaxWidth().padding(20.dp).height(56.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text(if (access) "Continue to PayVani" else "Allow notification access to continue", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun StepCard(n: Int, icon: ImageVector, title: String, subtitle: String, done: Boolean, action: String, onClick: () -> Unit) {
    val brand = LocalBrand.current
    Surface(Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(if (done) brand.success else MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(Icons.Rounded.CheckCircle, null, tint = Color.White)
                else Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("$n. $title", style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (done) Text("Done", color = brand.success, style = MaterialTheme.typography.labelLarge)
            else FilledTonalButton(onClick = onClick) { Text(action) }
        }
    }
}
