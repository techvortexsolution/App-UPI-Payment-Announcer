package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.vortex.upipaymentannouncer.ui.components.PvTopBar

private val faqs = listOf(
    "Why was a payment not announced?" to
        "1) Check Settings → Notification access is On. 2) Make sure the UPI app's own notifications are enabled — PayVani can only announce what the UPI app shows. " +
        "3) Turn off battery optimisation and allow Auto-start (Settings → Permissions & reliability). 4) Check the app is switched on in Settings → Payment apps. " +
        "5) Quiet hours or a minimum amount may have saved it silently. Open Health check to test everything in one go.",
    "Announcements stop after some time" to
        "Phones from Xiaomi, Realme, Oppo, Vivo and Samsung close background apps to save battery. Allow Auto-start, set battery to Unrestricted and lock PayVani in the Recent apps screen. Opening PayVani once also reconnects the listener.",
    "Voice is too low or too fast" to
        "Turn on Settings → Boost volume while announcing, use Repeat announcement for noisy shops, and lower Speaking speed. A different voice from the Store can also be clearer.",
    "My language speaks in English" to
        "Your phone doesn't have that voice installed yet. Settings → Text-to-speech engine → install voice data for your language (Google Speech Services works offline once downloaded).",
    "Does PayVani read my OTPs or chats?" to
        "No. PayVani ignores every notification that is not a 'money received' alert from an allowed UPI app. It has no internet permission, so nothing can ever leave your phone.",
    "Can a customer fool PayVani with a fake screen?" to
        "PayVani only reacts to notifications on YOUR phone, from real UPI apps — not to screens on the customer's phone. Still, always verify large amounts in your UPI or bank app.",
    "Will I hear the same payment twice?" to
        "No. If a UPI app updates its notification, or two notifications arrive for the same amount within 45 seconds, PayVani announces it once.",
    "How do I change the theme, chime or voice?" to
        "Open the Store tab (or Settings → Appearance). Every theme, chime, voice and announcement style is free — tap one to apply it. Use the play button to preview chimes and voices.",
    "Is PayVani really free? Any AutoPay?" to
        "Yes, all features are free and there is no subscription or UPI AutoPay mandate. PayVani never asks for your UPI PIN or bank details.",
    "How do I export my sales?" to
        "History → share icon, or Settings → Export all payments. You get a CSV file that opens in Excel or Google Sheets.",
)

@Composable
fun HelpScreen(onBack: () -> Unit, onOpenHealth: () -> Unit) {
    var open by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PvTopBar("Help & FAQ", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), modifier = Modifier.navigationBarsPadding()) {
            item {
                Button(onClick = onOpenHealth, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.HealthAndSafety, null); Spacer(Modifier.width(8.dp)); Text("Run Health check")
                }
                Spacer(Modifier.height(12.dp))
            }
            itemsIndexed(faqs) { i, (q, a) ->
                val expanded = open == i
                val rot by animateFloatAsState(if (expanded) 180f else 0f, label = "rot")
                Surface(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).clickable { open = if (expanded) -1 else i },
                    shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rot), tint = MaterialTheme.colorScheme.primary)
                        }
                        AnimatedVisibility(expanded) {
                            Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
