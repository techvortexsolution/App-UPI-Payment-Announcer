package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.AppSettings
import com.vortex.upipaymentannouncer.data.Catalog
import com.vortex.upipaymentannouncer.data.ItemType
import com.vortex.upipaymentannouncer.engine.Phrases
import com.vortex.upipaymentannouncer.ui.components.GradientCard
import com.vortex.upipaymentannouncer.ui.components.ScreenHeader
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import kotlinx.coroutines.launch

private data class StoreItem(
    val type: ItemType, val id: String, val name: String, val subtitle: String,
    val preview: List<Color>? = null,
)

private fun itemsFor(type: ItemType): List<StoreItem> = when (type) {
    ItemType.THEME -> Catalog.themes.map { StoreItem(type, it.id, it.name, if (it.forceDark) "Dark theme" else "Light & dark", it.gradient) }
    ItemType.CHIME -> Catalog.chimes.map { StoreItem(type, it.id, it.name, it.description) }
    ItemType.VOICE -> Catalog.voices.map { StoreItem(type, it.id, it.name, it.description) }
    ItemType.STYLE -> Catalog.styles.map { StoreItem(type, it.id, it.name, "“${it.example}”") }
}

private fun AppSettings.active(type: ItemType) = when (type) {
    ItemType.THEME -> themeId
    ItemType.CHIME -> chimeId
    ItemType.VOICE -> voiceId
    ItemType.STYLE -> styleId
}

@Composable
fun StoreScreen(initialTab: Int = 0) {
    val g = PayVaniApp.graph
    val settings by g.settings.state.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val type = ItemType.entries[tab]

    fun apply(item: StoreItem) {
        g.settings.update {
            when (item.type) {
                ItemType.THEME -> it.copy(themeId = item.id)
                ItemType.CHIME -> it.copy(chimeId = item.id)
                ItemType.VOICE -> it.copy(voiceId = item.id)
                ItemType.STYLE -> it.copy(styleId = item.id)
            }
        }
        scope.launch { snackbar.showSnackbar("${item.name} applied") }
    }

    fun preview(item: StoreItem) {
        val s = g.settings.current
        val lang = Phrases.lang(s.language)
        when (item.type) {
            ItemType.CHIME -> g.announcer.previewChime(item.id)
            ItemType.VOICE -> g.announcer.say(
                Phrases.payment(lang, 15000, "Rahul", "PhonePe", s.styleId, true, "", false), s.language, withChime = false, voiceId = item.id,
            )
            ItemType.STYLE -> g.announcer.say(
                Phrases.payment(lang, 25000, "Rahul", "PhonePe", item.id, true, s.shopName, false), s.language, withChime = false,
            )
            ItemType.THEME -> Unit
        }
    }

    fun onItem(item: StoreItem) = apply(item)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                ScreenHeader("Store", "Make PayVani truly yours")
                FreeBanner()
                PrimaryTabRow(
                    selectedTabIndex = tab,
                    containerColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    ItemType.entries.forEachIndexed { i, t ->
                        Tab(tab == i, { tab = i }, text = {
                            // One line, never "Theme / s": labels must fit even with large system font sizes.
                            Text(
                                t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.wrapContentWidth(unbounded = true),
                                fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium,
                            )
                        })
                    }
                }
            }
        }
        if (type == ItemType.THEME) {
            items(itemsFor(type), key = { it.id }) { item ->
                ThemeTile(item, settings.active(type) == item.id) { onItem(item) }
            }
        } else {
            items(itemsFor(type), key = { it.id }, span = { GridItemSpan(2) }) { item ->
                ListTile(
                    item, settings.active(type) == item.id,
                    icon = when (type) { ItemType.CHIME -> Icons.Rounded.MusicNote; ItemType.VOICE -> Icons.Rounded.RecordVoiceOver; else -> Icons.Rounded.TextFields },
                    onPreview = { preview(item) },
                ) { onItem(item) }
            }
        }
    }
}

@Composable
private fun FreeBanner() {
    GradientCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Everything is free", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${Catalog.themes.size} themes · ${Catalog.chimes.size} chimes · ${Catalog.voices.size} voices · ${Catalog.styles.size} styles. Tap any item to apply it.",
                    color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Palette, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun ApplyTag(active: Boolean) {
    val brand = LocalBrand.current
    if (active) Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, null, tint = brand.success, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp)); Text("Applied", color = brand.success, style = MaterialTheme.typography.labelLarge)
    } else Text("Tap to apply", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun ThemeTile(item: StoreItem, active: Boolean, onClick: () -> Unit) {
    val brand = LocalBrand.current
    Surface(
        Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)
            .then(if (active) Modifier.border(2.dp, brand.spec.primary, RoundedCornerShape(22.dp)) else Modifier),
        shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(item.preview!!)),
            ) {
                // mini mock of the home card
                Column(Modifier.padding(12.dp)) {
                    Box(Modifier.size(42.dp, 8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
                    Spacer(Modifier.height(10.dp))
                    Text("₹12,450", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Box(Modifier.size(60.dp, 6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(item.name, style = MaterialTheme.typography.titleSmall)
            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            ApplyTag(active)
        }
    }
}

@Composable
private fun ListTile(item: StoreItem, active: Boolean, icon: ImageVector, onPreview: () -> Unit, onClick: () -> Unit) {
    val brand = LocalBrand.current
    Surface(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)
            .then(if (active) Modifier.border(2.dp, brand.spec.primary, RoundedCornerShape(20.dp)) else Modifier),
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(brand.gradient), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall)
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                ApplyTag(active)
            }
            if (item.id != "none") FilledTonalIconButton(onClick = onPreview) {
                Icon(if (item.type == ItemType.CHIME) Icons.Rounded.PlayArrow else Icons.Rounded.GraphicEq, "Preview")
            }
        }
    }
}
