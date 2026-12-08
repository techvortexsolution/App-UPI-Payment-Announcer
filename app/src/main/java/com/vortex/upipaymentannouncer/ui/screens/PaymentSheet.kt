package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.data.Payment
import com.vortex.upipaymentannouncer.ui.components.AppBadge
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand
import com.vortex.upipaymentannouncer.util.Dates
import com.vortex.upipaymentannouncer.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentSheet(payment: Payment, onDismiss: () -> Unit) {
    val g = PayVaniApp.graph
    var note by remember(payment.id) { mutableStateOf(payment.note) }
    var fav by remember(payment.id) { mutableStateOf(payment.favorite) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun saveAndClose() {
        if (note != payment.note || fav != payment.favorite) g.payments.update(payment.copy(note = note.trim(), favorite = fav))
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = ::saveAndClose, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppBadge(payment.appPackage, 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(payment.sender ?: "UPI payment", style = MaterialTheme.typography.titleLarge)
                    Text("${payment.appName} · ${Dates.full(payment.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("+" + Money.format(payment.amountPaise), style = MaterialTheme.typography.displaySmall, color = LocalBrand.current.success)
            Text(if (payment.announced) "Announced" else "Recorded silently (muted, quiet hours or below minimum)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                note, { note = it.take(120) },
                label = { Text("Note (e.g. table 4, udhaar cleared)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
            )
            if (payment.rawText.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("Notification: ${payment.rawText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = { g.processor.replay(payment) }, Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Replay, null); Spacer(Modifier.width(6.dp)); Text("Replay")
                }
                OutlinedButton(onClick = { fav = !fav }, Modifier.weight(1f)) {
                    Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = LocalBrand.current.star)
                    Spacer(Modifier.width(6.dp)); Text(if (fav) "Starred" else "Star")
                }
                OutlinedButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = LocalBrand.current.danger)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this entry?") },
        text = { Text("This only removes it from PayVani's history. Your bank / UPI app records are not affected.") },
        confirmButton = { TextButton(onClick = { g.payments.delete(payment.id); confirmDelete = false; onDismiss() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}
