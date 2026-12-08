package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortex.upipaymentannouncer.R
import com.vortex.upipaymentannouncer.ui.components.PulseRings
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.ui.theme.SystemBarIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(returning: Boolean = false, onFinished: () -> Unit) {
    val brand = LocalBrand.current
    SystemBarIcons(darkIcons = false)
    val logo = remember { Animatable(0.4f) }
    val text = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
        // Returning users get a short splash (~0.6 s); first launch shows the full brand moment (~1.4 s).
        delay(if (returning) 100 else 250)
        text.animateTo(1f, tween(if (returning) 300 else 500, easing = FastOutSlowInEasing))
        delay(if (returning) 200 else 700)
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF140B24), Color(0xFF221035), Color(0xFF140B24)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                PulseRings(brand.spec.gradient.last().copy(alpha = 0.9f), Modifier.size(260.dp))
                Box(
                    Modifier
                        .scale(logo.value)
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFF9A1F), Color(0xFFF2386B), Color(0xFF6A2FD6)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(150.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "PayVani", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.alpha(text.value),
            )
            Text(
                "Har payment ki awaaz", color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp,
                modifier = Modifier.alpha(text.value).padding(top = 4.dp),
            )
        }
        Text(
            "100% offline · Made in India",
            color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp).alpha(text.value),
        )
    }
}
