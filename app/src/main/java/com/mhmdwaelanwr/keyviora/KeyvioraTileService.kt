package com.mhmdwaelanwr.keyviora

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** A system-provided recovery switch; it never enables Accessibility on the user's behalf. */
class KeyvioraTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { toggle() } else toggle()
    }

    private fun toggle() {
        val service = TouchAccessibilityService.instance
        if (service == null) {
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            } else {
                launchLegacy(intent)
            }
        } else if (!service.isTakingScreenshot()) {
            service.setBubbleVisible(!service.isBubbleVisible())
        }
        updateTile()
    }

    // The Intent overload is required before Android 14; never invoke it on newer versions.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launchLegacy(intent: Intent) = startActivityAndCollapse(intent)

    private fun updateTile() {
        val tile = qsTile ?: return
        val service = TouchAccessibilityService.instance
        tile.label = "KEYVIORA"
        tile.state = if (service?.isBubbleVisible() == true || (service?.isTakingScreenshot() == true && service.isBubbleEnabled())) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when {
                service == null -> "Set up"
                service.isTakingScreenshot() -> "Capturing"
                service.isBubbleVisible() -> "On"
                else -> "Off"
            }
        }
        tile.updateTile()
    }
}
