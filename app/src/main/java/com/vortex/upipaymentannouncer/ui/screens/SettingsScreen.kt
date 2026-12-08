package com.vortex.upipaymentannouncer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Speaker
import com.vortex.upipaymentannouncer.data.NEEDS_ALWAYS_ON
import com.vortex.upipaymentannouncer.service.SoundboxService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.BuildConfig
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.AppSettings
import com.vortex.upipaymentannouncer.data.Catalog
import com.vortex.upipaymentannouncer.engine.Phrases
import com.vortex.upipaymentannouncer.engine.UpiApps
import com.vortex.upipaymentannouncer.service.Alarms
import com.vortex.upipaymentannouncer.service.TodayWidgetProvider
import com.vortex.upipaymentannouncer.ui.components.ScreenHeader
import com.vortex.upipaymentannouncer.ui.components.SettingRow
import com.vortex.upipaymentannouncer.ui.components.SettingSlider
import com.vortex.upipaymentannouncer.ui.components.SettingSwitch
import com.vortex.upipaymentannouncer.ui.components.SettingsGroup
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.OemHelper
import com.vortex.upipaymentannouncer.util.Permissions
import com.vortex.upipaymentannouncer.util.Share
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Shown in Settings → About when set. Fill in before publishing. */
private const val SUPPORT_EMAIL = ""

private sealed interface SettingsDialog {
    data object Language : SettingsDialog
    data object Repeat : SettingsDialog
    data class Number(val title: String, val hint: String, val value: Int, val onSave: (Int) -> Unit) : SettingsDialog
    data class TextInput(val title: String, val hint: String, val value: String, val onSave: (String) -> Unit) : SettingsDialog
    data class Time(val title: String, val minutes: Int, val onSave: (Int) -> Unit) : SettingsDialog
    data object Reset : SettingsDialog
}

