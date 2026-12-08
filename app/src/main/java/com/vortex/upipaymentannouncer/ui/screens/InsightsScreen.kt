package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.engine.UpiApps
import com.vortex.upipaymentannouncer.ui.components.BarChart
import com.vortex.upipaymentannouncer.ui.components.DonutChart
import com.vortex.upipaymentannouncer.ui.components.EmptyState
import com.vortex.upipaymentannouncer.ui.components.IconBubble
import com.vortex.upipaymentannouncer.ui.components.PvCard
import com.vortex.upipaymentannouncer.ui.components.ScreenHeader
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.Money

private val periods = listOf("7 days", "30 days", "All time")

@Composable
fun InsightsScreen() {
    val g = PayVaniApp.graph
    val brand = LocalBrand.current
    val all by g.payments.payments.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableIntStateOf(0) }

    val now = System.currentTimeMillis()
    val today = Dates.startOfDay(now)
    val from = when (period) { 0 -> today - 6 * Dates.DAY; 1 -> today - 29 * Dates.DAY; else -> 0L }
    val list = all.filter { it.timestamp >= from }
    val total = list.sumOf { it.amountPaise }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Insights", "Understand your sales at a glance")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            periods.forEachIndexed { i, p ->
                SegmentedButton(period == i, { period = i }, SegmentedButtonDefaults.itemShape(i, periods.size)) { Text(p) }
            }
        }
        if (list.isEmpty()) {
            EmptyState(Icons.Rounded.Insights, "No data yet", "Charts appear after your first few payments.")
            return@Column
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi(Icons.Rounded.Functions, "Total", Money.compact(total), Modifier.weight(1f), brand.spec.primary)
            Kpi(Icons.Rounded.Payments, "Payments", list.size.toString(), Modifier.weight(1f), brand.spec.secondary)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi(Icons.Rounded.AutoGraph, "Average", Money.format(total / list.size, false), Modifier.weight(1f), brand.spec.tertiary)
            Kpi(Icons.Rounded.EmojiEvents, "Highest", Money.format(list.maxOf { it.amountPaise }, false), Modifier.weight(1f), brand.star)
        }

        // Daily bars (last 7 days always — readable on phone)
        val days = (6 downTo 0).map { today - it * Dates.DAY }
        val dayTotals = days.map { d -> all.filter { it.timestamp in d until d + Dates.DAY }.sumOf { it.amountPaise } }
        val best = dayTotals.indices.maxByOrNull { dayTotals[it] } ?: 6
        PvCard(Modifier.padding(16.dp).fillMaxWidth()) {
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
            Text(
                "Best day: ${Dates.shortDay(days[best])} · ${Money.format(dayTotals[best], false)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            BarChart(dayTotals, days.map { Dates.shortDay(it) }, highlight = best)
        }

        // Busiest hours in 2-hour buckets 6am..midnight
        val buckets = (6 until 24 step 2).toList()
        val hourTotals = buckets.map { h -> list.filter { Dates.hourOf(it.timestamp) in h until h + 2 }.size.toLong() }
        val peak = hourTotals.indices.maxByOrNull { hourTotals[it] } ?: 0
        PvCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Text("Busiest hours", style = MaterialTheme.typography.titleMedium)
            Text(
                "Rush hour: ${hourLabel(buckets[peak])}–${hourLabel(buckets[peak] + 2)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            BarChart(hourTotals, buckets.map { hourLabel(it) }, highlight = peak)
        }

        // Share by app
        val byApp = list.groupBy { it.appPackage }.mapValues { e -> e.value.sumOf { it.amountPaise } }.toList().sortedByDescending { it.second }
        PvCard(Modifier.padding(16.dp).fillMaxWidth()) {
            Text("By payment app", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DonutChart(byApp.map { UpiApps.colorOf(it.first) to it.second.toFloat() }, Modifier.size(130.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(byApp.size.toString(), style = MaterialTheme.typography.titleLarge)
                        Text("apps", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    byApp.take(5).forEach { (pkg, amt) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(UpiApps.colorOf(pkg), CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(UpiApps.find(pkg)?.name ?: pkg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${(amt * 100 / total.coerceAtLeast(1))}%", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Top customers
        val topSenders = list.filter { !it.sender.isNullOrBlank() }.groupBy { it.sender!! }
            .map { (k, v) -> Triple(k, v.size, v.sumOf { it.amountPaise }) }.sortedByDescending { it.third }.take(5)
        if (topSenders.isNotEmpty()) PvCard(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp).fillMaxWidth()) {
            Text("Top customers", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            topSenders.forEachIndexed { i, (name, n, amt) ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Text("$n visits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(Money.format(amt, false), style = MaterialTheme.typography.titleSmall)
                }
            }
        } else Spacer(Modifier.height(24.dp))
    }
}

private fun hourLabel(h: Int): String = when {
    h % 24 == 0 -> "12a"
    h < 12 -> "${h}a"
    h == 12 -> "12p"
    else -> "${h - 12}p"
}

@Composable
private fun Kpi(icon: ImageVector, label: String, value: String, modifier: Modifier, tint: androidx.compose.ui.graphics.Color) {
    PvCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon, tint, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}
