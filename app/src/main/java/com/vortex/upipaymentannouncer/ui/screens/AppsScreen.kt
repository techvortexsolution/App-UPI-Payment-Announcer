package com.vortex.upipaymentannouncer.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vortex.upipaymentannouncer.PayVaniApp
import com.vortex.upipaymentannouncer.engine.UpiApps
import com.vortex.upipaymentannouncer.ui.components.AppBadge
import com.vortex.upipaymentannouncer.ui.components.PvTopBar
import com.vortex.upipaymentannouncer.ui.theme.LocalBrand

@Composable
fun AppsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val g = PayVaniApp.graph
    val s by g.settings.state.collectAsStateWithLifecycle()
    val installed = remember {
        UpiApps.all.filter { runCatching { ctx.packageManager.getPackageInfo(it.pkg, 0) }.isSuccess }.map { it.pkg }.toSet()
    }
    val sorted = remember(installed) { UpiApps.all.sortedByDescending { it.pkg in installed } }

    Column(Modifier.fillMaxSize()) {
        PvTopBar("Payment apps", onBack)
        Text(
            "PayVani only looks at notifications from the apps switched on below. Everything else is ignored. " +
                "PayVani is not affiliated with any of these apps.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), modifier = Modifier.navigationBarsPadding()) {
            items(sorted, key = { it.pkg }) { app ->
                val enabled = app.pkg !in s.disabledApps
                Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppBadge(app.pkg, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (app.pkg in installed) "Installed" else "Not installed on this phone",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (app.pkg in installed) LocalBrand.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(enabled, { on ->
                            g.settings.update { st -> st.copy(disabledApps = if (on) st.disabledApps - app.pkg else st.disabledApps + app.pkg) }
                        })
                    }
                }
            }
        }
    }
}
