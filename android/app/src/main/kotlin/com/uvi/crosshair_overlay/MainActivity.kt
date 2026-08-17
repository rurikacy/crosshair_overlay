package com.uvi.crosshair_overlay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodCall

class MainActivity : FlutterActivity() {

    companion object {
        const val CHANNEL = "com.uvi.crosshair/channel"
        private const val RC_NOTIFICATION = 4001
    }

    private var pendingNotificationResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
            .setMethodCallHandler { call, result ->
                handle(call, result)
            }
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "start" -> {
                val json = call.argument<String>("settings")
                if (json != null) CrosshairSettings.fromJson(json).save(this)
                val intent = Intent(this, CrosshairOverlayService::class.java)
                    .setAction(CrosshairOverlayService.ACTION_SHOW)
                startService(intent)
                result.success(true)
            }
            "stop" -> {
                stopService(Intent(this, CrosshairOverlayService::class.java))
                result.success(true)
            }
            "update" -> {
                val json = call.argument<String>("settings")
                if (json != null) {
                    val s = CrosshairSettings.fromJson(json)
                    s.save(this)
                    CrosshairOverlayService.instance?.applySettings(s)
                }
                result.success(true)
            }
            "getStatus" -> {
                result.success(mapOf("running" to CrosshairOverlayService.isRunning))
            }
            "getSettings" -> {
                result.success(CrosshairSettings.load(this).toJsonString())
            }
            "checkOverlayPermission" -> {
                result.success(Settings.canDrawOverlays(this))
            }
            "requestOverlayPermission" -> {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
                result.success(true)
            }
            "requestNotificationPermission" -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        result.success(true)
                    } else {
                        pendingNotificationResult = result
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), RC_NOTIFICATION)
                    }
                } else {
                    result.success(true)
                }
            }
            "getScreenInfo" -> {
                result.success(screenInfo())
            }
            else -> result.notImplemented()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == RC_NOTIFICATION) {
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
            pendingNotificationResult?.success(granted)
            pendingNotificationResult = null
        }
    }

    private fun screenInfo(): Map<String, Any> {
        val size: Rect
        val metrics = DisplayMetrics()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            size = bounds
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            size = Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
        }
        val density = resources.displayMetrics.density
        val w = size.width().toDouble()
        val h = size.height().toDouble()
        return mapOf(
            "width" to w,
            "height" to h,
            "density" to density.toDouble(),
            "aspectRatio" to (w / h),
        )
    }
}
