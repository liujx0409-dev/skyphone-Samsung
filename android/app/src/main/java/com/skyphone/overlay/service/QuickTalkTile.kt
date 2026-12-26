package com.skyphone.overlay.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import com.skyphone.overlay.MainActivity

/** Always enter the visible permission flow. Never start a microphone service from background. */
class QuickTalkTile : TileService() {
    @Suppress("DEPRECATION")
    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { launch() } else launch()
    }

    private fun launch() {
        val entry = Intent(this, MainActivity::class.java)
            .setAction(Intent.ACTION_ASSIST)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 42, entry, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(entry)
        }
    }
}
