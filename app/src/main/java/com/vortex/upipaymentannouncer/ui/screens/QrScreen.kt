package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalView
import com.vortex.upipaymentannouncer.ui.theme.SystemBarIcons
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.ui.components.GradientCard
import com.vortex.upipaymentannouncer.ui.components.PvTopBar
import com.vortex.upipaymentannouncer.util.QrGen
import com.vortex.upipaymentannouncer.util.Share
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun QrScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val scope = rememberCoroutineScope()
    val s = g.settings.current
    var vpa by remember { mutableStateOf(s.upiId) }
    var name by remember { mutableStateOf(s.upiName.ifBlank { s.shopName }) }
    var amount by remember { mutableStateOf("") }
    var fullscreen by remember { mutableStateOf(false) }

    val valid = QrGen.isValidVpa(vpa)
    val uri = if (valid) QrGen.upiUri(vpa, name, amount, null) else null
    val bmp = remember(uri) { uri?.let { QrGen.bitmap(it) } }

    fun persist() = g.settings.update { it.copy(upiId = vpa.trim(), upiName = name.trim()) }

    // Save what was typed even when the user just presses Back.
    DisposableEffect(Unit) { onDispose { if (QrGen.isValidVpa(vpa)) persist() } }
    // Back closes the customer-facing full-screen QR first, instead of leaving the screen.
    BackHandler(enabled = fullscreen) { fullscreen = false }
    if (fullscreen) {
        // Customer-facing mode: keep the screen awake and use dark status icons on the white background.
        val view = LocalView.current
        DisposableEffect(Unit) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
        SystemBarIcons(darkIcons = true)
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            PvTopBar("Shop QR", onBack)
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    "Create a UPI QR your customers can scan with any UPI app. Money goes straight to your UPI ID; PayVani just announces it.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(vpa, { vpa = it.trim() }, label = { Text("Your UPI ID") }, placeholder = { Text("shopname@okaxis") },
                    isError = vpa.isNotBlank() && !valid, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Name shown to customer") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(amount, { v -> amount = sanitizeAmount(v) }, label = { Text("Amount (optional)") },
                    prefix = { Text("₹ ") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Spacer(Modifier.height(18.dp))
            }
            if (bmp != null) {
                GradientCard(Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
                    Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(name.ifBlank { "Scan & Pay" }, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center)
                        if (amount.toDoubleOrNull()?.let { it > 0 } == true) Text("₹$amount", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                            Image(bmp.asImageBitmap(), "UPI QR", Modifier.padding(12.dp).fillMaxWidth(0.8f).aspectRatio(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(vpa, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                        Text("Scan with any UPI app", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { persist(); fullscreen = true }, Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Fullscreen, null); Spacer(Modifier.width(6.dp)); Text("Show to customer")
                    }
                    FilledTonalButton(onClick = {
                        persist()
                        scope.launch {
                            val f = withContext(Dispatchers.IO) {
                                File(File(ctx.cacheDir, "exports").apply { mkdirs() }, "payvani_qr.png").also { out ->
                                    out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                                }
                            }
                            Share.file(ctx, f, "image/png", "Share QR")
                        }
                    }, shape = RoundedCornerShape(16.dp)) { Icon(Icons.Rounded.IosShare, "Share") }
                }
            } else {
                Text(
                    if (vpa.isBlank()) "Enter your UPI ID to generate the QR." else "That doesn't look like a valid UPI ID (example: name@okhdfcbank).",
                    modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AnimatedVisibility(fullscreen && bmp != null) {
            Box(Modifier.fillMaxSize().background(Color.White).clickable { fullscreen = false }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text(name.ifBlank { "Scan & Pay" }, color = Color(0xFF111111), fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                    if (amount.toDoubleOrNull()?.let { it > 0 } == true) Text("Pay ₹$amount", color = Color(0xFF111111), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(20.dp))
                    bmp?.let { Image(it.asImageBitmap(), "UPI QR", Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))) }
                    Spacer(Modifier.height(16.dp))
                    Text(vpa, color = Color(0xFF444444), fontSize = 18.sp)
                    Text("Google Pay · PhonePe · Paytm · BHIM · any UPI app", color = Color(0xFF777777), fontSize = 13.sp)
                }
                IconButton(onClick = { fullscreen = false }, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color(0xFF111111), modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

/** Digits with at most one '.', max 2 decimals and ₹99,99,999 — what UPI apps accept for `am`. */
private fun sanitizeAmount(v: String): String {
    val clean = v.filter { it.isDigit() || it == '.' }
    val dot = clean.indexOf('.')
    val whole = (if (dot < 0) clean else clean.substring(0, dot)).take(7)
    return if (dot < 0) whole else whole + "." + clean.substring(dot + 1).replace(".", "").take(2)
}
