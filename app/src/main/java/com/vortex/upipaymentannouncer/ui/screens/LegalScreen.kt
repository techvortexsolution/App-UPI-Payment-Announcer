package com.vortex.upipaymentannouncer.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AColor
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.vortex.upipaymentannouncer.util.Permissions
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.vortex.upipaymentannouncer.BuildConfig
import com.vortex.upipaymentannouncer.ui.components.PvTopBar
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand

/**
 * Renders assets/legal/<doc>.html inside a WebView and themes it to match the active app theme by
 * substituting {{TOKENS}} in the HTML with the current colour scheme. JavaScript stays disabled.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LegalScreen(doc: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val brand = LocalBrand.current
    val cs = MaterialTheme.colorScheme
    val file = if (doc == "privacy") "privacy.html" else "terms.html"
    val title = if (doc == "privacy") "Privacy Policy" else "Terms & Conditions"

    val html = remember(doc, brand, cs) {
        val raw = ctx.assets.open("legal/$file").bufferedReader().use { it.readText() }
        mapOf(
            "BG" to cs.background, "SURFACE" to cs.surface, "TEXT" to cs.onBackground, "MUTED" to cs.onSurfaceVariant,
            "PRIMARY" to cs.primary, "PRIMARY_SOFT" to cs.primaryContainer, "OUTLINE" to cs.outlineVariant,
            "G1" to brand.spec.gradient.first(), "G2" to brand.spec.gradient.last(),
        ).entries.fold(raw) { acc, (k, v) -> acc.replace("{{$k}}", v.hex()) }
            .replace("{{APP_NAME}}", "PayVani")
            .replace("{{VERSION}}", BuildConfig.VERSION_NAME)
            .replace("{{SCHEME}}", if (brand.dark) "dark" else "light")
    }

    Column(Modifier.fillMaxSize().background(cs.background)) {
        PvTopBar(title, onBack)
        AndroidView(
            factory = { c ->
                WebView(c).apply {
                    setBackgroundColor(AColor.TRANSPARENT)
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    isVerticalScrollBarEnabled = false
                    // Never navigate inside the WebView: mailto:/tel:/https links open in the matching app.
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            Permissions.start(ctx, Intent(Intent.ACTION_VIEW, request.url), null)
                            return true
                        }
                    }
                }
            },
            update = { web ->
                // Reload only when the themed HTML actually changed (theme switch), not on every recomposition.
                if (web.tag != html) {
                    web.tag = html
                    web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                }
            },
            onRelease = { it.destroy() },
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        )
    }
}

private fun Color.hex(): String = "#%06X".format(toArgb() and 0xFFFFFF)
