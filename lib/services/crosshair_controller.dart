import 'package:flutter/services.dart';

import '../models/crosshair_settings.dart';

class CrosshairController {
  static const MethodChannel _channel = MethodChannel('com.uvi.crosshair/channel');

  Future<bool> start(CrosshairSettings settings) async {
    final ok = await _channel
        .invokeMethod<bool>('start', {'settings': settings.toJsonString()});
    return ok ?? true;
  }

  /// 应用打开时预启动前台服务保活（不显示准星），保证磁贴可随时切换
  Future<void> ensureService() async {
    await _channel.invokeMethod<void>('ensureService');
  }

  Future<void> stop() async {
    await _channel.invokeMethod<void>('stop');
  }

  Future<void> update(CrosshairSettings settings) async {
    await _channel.invokeMethod<void>('update', {'settings': settings.toJsonString()});
  }

  Future<bool> getRunning() async {
    final m = await _channel.invokeMethod<Map<Object?, Object?>>('getStatus');
    return (m?['running'] as bool?) ?? false;
  }

  Future<bool> isServiceActive() async {
    final m = await _channel.invokeMethod<Map<Object?, Object?>>('getStatus');
    return (m?['serviceActive'] as bool?) ?? false;
  }

  Future<CrosshairSettings> getSettings() async {
    final json = await _channel.invokeMethod<String>('getSettings');
    return CrosshairSettings.fromJsonString(json ?? '');
  }

  Future<bool> checkOverlayPermission() async {
    return await _channel.invokeMethod<bool>('checkOverlayPermission') ?? false;
  }

  Future<void> requestOverlayPermission() async {
    await _channel.invokeMethod<void>('requestOverlayPermission');
  }

  Future<bool> requestNotificationPermission() async {
    return await _channel.invokeMethod<bool>('requestNotificationPermission') ?? true;
  }

  Future<Map<String, dynamic>?> getScreenInfo() async {
    final m = await _channel.invokeMethod<Map<Object?, Object?>>('getScreenInfo');
    if (m == null) return null;
    return m.map((k, v) => MapEntry(k.toString(), v));
  }
}
