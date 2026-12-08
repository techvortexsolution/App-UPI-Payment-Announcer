package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler

val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Home", Icons.Rounded.Home),
    Tab("History", Icons.Rounded.ReceiptLong),
    Tab("Insights", Icons.Rounded.Insights),
    Tab("Store", Icons.Rounded.Storefront),
    Tab("Settings", Icons.Rounded.Settings),
)

@Composable
fun MainScreen(
    onOpenLegal: (String) -> Unit,
    onOpenQr: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var storeTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    BackHandler(enabled = tab != 0) { tab = 0 }

    CompositionLocalProvider(LocalSnackbar provides snackbar) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(t.icon, t.label) },
                            label = { Text(t.label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(bottom = padding.calculateBottomPadding())) {
                AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tabs") { t ->
                    when (t) {
                        0 -> HomeScreen(
                            onOpenHistory = { tab = 1 },
                            onOpenStore = { storeTab = 0; tab = 3 },
                            onOpenQr = onOpenQr,
                            onOpenHealth = onOpenHealth,
                        )
                        1 -> HistoryScreen()
                        2 -> InsightsScreen()
                        3 -> StoreScreen(initialTab = storeTab)
                        else -> SettingsScreen(
                            onOpenLegal = onOpenLegal,
                            onOpenHealth = onOpenHealth,
                            onOpenApps = onOpenApps,
                            onOpenQr = onOpenQr,
                            onOpenStore = { storeTab = it; tab = 3 },
                            onOpenHelp = onOpenHelp,
                        )
                    }
                }
            }
        }
    }
}

