package com.example.budstile

import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlin.concurrent.thread

class BudsTileService : TileService() {

    private val prefs by lazy { getSharedPreferences("buds", MODE_PRIVATE) }

    override fun onStartListening() = render(null)

    override fun onStopListening() {}

    override fun onClick() {
        val modes = BudsController.Mode.values()
        val next = modes[(prefs.getInt("mode", 0) + 1) % modes.size]
        thread {
            val error = BudsController.setMode(applicationContext, next)
            if (error == null) prefs.edit().putInt("mode", next.ordinal).apply()
            Handler(Looper.getMainLooper()).post { render(error) }
        }
    }

    private fun render(error: String?) {
        val tile = qsTile ?: return
        val mode = BudsController.Mode.values()[prefs.getInt("mode", 0)]
        tile.label = "Шумоподавление"
        tile.subtitle = error ?: mode.label
        tile.state = if (mode == BudsController.Mode.OFF) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.updateTile()
    }
}
