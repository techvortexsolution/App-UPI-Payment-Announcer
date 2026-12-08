package com.vortex.upipaymentannouncer.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/** Brand-specific "auto-start / background" screens that keep listeners alive on aggressive OEM ROMs. */
object OemHelper {
    val brand: String get() = Build.MANUFACTURER.lowercase()

    val brandLabel: String get() = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }

    val tips: String
        get() = when {
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") ->
                "Security app → Autostart → enable PayVani. Battery saver → PayVani → No restrictions. Lock PayVani in Recents."
            brand.contains("oppo") || brand.contains("realme") || brand.contains("oneplus") ->
                "Settings → Apps → PayVani → Battery → Allow background activity + Allow auto launch. Lock PayVani in Recents."
            brand.contains("vivo") || brand.contains("iqoo") ->
                "i Manager → App manager → Autostart → PayVani on. Battery → Background power consumption → Allow."
            brand.contains("samsung") ->
                "Settings → Battery → Background usage limits → Never sleeping apps → add PayVani."
            brand.contains("huawei") || brand.contains("honor") ->
                "Settings → Battery → App launch → PayVani → Manage manually, enable all three toggles."
            else -> "Allow PayVani to run in background and disable battery optimisation for it."
        }

    private val autostartComponents = listOf(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
        ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
        ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
        ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
    )

    /** Tries OEM autostart screens (no NEW_TASK, debounced — see [Permissions.start]), falling back to app details. */
    fun openAutostart(ctx: Context) {
        for (c in autostartComponents) {
            if (Permissions.start(ctx, Intent().setComponent(c), null)) return
        }
        Permissions.openAppSettings(ctx)
    }
}
