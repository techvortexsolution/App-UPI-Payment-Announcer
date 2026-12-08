package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.Payment
import com.vortex.upipaymentannouncer.ui.components.EmptyState
import com.vortex.upipaymentannouncer.ui.components.PaymentRow
import com.vortex.upipaymentannouncer.ui.components.ScreenHeader
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.Money
import com.vortex.upipaymentannouncer.util.Share
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val filters = listOf("All", "Today", "Week", "Month", "Starred")

@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val payments by g.payments.payments.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<Payment?>(null) }

    val now = System.currentTimeMillis()
    val shown = payments.filter { p ->
        when (filter) {
            "Today" -> p.timestamp >= Dates.startOfDay(now)
            "Week" -> p.timestamp >= Dates.startOfWeek(now)
            "Month" -> p.timestamp >= Dates.startOfMonth(now)
            "Starred" -> p.favorite
            else -> true
        } && (query.isBlank() || listOf(p.sender.orEmpty(), p.appName, p.note, Money.format(p.amountPaise))
            .any { it.contains(query.trim(), ignoreCase = true) })
    }
    val groups = shown.groupBy { Dates.startOfDay(it.timestamp) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("History", "${shown.size} payments · ${Money.format(shown.sumOf { it.amountPaise }, false)}") {
            IconButton(onClick = {
                if (shown.isEmpty()) scope.launch { snackbar.showSnackbar("Nothing to export yet") }
                else scope.launch {
                    val f = withContext(Dispatchers.IO) { g.payments.exportCsv(shown) }
                    Share.file(ctx, f, "text/csv", "Export payments")
                }
            }) { Icon(Icons.Rounded.IosShare, "Export CSV") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryTile("Today", payments.filter { it.timestamp >= Dates.startOfDay(now) }, Modifier.weight(1f))
            SummaryTile("This week", payments.filter { it.timestamp >= Dates.startOfWeek(now) }, Modifier.weight(1f))
            SummaryTile("This month", payments.filter { it.timestamp >= Dates.startOfMonth(now) }, Modifier.weight(1f))
        }
        OutlinedTextField(
            query, { query = it },
            placeholder = { Text("Search name, app, amount, note") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { f -> FilterChip(filter == f, { filter = f }, label = { Text(f) }) }
        }
        if (shown.isEmpty()) {
            EmptyState(Icons.Rounded.ReceiptLong, "No payments here", if (query.isBlank()) "Received payments will be listed by day." else "Try a different search.")
        } else LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp)) {
            groups.forEach { (day, list) ->
                item(key = "h$day") {
                    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Dates.dayLabel(day), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text("${list.size} · ${Money.format(list.sumOf { it.amountPaise }, false)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                item(key = "c$day") {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(Modifier.padding(4.dp)) { list.forEach { p -> PaymentRow(p, onClick = { selected = p }) } }
                    }
                }
            }
        }
    }
    selected?.let { PaymentSheet(it) { selected = null } }
}

@Composable
private fun SummaryTile(label: String, list: List<Payment>, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Money.compact(list.sumOf { it.amountPaise }), style = MaterialTheme.typography.titleLarge)
            Text("${list.size} payments", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
