package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortex.upipaymentannouncer.ui.components.PulseRings
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import kotlinx.coroutines.launch

private data class Page(val icon: ImageVector, val chip: String, val title: String, val body: String, val colors: List<Color>)

private val pages = listOf(
    Page(Icons.Rounded.RecordVoiceOver, "Soundbox in your phone", "Hear every payment, instantly",
        "PayVani speaks each UPI payment out loud — amount and sender — so you never have to check your phone at the counter.",
        listOf(Color(0xFFFF9A1F), Color(0xFFF2386B))),
    Page(Icons.Rounded.Apps, "18 apps · 12 languages", "Works with all your UPI apps",
        "Google Pay, PhonePe, Paytm, BHIM, BharatPe, CRED, Navi and more. Announcements in Hindi, Marathi, Tamil, Telugu, Bengali and 7 more languages.",
        listOf(Color(0xFF6A2FD6), Color(0xFF2563EB))),
    Page(Icons.Rounded.Shield, "No internet · No AutoPay", "Private by design",
        "Everything stays on your phone. PayVani has no internet permission, never reads OTPs or chats, and will never auto-debit you.",
        listOf(Color(0xFF059669), Color(0xFF0EA5E9))),
    Page(Icons.Rounded.Palette, "10 themes · 8 chimes · All free", "Make it yours",
        "Pick a colour theme, a chime before each announcement, a voice style and how announcements sound — everything in the Store is free.",
        listOf(Color(0xFFDB2777), Color(0xFFF59E0B))),
)

/** Onboarding with deliberately no skip button: the user moves forward with "Next" only. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val state = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = state.currentPage == pages.lastIndex
    val current = pages[state.currentPage]
    val accent by animateColorAsState(current.colors.first(), label = "accent")
    // System Back steps to the previous page instead of closing the app mid-onboarding.
    BackHandler(enabled = state.currentPage > 0) { scope.launch { state.animateScrollToPage(state.currentPage - 1) } }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("PayVani", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = accent)
            Spacer(Modifier.weight(1f))
            Text("${state.currentPage + 1}/${pages.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalPager(state, Modifier.weight(1f)) { i -> PageContent(pages[i]) }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    val w by animateDpAsState(if (i == state.currentPage) 26.dp else 8.dp, label = "dot")
                    Box(
                        Modifier.height(8.dp).width(w).clip(CircleShape)
                            .background(if (i == state.currentPage) accent else MaterialTheme.colorScheme.outline),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { if (last) onDone() else scope.launch { state.animateScrollToPage(state.currentPage + 1) } },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(18.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp, vertical = 14.dp),
            ) {
                Text(if (last) "Get started" else "Next", fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PageContent(p: Page) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            PulseRings(p.colors.last(), Modifier.size(280.dp))
            Box(
                Modifier.size(150.dp).clip(RoundedCornerShape(48.dp)).background(Brush.linearGradient(p.colors)),
                contentAlignment = Alignment.Center,
            ) { Icon(p.icon, null, tint = Color.White, modifier = Modifier.size(72.dp)) }
        }
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.clip(CircleShape).background(p.colors.first().copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 6.dp),
        ) { Text(p.chip, color = p.colors.first(), style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(16.dp))
        Text(p.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Text(
            p.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp,
        )
        Spacer(Modifier.height(24.dp))
    }
}
