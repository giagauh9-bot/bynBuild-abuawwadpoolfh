import 'package:flutter/services.dart';

class Bridge {
  static const _ch = MethodChannel('pool_hack/overlay');
  static Future<bool> requestCapture() async =>
      await _ch.invokeMethod<bool>('requestCapture') ?? false;
  static Future<void> start() => _ch.invokeMethod('start');
  static Future<void> stop() => _ch.invokeMethod('stop');
  static Future<bool> launchGame(String pkg) async =>
      await _ch.invokeMethod<bool>('launchGame', {'pkg': pkg}) ?? false;
  static Future<bool> isAccessibilityEnabled() async =>
      await _ch.invokeMethod<bool>('isAccessibilityEnabled') ?? false;
  static Future<void> openAccessibility() => _ch.invokeMethod('openAccessibility');
}