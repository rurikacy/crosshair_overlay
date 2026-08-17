import 'package:flutter/foundation.dart';

import '../models/crosshair_settings.dart';
import '../services/crosshair_controller.dart';

class SettingsController extends ChangeNotifier {
  final CrosshairController _api = CrosshairController();

  CrosshairSettings settings = const CrosshairSettings();
  bool? running;
  bool serviceActive = false;
  bool overlayPermissionGranted = false;
  Map<String, dynamic>? screenInfo;

  Future<void> init() async {
    try {
      settings = await _api.getSettings();
    } catch (_) {}
    await refreshStatus();
    // 有悬浮窗权限则预启动前台服务保活，磁贴可随时切换
    if (overlayPermissionGranted) {
      try {
        await _api.ensureService();
      } catch (_) {}
    }
    try {
      screenInfo = await _api.getScreenInfo();
    } catch (_) {}
    try {
      await _api.requestNotificationPermission();
    } catch (_) {}
    notifyListeners();
  }

  Future<void> refreshStatus() async {
    try {
      running = await _api.getRunning();
      serviceActive = await _api.isServiceActive();
      overlayPermissionGranted = await _api.checkOverlayPermission();
    } catch (_) {}
    notifyListeners();
  }

  Future<void> updateSettings(CrosshairSettings s) async {
    settings = s;
    notifyListeners();
    try {
      await _api.update(s);
    } catch (_) {}
  }

  Future<void> toggle() async {
    if (running == true) {
      await _api.stop();
      running = false;
    } else {
      await _api.start(settings);
      running = true;
    }
    notifyListeners();
  }

  Future<void> requestPermission() async {
    await _api.requestOverlayPermission();
  }
}
