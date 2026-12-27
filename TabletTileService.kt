package com.tabletscale.app.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.tabletscale.app.core.DisplayController
import com.tabletscale.app.core.DisplayMetricsHelper
import com.tabletscale.app.data.PreferenceHelper

class TabletTileService : TileService() {

    private lateinit var controller: DisplayController
    private lateinit var prefs: PreferenceHelper

    override fun onCreate() {
        super.onCreate()
        controller = DisplayController(this)
        prefs = PreferenceHelper(this)
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val backend = controller.detectBackend()
        if (backend.name == "NONE") {
            Toast.makeText(this, "Aktifkan Shizuku / Root / ADB di aplikasi TabletScale", Toast.LENGTH_LONG).show()
            return
        }

        if (prefs.isTabletModeActive()) {
            val res = controller.resetToDefault()
            if (res.success) {
                prefs.activeProfileId = "phone"
            }
        } else {
            val info = DisplayMetricsHelper.getCurrentScreenInfo(this)
            val width = if (prefs.originalWidthPx > 0) prefs.originalWidthPx else info.widthPx
            val height = if (prefs.originalHeightPx > 0) prefs.originalHeightPx else info.heightPx
            val targetSw = prefs.lastSmallestWidthDp
            val targetDpi = DisplayMetricsHelper.calculateTargetDpi(width, height, targetSw)
            val res = controller.applyTabletScale(targetDpi)
            if (res.success) {
                prefs.activeProfileId = "custom"
            }
        }
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        if (prefs.isTabletModeActive()) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = "Mode Tablet"
            tile.subtitle = "${prefs.lastSmallestWidthDp} dp"
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "Mode HP"
            tile.subtitle = "Ketuk untuk Tablet"
        }
        tile.updateTile()
    }
}
