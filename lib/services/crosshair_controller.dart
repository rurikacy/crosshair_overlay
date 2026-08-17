import 'package:flutter/services.dart';

import '../models/crosshair_settings.dart';

class CrosshairController {
  static const MethodChannel _channel = MethodChannel('com.uvi.crosshair/channel');

  Future<bool> start(CrosshairSettings settings) async {
    final ok = await _channel
        .invokeMethod<bool>('start', {'settings': settings.toJsonString()});
    return ok ?? true;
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
