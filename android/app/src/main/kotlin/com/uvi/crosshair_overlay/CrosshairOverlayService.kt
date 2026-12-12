package com.uvi.crosshair_overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager

/**
 * 悬浮准星前台服务：负责 WindowManager 悬浮窗的创建/移除，
 * 常驻通知 + 状态栏磁贴均可控制显隐。
 */
class CrosshairOverlayService : Service() {

    companion object {
        const val CHANNEL_ID = "crosshair_overlay"
        const val CHANNEL_NAME = "悬浮准星"
        const val NOTIFICATION_ID = 1001

        const val ACTION_TOGGLE = "com.uvi.crosshair_overlay.action.TOGGLE"
        const val ACTION_SHOW = "com.uvi.crosshair_overlay.action.SHOW"
        const val ACTION_IDLE = "com.uvi.crosshair_overlay.action.IDLE"
        const val ACTION_STOP = "com.uvi.crosshair_overlay.action.STOP"

        /** 磁贴状态广播（extra: [EXTRA_RUNNING]） */
        const val ACTION_TILE_STATE = "com.uvi.crosshair_overlay.action.TILE_STATE"
        const val EXTRA_RUNNING = "running"

        /** 悬浮窗当前是否显示（服务可能存活但悬浮窗被隐藏） */
        @Volatile
        var isRunning: Boolean = false
            private set

        /** 服务是否存活（保活模式，磁贴切换无需重新启动 FGS） */
        @Volatile
        var serviceActive: Boolean = false
            private set

        /** 当前存活的服务实例，供 MainActivity 直接推送设置 */
        @Volatile
        var instance: CrosshairOverlayService? = null
            private set
    }

    private lateinit var windowManager: WindowManager
    private var crosshairView: CrosshairView? = null

    private val running
        get() = crosshairView != null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceActive = true
        when (intent?.action) {
            ACTION_TOGGLE -> {
                startForegroundInternal()
                if (running) hideOverlay() else showOverlay()
            }
            ACTION_SHOW -> {
                startForegroundInternal()
                showOverlay()
            }
            ACTION_IDLE -> {
                // 应用打开时预启动保活，不显示准星
                startForegroundInternal()
            }
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                // 直接从应用启动
                startForegroundInternal()
                showOverlay()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundInternal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val notif = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif, 0)
            }
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        refreshNotification()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, CrosshairOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("准星助手")
            .setContentText(if (running) "准星已开启" else "准星已隐藏")
            .setSmallIcon(R.drawable.ic_crosshair)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(0, if (running) "隐藏准星" else "显示准星", togglePendingIntent())
            .addAction(0, "退出", stopIntent)
            .build()
    }

    private fun togglePendingIntent(): PendingIntent =
        PendingIntent.getService(
            this, 2,
            Intent(this, CrosshairOverlayService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun refreshNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            manager.notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {
            // 通知权限被拒绝时忽略
        }
    }

    private fun showOverlay() {
        if (running) return
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings()
            return
        }
        val view = CrosshairView(this).apply { settings = CrosshairSettings.load(this@CrosshairOverlayService) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        // 系统栏和刘海可能不对称，避免按扣除它们后的可用区域居中。
        if (Build.VERSION.SDK_INT >= 30) {
            params.setFitInsetsTypes(0)
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= 28) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try {
            windowManager.addView(view, params)
            crosshairView = view
            isRunning = true
        } catch (e: Exception) {
            isRunning = false
            return
        }
        broadcastState()
        refreshNotification()
    }

    private fun hideOverlay() {
        crosshairView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        crosshairView = null
        isRunning = false
        broadcastState()
        refreshNotification()
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun broadcastState() {
        sendBroadcast(
            Intent(ACTION_TILE_STATE)
                .setPackage(packageName)
                .putExtra(EXTRA_RUNNING, isRunning)
        )
    }

    /** 供 MainActivity 更新悬浮窗外观 */
    fun applySettings(s: CrosshairSettings) {
        crosshairView?.settings = s
    }

    override fun onDestroy() {
        serviceActive = false
        instance = null
        hideOverlay()
        super.onDestroy()
    }
}
