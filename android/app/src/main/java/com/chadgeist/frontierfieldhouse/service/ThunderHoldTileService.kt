package com.chadgeist.frontierfieldhouse.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.widget.FieldhouseWidgetProvider

/**
 * Pixel Quick Settings Shade Tile: Tap "30m Thunder Hold" immediately when thunder rumbles
 * to start or reset the GTSS 30-minute shelter countdown without unlocking into a menu.
 */
class ThunderHoldTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        runCatching {
            val repo = FieldhouseRepository(applicationContext)
            val current = repo.loadState()
            val nowMs = System.currentTimeMillis()
            val updated = current.copy(
                fieldSafety = current.fieldSafety.copy(
                    lastThunderEpochMs = nowMs
                )
            )
            repo.saveState(updated)
            com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
                .startThunderHoldNotification(applicationContext, nowMs)
            FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        runCatching {
            val state = FieldhouseRepository(applicationContext).loadState()
            val activeHold = FieldhouseV340Logic.formatActiveThunderHoldLine(
                state.fieldSafety.lastThunderEpochMs
            )
            if (activeHold != null) {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "30m Thunder Hold"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = activeHold.removePrefix("⚡ ")
                }
            } else {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "30m Thunder Hold"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Tap on Thunder"
                }
            }
            tile.updateTile()
        }
    }
}