@Composable
fun SettingsScreen(
    onOpenLegal: (String) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenStore: (Int) -> Unit,
    onOpenHelp: () -> Unit,
) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val brand = LocalBrand.current
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val s by g.settings.state.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val battery = remember(tick) { Permissions.isIgnoringBattery(ctx) }
    val access = remember(tick) { Permissions.hasNotificationAccess(ctx) }
    val canNotify = remember(tick) { Permissions.canPostNotifications(ctx) }
    val soundboxRunning by SoundboxService.running.collectAsStateWithLifecycle()
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    fun set(block: (AppSettings) -> AppSettings) = g.settings.update(block)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Settings", "Tune your soundbox")
        AppInfoCard(access = access, announcing = s.announceEnabled, onClick = onOpenHealth)
        QuickLinks(onPrivacy = { onOpenLegal("privacy") }, onTerms = { onOpenLegal("terms") }, onHelp = onOpenHelp)

        SettingsGroup("Appearance") {
            SettingRow(Icons.Rounded.Palette, "Theme", "Tap a colour to apply instantly", value = Catalog.theme(s.themeId).name)
            ThemePicker(
                selected = s.themeId,
                onPick = { id -> set { it.copy(themeId = id) } },
            )
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.vortex.upipaymentannouncer.ui.components.IconBubble(Icons.Rounded.DarkMode, MaterialTheme.colorScheme.primary, 38.dp)
                    Spacer(Modifier.width(14.dp))
                    Text("Dark mode", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(8.dp))
                val modes = listOf("System", "Light", "Dark")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 52.dp)) {
                    modes.forEachIndexed { i, m ->
                        SegmentedButton(s.darkMode == i, { set { it.copy(darkMode = i) } }, SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(m) }
                    }
                }
                if (Catalog.theme(s.themeId).forceDark) Text(
                    "${Catalog.theme(s.themeId).name} is always dark.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 52.dp, top = 4.dp),
                )
            }
            SettingRow(Icons.Rounded.Storefront, "Theme & sound store", "All themes, chimes, voices and styles — free", value = "Free") { onOpenStore(0) }
        }

        SettingsGroup("Announcements") {
            SettingSwitch(Icons.Rounded.Campaign, "Announce payments", "Speak every received payment aloud", s.announceEnabled) { v ->
                set { it.copy(announceEnabled = v) }; TodayWidgetProvider.refresh(ctx)
            }
            SettingRow(Icons.Rounded.Translate, "Language", "Voice language for announcements", value = Phrases.lang(s.language).native) { dialog = SettingsDialog.Language }
            SettingRow(Icons.Rounded.TextFields, "Announcement style", Catalog.style(s.styleId).example, value = Catalog.style(s.styleId).name) { onOpenStore(3) }
            SettingSwitch(Icons.Rounded.Person, "Include sender name", "“…from Rahul Sharma”", s.includeSender) { v -> set { it.copy(includeSender = v) } }
            SettingRow(Icons.Rounded.Storefront, "Shop / business name", "Spoken after each payment", value = s.shopName.ifBlank { "Not set" }) {
                dialog = SettingsDialog.TextInput("Shop name", "e.g. Sharma General Store", s.shopName) { v -> set { it.copy(shopName = v.trim().take(40)) } }
            }
            SettingRow(Icons.Rounded.Repeat, "Repeat announcement", "Useful in noisy shops", value = "${s.repeatCount}×") { dialog = SettingsDialog.Repeat }
            SettingSwitch(Icons.Rounded.Functions, "Say today's total", "Adds running total after each payment", s.sayTodayTotal) { v -> set { it.copy(sayTodayTotal = v) } }
            SettingRow(Icons.Rounded.PlayCircle, "Play test announcement", null) { g.processor.speakTest() }
        }

        SettingsGroup("Voice & sound") {
            SettingRow(Icons.Rounded.RecordVoiceOver, "Voice", Catalog.voice(s.voiceId).description, value = Catalog.voice(s.voiceId).name) { onOpenStore(2) }
            SettingRow(Icons.Rounded.MusicNote, "Chime before announcement", Catalog.chime(s.chimeId).description, value = Catalog.chime(s.chimeId).name) { onOpenStore(1) }
            SettingSlider(Icons.Rounded.Speed, "Speaking speed", s.speed, 0.6f..1.6f, steps = 9, label = { "%.1fx".format(it) }) { v ->
                set { it.copy(speed = (Math.round(v * 10) / 10f)) }
            }
            SettingSwitch(Icons.Rounded.VolumeUp, "Boost volume while announcing", "Raises media volume to max, then restores it", s.maxVolume) { v -> set { it.copy(maxVolume = v) } }
            SettingRow(Icons.Rounded.GraphicEq, "Text-to-speech engine", "Install voices or change the engine") { Permissions.openTtsSettings(ctx) }
        }

        SettingsGroup("Smart rules") {
            SettingRow(Icons.Rounded.TrackChanges, "Daily sales target", "Celebrate when you hit it", value = if (s.dailyTarget > 0) "₹${s.dailyTarget}" else "Off") {
                dialog = SettingsDialog.Number("Daily target (₹)", "0 to turn off", s.dailyTarget) { v -> set { it.copy(dailyTarget = v) } }
            }
            SettingRow(Icons.Rounded.Warning, "Big payment alert", "Double chime + special phrase", value = if (s.bigAmount > 0) "≥ ₹${s.bigAmount}" else "Off") {
                dialog = SettingsDialog.Number("Big payment from (₹)", "0 to turn off", s.bigAmount) { v -> set { it.copy(bigAmount = v) } }
            }
            SettingRow(Icons.Rounded.Functions, "Minimum amount to announce", "Smaller payments are saved silently", value = if (s.minAmount > 0) "₹${s.minAmount}" else "Any") {
                dialog = SettingsDialog.Number("Minimum amount (₹)", "0 announces everything", s.minAmount) { v -> set { it.copy(minAmount = v) } }
            }
            SettingSwitch(Icons.Rounded.Bedtime, "Quiet hours", "${Dates.hm(s.quietStart)} – ${Dates.hm(s.quietEnd)} · payments saved silently", s.quietEnabled) { v -> set { it.copy(quietEnabled = v) } }
            if (s.quietEnabled) {
                SettingRow(Icons.Rounded.Schedule, "Quiet from", null, value = Dates.hm(s.quietStart)) {
                    dialog = SettingsDialog.Time("Quiet hours start", s.quietStart) { v -> set { it.copy(quietStart = v) } }
                }
                SettingRow(Icons.Rounded.Schedule, "Quiet until", null, value = Dates.hm(s.quietEnd)) {
                    dialog = SettingsDialog.Time("Quiet hours end", s.quietEnd) { v -> set { it.copy(quietEnd = v) } }
                }
            }
            SettingRow(Icons.Rounded.Apps, "Payment apps", "Choose which apps to listen to", value = "${UpiApps.all.size - s.disabledApps.count { d -> UpiApps.all.any { it.pkg == d } }}/${UpiApps.all.size}", onClick = onOpenApps)
        }

        SettingsGroup("Reports") {
            SettingSwitch(Icons.Rounded.NotificationsActive, "Daily summary notification", "Today's total every evening", s.dailySummary) { v ->
                set { it.copy(dailySummary = v) }; Alarms.scheduleDailySummary(ctx)
            }
            if (s.dailySummary) SettingRow(Icons.Rounded.Schedule, "Summary time", null, value = Dates.hm(s.summaryMinutes)) {
                dialog = SettingsDialog.Time("Daily summary time", s.summaryMinutes) { v -> set { it.copy(summaryMinutes = v) }; Alarms.scheduleDailySummary(ctx) }
            }
            SettingRow(Icons.Rounded.FileDownload, "Export all payments (CSV)", "Open in Excel / Sheets or send to your accountant") {
                scope.launch {
                    val list = g.payments.payments.value
                    if (list.isEmpty()) snackbar.showSnackbar("No payments to export yet")
                    else Share.file(ctx, withContext(Dispatchers.IO) { g.payments.exportCsv(list) }, "text/csv", "Export payments")
                }
            }
            SettingRow(Icons.Rounded.QrCode2, "Shop QR code", "Show a UPI QR for customers", onClick = onOpenQr)
        }

        SettingsGroup("Permissions & reliability") {
            SettingRow(
                Icons.Rounded.NotificationsActive, "Notification access",
                if (access) "Granted — PayVani can hear payment alerts" else "Off — payments will not be announced",
                tint = if (access) brand.success else brand.danger,
                value = if (access) "On" else "Fix",
            ) { Permissions.openNotificationAccess(ctx) }
            SettingSwitch(
                Icons.Rounded.Speaker, "Always-on soundbox",
                when {
                    s.alwaysOn && soundboxRunning -> "Active — announcements work even when PayVani is closed"
                    NEEDS_ALWAYS_ON -> "Needed on Android 17+ to speak payments in the background"
                    else -> "Extra reliability on phones that close background apps"
                } + " · shows a small status notification",
                s.alwaysOn,
            ) { v -> set { it.copy(alwaysOn = v) }; SoundboxService.sync(ctx) }
            SettingRow(
                Icons.Rounded.NotificationsActive, "App notifications",
                if (canNotify) "Allowed — daily summary, target and status alerts" else "Blocked — you'll miss daily summaries",
                tint = if (canNotify) brand.success else brand.warning,
                value = if (canNotify) "On" else "Fix",
            ) { Permissions.requestPostNotifications(ctx) { notifLauncher.launch(it) } }
            SettingRow(Icons.Rounded.HealthAndSafety, "Health check", "Find out why announcements might stop", tint = brand.success, onClick = onOpenHealth)
            SettingRow(
                Icons.Rounded.BatteryChargingFull, "Battery optimisation",
                if (battery) "Unrestricted — great!" else "Restricted — PayVani may be silenced",
                tint = if (battery) brand.success else brand.danger,
                value = if (battery) "Off" else "Fix",
            ) { Permissions.requestIgnoreBattery(ctx) }
            SettingRow(Icons.Rounded.RocketLaunch, "Auto-start (${OemHelper.brandLabel})", OemHelper.tips) { OemHelper.openAutostart(ctx) }
        }

        SettingsGroup("Data") {
            SettingRow(Icons.Rounded.BugReport, "Add a demo payment", "Runs the full pipeline with sample data") {
                g.processor.simulate(); scope.launch { snackbar.showSnackbar("Demo payment added") }
            }
            SettingRow(Icons.Rounded.DeleteForever, "Delete all payment history", "Cannot be undone", tint = brand.danger) { dialog = SettingsDialog.Reset }
        }

        SettingsGroup("About") {
            SettingRow(Icons.AutoMirrored.Rounded.HelpOutline, "Help & FAQ", "Fix common problems, learn the features", onClick = onOpenHelp)
            SettingRow(Icons.Rounded.Policy, "Privacy Policy", "How your data stays on this phone") { onOpenLegal("privacy") }
            SettingRow(Icons.Rounded.Description, "Terms & Conditions", "Rules for using PayVani") { onOpenLegal("terms") }
            if (SUPPORT_EMAIL.isNotBlank()) SettingRow(Icons.Rounded.Email, "Contact support", SUPPORT_EMAIL) {
                Permissions.start(
                    ctx,
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL"))
                        .putExtra(Intent.EXTRA_SUBJECT, "PayVani ${BuildConfig.VERSION_NAME} feedback (${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE})"),
                    null,
                )
            }
            SettingRow(Icons.Rounded.Share, "Share PayVani", "Help another shopkeeper") {
                Share.text(ctx, "I use PayVani to hear every UPI payment at my shop — free, offline and no AutoPay. https://play.google.com/store/apps/details?id=${ctx.packageName}", "Share PayVani")
            }
            SettingRow(Icons.Rounded.Star, "Rate us", "It really helps") {
                Permissions.start(
                    ctx, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ctx.packageName}")),
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${ctx.packageName}")),
                )
            }
            SettingRow(Icons.Rounded.Settings, "App permissions", "Open system app info") { Permissions.openAppSettings(ctx) }
            SettingRow(Icons.Rounded.Info, "App version", "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", value = "v${BuildConfig.VERSION_NAME}")
        }
        Text(
            "PayVani is not affiliated with NPCI, Google Pay, PhonePe, Paytm or any bank.\nMade with ❤ in India",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
        )
    }

    when (val d = dialog) {
        null -> Unit
        SettingsDialog.Language -> LanguageDialog(s.language, onDismiss = { dialog = null }) { code ->
            set { it.copy(language = code) }; dialog = null
            if (!g.announcer.isLanguageSupported(code)) scope.launch {
                snackbar.showSnackbar("Voice data for ${Phrases.lang(code).label} isn't installed. English will be used until you install it in TTS settings.")
            } else g.processor.speakTest()
        }
        SettingsDialog.Repeat -> ChoiceDialog("Repeat each announcement", listOf("Once", "Twice", "Three times"), s.repeatCount - 1, { dialog = null }) { i ->
            set { it.copy(repeatCount = i + 1) }; dialog = null
        }
        is SettingsDialog.Number -> NumberDialog(d, onDismiss = { dialog = null })
        is SettingsDialog.TextInput -> TextDialog(d, onDismiss = { dialog = null })
        is SettingsDialog.Time -> TimeDialog(d, onDismiss = { dialog = null })
        SettingsDialog.Reset -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Delete all history?") },
            text = { Text("All payments recorded by PayVani on this phone will be permanently deleted. Your bank and UPI app records are not affected. Your settings and theme are kept.") },
            confirmButton = { TextButton(onClick = { g.payments.clearAll(); dialog = null; TodayWidgetProvider.refresh(ctx) }) { Text("Delete", color = brand.danger) } },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val g = PayVaniApp.graph
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Announcement language") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(Phrases.languages) { l ->
                    val supported = g.announcer.isLanguageSupported(l.code)
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(l.code) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(current == l.code, { onPick(l.code) })
                        Column(Modifier.weight(1f)) {
                            Text(l.native, style = MaterialTheme.typography.titleSmall)
                            Text(
                                l.label + if (!supported) " · voice not installed" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (supported) MaterialTheme.colorScheme.onSurfaceVariant else LocalBrand.current.warning,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun ChoiceDialog(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { i, o ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(i) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == i, { onPick(i) }); Text(o)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun NumberDialog(d: SettingsDialog.Number, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(if (d.value > 0) d.value.toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d.title) },
        text = {
            OutlinedTextField(
                text, { v -> text = v.filter(Char::isDigit).take(8) },
                placeholder = { Text(d.hint) }, prefix = { Text("₹ ") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
            )
        },
        confirmButton = { TextButton(onClick = { d.onSave(text.toIntOrNull() ?: 0); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TextDialog(d: SettingsDialog.TextInput, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(d.value) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d.title) },
        text = { OutlinedTextField(text, { text = it.take(40) }, placeholder = { Text(d.hint) }, singleLine = true, shape = RoundedCornerShape(14.dp)) },
        confirmButton = { TextButton(onClick = { d.onSave(text); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(d: SettingsDialog.Time, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(d.minutes / 60, d.minutes % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d.title) },
        text = { TimePicker(state) },
        confirmButton = { TextButton(onClick = { d.onSave(state.hour * 60 + state.minute); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AppInfoCard(access: Boolean, announcing: Boolean, onClick: () -> Unit) {
    com.vortex.upipaymentannouncer.ui.components.GradientCard(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(58.dp).clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(com.vortex.upipaymentannouncer.R.drawable.ic_launcher_foreground),
                    null, Modifier.size(78.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("PayVani", color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} · all features free",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(6.dp))
                com.vortex.upipaymentannouncer.ui.components.StatusPill(
                    ok = access && announcing,
                    text = when {
                        !access -> "Setup needed"
                        !announcing -> "Muted"
                        else -> "Announcing payments"
                    },
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun QuickLinks(onPrivacy: () -> Unit, onTerms: () -> Unit, onHelp: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickLink(Icons.Rounded.Policy, "Privacy\nPolicy", androidx.compose.ui.graphics.Color(0xFF16A34A), Modifier.weight(1f), onPrivacy)
        QuickLink(Icons.Rounded.Description, "Terms &\nConditions", androidx.compose.ui.graphics.Color(0xFF2563EB), Modifier.weight(1f), onTerms)
        QuickLink(Icons.AutoMirrored.Rounded.HelpOutline, "Help &\nFAQ", androidx.compose.ui.graphics.Color(0xFFF97316), Modifier.weight(1f), onHelp)
    }
}

@Composable
private fun QuickLink(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            com.vortex.upipaymentannouncer.ui.components.IconBubble(icon, tint, 42.dp)
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun ThemePicker(selected: String, onPick: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 6.dp),
    ) {
        items(Catalog.themes, key = { it.id }) { t ->
            val isSel = t.id == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp).clickable { onPick(t.id) }) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(t.gradient))
                        .then(
                            if (isSel) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSel) androidx.compose.material3.Icon(Icons.Rounded.Check, null, tint = androidx.compose.ui.graphics.Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    t.name.substringBefore(' '), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
