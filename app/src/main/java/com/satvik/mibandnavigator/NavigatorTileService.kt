package com.satvik.mibandnavigator

import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class NavigatorPauseTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        val paused = !prefs.getBoolean(PREF_NAV_PAUSED, false)
        prefs.edit().putBoolean(PREF_NAV_PAUSED, paused).apply()
        sendBroadcast(Intent(ACTION_PAUSE_CHANGED).setPackage(packageName))
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val prefs = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        val paused = prefs.getBoolean(PREF_NAV_PAUSED, false)
        tile.state = if (paused) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = "Wrist Nav"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (paused) "Paused" else "Active"
        }
        tile.updateTile()
    }

    companion object {
        const val PREF_NAV_PAUSED = "nav_paused"
        const val ACTION_PAUSE_CHANGED = "WRIST_NAV_PAUSE_CHANGED"
    }
}

@RequiresApi(Build.VERSION_CODES.N)
class KeepAwakeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        val awake = !prefs.getBoolean("keep_display_awake_5s", false)
        prefs.edit().putBoolean("keep_display_awake_5s", awake).apply()
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val prefs = getSharedPreferences("NavSettings", Context.MODE_PRIVATE)
        val awake = prefs.getBoolean("keep_display_awake_5s", false)
        tile.state = if (awake) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Watch Awake"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (awake) "On (6s)" else "Off"
        }
        tile.updateTile()
    }
}
