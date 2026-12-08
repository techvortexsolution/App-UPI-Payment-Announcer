package com.vortex.upipaymentannouncer.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.view.View
import android.view.Window
import com.vortex.upipaymentannouncer.util.findActivity
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vortex.upipaymentannouncer.data.Catalog
import com.vortex.upipaymentannouncer.data.ThemeSpec

@Immutable
data class Brand(val spec: ThemeSpec, val dark: Boolean) {
    val gradient: Brush get() = Brush.linearGradient(spec.gradient)
    val horizontal: Brush get() = Brush.horizontalGradient(spec.gradient)
    val success = Color(0xFF16A34A)
    val warning = Color(0xFFF59E0B)
    val danger = Color(0xFFDC2626)
    val star = Color(0xFFF5B301)
}

val LocalBrand = staticCompositionLocalOf { Brand(Catalog.themes.first(), false) }

private val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.ExtraBold),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
        bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp),
    )
}

@Composable
fun PayVaniTheme(themeId: String, darkMode: Int, content: @Composable () -> Unit) {
    val spec = Catalog.theme(themeId)
    val dark = spec.forceDark || when (darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val primary by animateColorAsState(if (dark) lerp(spec.primary, Color.White, 0.18f) else spec.primary, tween(400), label = "p")
    val secondary by animateColorAsState(spec.secondary, tween(400), label = "s")
    val tertiary by animateColorAsState(spec.tertiary, tween(400), label = "t")

    val scheme = if (dark) darkColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(primary, Color(0xFF0E0E16), 0.72f),
        onPrimaryContainer = lerp(primary, Color.White, 0.75f),
        secondaryContainer = lerp(primary, Color(0xFF0E0E16), 0.65f),
        onSecondaryContainer = lerp(primary, Color.White, 0.8f),
        secondary = secondary,
        tertiary = tertiary,
        background = Color(0xFF0E0E16),
        onBackground = Color(0xFFEDEDF5),
        surface = Color(0xFF17171F),
        onSurface = Color(0xFFEDEDF5),
        surfaceVariant = Color(0xFF23232E),
        onSurfaceVariant = Color(0xFFA9A9BC),
        surfaceContainer = Color(0xFF1C1C26),
        surfaceContainerHigh = Color(0xFF262632),
        surfaceContainerLow = Color(0xFF15151D),
        outline = Color(0xFF3A3A48),
        outlineVariant = Color(0xFF2C2C38),
    ) else lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(primary, Color.White, 0.86f),
        onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
        secondaryContainer = lerp(primary, Color.White, 0.82f),
        onSecondaryContainer = lerp(primary, Color.Black, 0.5f),
        secondary = secondary,
        tertiary = tertiary,
        background = Color(0xFFF6F6FA),
        onBackground = Color(0xFF15151F),
        surface = Color.White,
        onSurface = Color(0xFF15151F),
        surfaceVariant = Color(0xFFEFEFF5),
        onSurfaceVariant = Color(0xFF62627A),
        surfaceContainer = Color(0xFFF1F1F7),
        surfaceContainerHigh = Color(0xFFEAEAF2),
        surfaceContainerLow = Color(0xFFFAFAFD),
        outline = Color(0xFFD5D5E0),
        outlineVariant = Color(0xFFE6E6EE),
    )

    // Status/navigation bar icons must follow the *app* theme, not the system one (e.g. Midnight is always dark
    // even on a light-mode phone; without this the clock/battery icons become invisible).
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect { view.context.findActivity()?.window?.let { setBarIcons(it, view, darkIcons = !dark) } }
    }

    CompositionLocalProvider(LocalBrand provides Brand(spec, dark)) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}

private fun setBarIcons(window: Window, view: View, darkIcons: Boolean) {
    WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = darkIcons
        isAppearanceLightNavigationBars = darkIcons
    }
}

/**
 * Temporarily forces light ([darkIcons] = false) or dark system-bar icons while this composable is shown —
 * for screens that ignore the theme background (dark splash, white full-screen QR). Restores the theme's
 * setting when it leaves.
 */
@Composable
fun SystemBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    val themeDark = LocalBrand.current.dark
    DisposableEffect(darkIcons, themeDark) {
        val window = view.context.findActivity()?.window
        window?.let { setBarIcons(it, view, darkIcons) }
        onDispose { window?.let { setBarIcons(it, view, !themeDark) } }
    }
}
