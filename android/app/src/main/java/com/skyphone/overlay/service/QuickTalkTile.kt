package com.skyphone.overlay.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.skyphone.overlay.MainActivity
import com.skyphone.overlay.R
import com.skyphone.overlay.ui.active
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Always enter the visible permission flow. Never start a microphone service from background. */
class QuickTalkTile : TileService() {
    private val scope = MainScope()
    private var observer: Job? = null
    private val quickActive get() = OverlayService.status.active && OverlayService.instance?.quickTalk == true

    override fun onStartListening() {
        super.onStartListening()
        observer?.cancel()
        observer = scope.launch(Dispatchers.Main.immediate) {
            OverlayService.changes.collect {
                val active = quickActive
                qsTile?.apply {
                    state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    label = if (active) "停止共享" else getString(R.string.quick_tile_label)
                    subtitle = if (active) getString(R.string.app_name) else "启动快捷会话"
                    updateTile()
                }
            }
        }
    }

    override fun onStopListening() {
        observer?.cancel()
        observer = null
        super.onStopListening()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        if (quickActive) {
            OverlayService.instance?.stopSession("user_stop")
        } else if (isLocked) {
            unlockAndRun { if (!OverlayService.status.active) launch() }
        } else launch()
    }

    @Suppress("DEPRECATION")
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
