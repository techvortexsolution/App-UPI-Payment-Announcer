package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.Payment
import com.vortex.upipaymentannouncer.service.Health
import com.vortex.upipaymentannouncer.service.SoundboxService
import com.vortex.upipaymentannouncer.data.NEEDS_ALWAYS_ON
import com.vortex.upipaymentannouncer.ui.components.EmptyState
import com.vortex.upipaymentannouncer.ui.components.GradientCard
import com.vortex.upipaymentannouncer.ui.components.PaymentRow
import com.vortex.upipaymentannouncer.ui.components.ProgressRing
import com.vortex.upipaymentannouncer.ui.components.SectionTitle
import com.vortex.upipaymentannouncer.ui.components.StatusPill
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.Money
import com.vortex.upipaymentannouncer.util.Permissions
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun HomeScreen(onOpenHistory: () -> Unit, onOpenStore: () -> Unit, onOpenQr: () -> Unit, onOpenHealth: () -> Unit) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val brand = LocalBrand.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val payments by g.payments.payments.collectAsStateWithLifecycle()
    val settings by g.settings.state.collectAsStateWithLifecycle()
    val connected by Health.connected.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val access = remember(tick) { Permissions.hasNotificationAccess(ctx) }
    var selected by remember { mutableStateOf<Payment?>(null) }

    val startToday = Dates.startOfDay()
    val today = payments.filter { it.timestamp >= startToday }
    val total = today.sumOf { it.amountPaise }
    val yesterday = payments.filter { it.timestamp in (startToday - Dates.DAY) until startToday }.sumOf { it.amountPaise }
    val listening = access && settings.announceEnabled

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(settings.shopName.ifBlank { "PayVani" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                }
                androidx.compose.material3.FilledTonalIconButton(onClick = onOpenStore) {
                    Icon(Icons.Rounded.Palette, "Themes & sounds")
                }
            }
        }
        item {
            HeroCard(
                totalPaise = total, count = today.size, yesterdayPaise = yesterday,
                target = settings.dailyTarget, listening = listening, accessOk = access,
                muted = !settings.announceEnabled, connected = connected,
                lastPayment = today.firstOrNull(),
                onStatus = {
                    if (!access) onOpenHealth() else {
                        g.settings.update { it.copy(announceEnabled = !it.announceEnabled) }
                        scope.launch { snackbar.showSnackbar(if (settings.announceEnabled) "Announcements muted" else "Announcements on") }
                    }
                },
            )
        }
        if (!access) item {
            Surface(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp), color = brand.danger.copy(alpha = 0.10f),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = brand.danger)
                    Spacer(Modifier.width(10.dp))
                    Text("Notification access is off. Payments won't be announced.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { Permissions.openNotificationAccess(ctx) }) { Text("Fix") }
                }
            }
        }
        if (access && NEEDS_ALWAYS_ON && !settings.alwaysOn) item {
            // Android 17+: background announcements need the always-on soundbox (foreground service).
            Surface(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp), color = brand.warning.copy(alpha = 0.12f),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = brand.warning)
                    Spacer(Modifier.width(10.dp))
                    Text("Turn on always-on mode so payments are announced while PayVani is closed.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = {
                        g.settings.update { it.copy(alwaysOn = true) }
                        SoundboxService.sync(ctx)
                    }) { Text("Turn on") }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Rounded.RecordVoiceOver, "Speak\ntotal", Color(0xFF7C3AED), Modifier.weight(1f)) { g.processor.speakTodayTotal() }
                QuickAction(Icons.Rounded.Campaign, "Test\nalert", Color(0xFFF2386B), Modifier.weight(1f)) { g.processor.speakTest() }
                QuickAction(Icons.Rounded.QrCode2, "Shop\nQR", Color(0xFF0EA5E9), Modifier.weight(1f), onOpenQr)
                QuickAction(Icons.Rounded.HealthAndSafety, "Health\ncheck", Color(0xFF16A34A), Modifier.weight(1f), onOpenHealth)
            }
        }
        item {
            SectionTitle("Recent payments", Modifier.padding(horizontal = 20.dp), action = if (payments.isNotEmpty()) "See all" else null, onAction = onOpenHistory)
        }
        if (payments.isEmpty()) item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                EmptyState(Icons.Rounded.VolumeUp, "No payments yet", "When a customer pays you on any UPI app, it shows up here and is announced aloud.")
                Button(onClick = { g.processor.simulate() }, shape = RoundedCornerShape(16.dp)) { Text("Try a demo payment") }
            }
        } else items(payments.take(8), key = { it.id }) { p ->
            Box(Modifier.padding(horizontal = 12.dp)) { PaymentRow(p, onClick = { selected = p }) }
        }
    }

    selected?.let { PaymentSheet(it) { selected = null } }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning 👋"
    in 12..16 -> "Good afternoon 👋"
    in 17..21 -> "Good evening 👋"
    else -> "Working late? 🌙"
}

@Composable
private fun HeroCard(
    totalPaise: Long, count: Int, yesterdayPaise: Long, target: Int,
    listening: Boolean, accessOk: Boolean, muted: Boolean, connected: Boolean,
    lastPayment: Payment?, onStatus: () -> Unit,
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(totalPaise) { anim.animateTo(totalPaise.toFloat(), tween(900, easing = FastOutSlowInEasing)) }
    GradientCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()) {
        // decorative circles
        Box(Modifier.size(180.dp).align(Alignment.TopEnd).padding(0.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f)))
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    ok = listening,
                    text = when {
                        !accessOk -> "Setup needed"
                        muted -> "Muted · tap to unmute"
                        connected -> "Listening live"
                        else -> "Ready"
                    },
                    onClick = onStatus,
                )
                Spacer(Modifier.weight(1f))
                Icon(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, null, tint = Color.White)
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Today's collection", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        Money.format(anim.value.toLong(), showPaise = false),
                        color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black,
                    )
                    Text(
                        "$count payment${if (count == 1) "" else "s"}" + if (count > 0) " · avg ${Money.format(totalPaise / count, false)}" else "",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (target > 0) {
                    val progress = totalPaise / (target * 100f)
                    ProgressRing(progress, Modifier.size(86.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(progress * 100).toInt().coerceAtMost(999)}%", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Text("of target", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                        }
                    }
                } else {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.TrackChanges, null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            val diff = totalPaise - yesterdayPaise
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    lastPayment?.let { "Last: ${Money.format(it.amountPaise)} · ${Dates.time(it.timestamp)} · ${it.sender ?: it.appName}" }
                        ?: "Waiting for your first payment today…",
                    color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (yesterdayPaise > 0) Text(
                    (if (diff >= 0) "▲ " else "▼ ") + Money.format(kotlin.math.abs(diff), false) + " vs yday",
                    color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color)
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, lineHeight = 14.sp)
        }
    }
}
