package com.vortex.upipaymentannouncer.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.vortex.upipaymentannouncer.PayVaniApp

/** Quick Settings tile to mute / unmute payment announcements without opening the app. */
class AnnounceTileService : TileService() {
    override fun onStartListening() = render()

    override fun onClick() {
        PayVaniApp.graph.settings.update { it.copy(announceEnabled = !it.announceEnabled) }
        render()
        TodayWidgetProvider.refresh(this)
        SoundboxService.refresh(this)
    }

    private fun render() {
        val tile = qsTile ?: return
        val on = PayVaniApp.graph.settings.current.announceEnabled
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = if (on) "Announcing" else "Muted" // API 29+ only
        tile.updateTile()
    }
}
