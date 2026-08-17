package com.uvi.crosshair_overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.os.Build

/**
 * 状态栏 Quick Settings 磁贴：一键显示/隐藏悬浮准星。
 * 点击时使用 startForegroundService 并兜底，状态通过广播同步。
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
            // Android 13+ 必须指定导出标志，否则 SecurityException
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(
                    receiver,
                    IntentFilter(CrosshairOverlayService.ACTION_TILE_STATE),
                    Context.RECEIVER_NOT_EXPORTED
                )
            } else {
                registerReceiver(receiver, IntentFilter(CrosshairOverlayService.ACTION_TILE_STATE))
            }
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
        // 乐观更新磁贴状态，等待服务广播校正
        val target = !CrosshairOverlayService.isRunning
        setTileState(target)
        val intent = Intent(this, CrosshairOverlayService::class.java)
            .setAction(CrosshairOverlayService.ACTION_TOGGLE)
        try {
            startForegroundService(intent)
        } catch (e: Exception) {
            // FGS 启动受限（后台/厂商限制）：兜底打开应用让用户处理
            val launcher = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(launcher)
            } catch (_: Exception) {
            }
        }
    }

    private fun setTileState(running: Boolean) {
        val tile = qsTile ?: return
        tile.label = if (running) "关闭准星" else "开启准星"
        tile.subtitle = if (running) "运行中" else "已停止"
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun updateTile(running: Boolean) {
        if (!Settings.canDrawOverlays(this)) {
            val tile = qsTile ?: return
            tile.label = "准星助手"
            tile.subtitle = "未授权悬浮窗"
            tile.state = Tile.STATE_UNAVAILABLE
            tile.updateTile()
            return
        }
        setTileState(running)
    }
}
