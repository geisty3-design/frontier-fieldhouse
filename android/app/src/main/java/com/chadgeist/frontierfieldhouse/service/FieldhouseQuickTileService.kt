package com.chadgeist.frontierfieldhouse.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic

/**
 * Android 18 Quick Settings Tile: Pull down the notification shade from any screen and tap
 * "Log Unit Visit" to jump straight into the 30-Second Unit Commissioner Contact Logger.
 */
class FieldhouseQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileSubtitle()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_CONTACT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                applicationContext,
                358,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTileSubtitle() {
        val tile = qsTile ?: return
        runCatching {
            val state = FieldhouseRepository(applicationContext).loadState()
            val currentCount = state.units.count { u ->
                val latest = state.contacts
                    .filter { it.unitId == u.id }
                    .maxByOrNull { it.contactDate }
                    ?.contactDate
                val days = FieldhouseDomainLogic.daysSinceContact(latest)
                days != null && days < 25L
            }
            tile.state = Tile.STATE_ACTIVE
            tile.label = "Log Unit Visit"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "$currentCount/${state.units.size} Current"
            }
            tile.updateTile()
        }
    }
}
