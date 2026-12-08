package com.vortex.upipaymentannouncer.service

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Lightweight heartbeat used by Home, Health Check, widget and tile. */
object Health {
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    fun setConnected(ctx: Context, value: Boolean) {
        _connected.value = value
        prefs(ctx).edit().putLong(if (value) "lastConnected" else "lastDisconnected", System.currentTimeMillis()).apply()
    }

    fun markEvent(ctx: Context) = prefs(ctx).edit().putLong("lastEvent", System.currentTimeMillis()).apply()

    fun lastConnected(ctx: Context) = prefs(ctx).getLong("lastConnected", 0)
    fun lastEvent(ctx: Context) = prefs(ctx).getLong("lastEvent", 0)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("payvani_health", Context.MODE_PRIVATE)
}
