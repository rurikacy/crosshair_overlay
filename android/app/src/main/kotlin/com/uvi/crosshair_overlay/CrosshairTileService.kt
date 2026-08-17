package com.uvi.crosshair_overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * 状态栏 Quick Settings 磁贴：一键显示/隐藏悬浮准星。
 */
class CrosshairTileService : TileService() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val running = intent.getBooleanExtra(CrosshairOverlayService.EXTRA_RUNNING, false)
            updateTile(running)
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile(CrosshairOverlayService.isRunning)
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile(CrosshairOverlayService.isRunning)
        try {
            registerReceiver(receiver, IntentFilter(CrosshairOverlayService.ACTION_TILE_STATE))
        } catch (_: Exception) {
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, CrosshairOverlayService::class.java)
            .setAction(CrosshairOverlayService.ACTION_TOGGLE)
        startService(intent)
    }

    private fun updateTile(running: Boolean) {
        val tile = qsTile ?: return
        tile.label = if (running) "关闭准星" else "开启准星"
        tile.subtitle = if (running) "运行中" else "已停止"
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
