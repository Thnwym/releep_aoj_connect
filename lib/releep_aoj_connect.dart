import 'dart:async';
import 'package:flutter/services.dart';
import 'package:flutter/foundation.dart';

export 'aoj20a_test_screen.dart';

class ReleepAojConnect {
  static const MethodChannel _channel = MethodChannel('releep_aoj_connect');
  static const EventChannel _eventChannel =
      EventChannel('releep_aoj_connect_events');

  static Stream<String>? _eventStream;

  /// Returns a stream of real-time temperature data, errors, and scan results from the AOJ-20A
  static Stream<String> get eventStream {
    _eventStream ??= _eventChannel
        .receiveBroadcastStream()
        .map((dynamic event) => event.toString());
    return _eventStream!;
  }

  /// Connect to the specified MAC address
  static Future<bool> connect(String macAddress) async {
    try {
      final bool result =
          await _channel.invokeMethod('connect', {'mac': macAddress});
      return result;
    } catch (e) {
      debugPrint("AOJ20A Connect error: $e");
      return false;
    }
  }

  /// Start scanning for devices
  static Future<bool> startScan() async {
    try {
      final bool result = await _channel.invokeMethod('startScan');
      return result;
    } catch (e) {
      debugPrint("AOJ20A startScan error: $e");
      return false;
    }
  }

  /// Stop scanning for devices
  static Future<bool> stopScan() async {
    try {
      final bool result = await _channel.invokeMethod('stopScan');
      return result;
    } catch (e) {
      debugPrint("AOJ20A stopScan error: $e");
      return false;
    }
  }

  /// Disconnect the device
  static Future<bool> disconnect() async {
    try {
      final bool result = await _channel.invokeMethod('disconnect');
      return result;
    } catch (e) {
      return false;
    }
  }

  /// Request the file list from the device
  static Future<bool> getFileList() async {
    try {
      final bool result = await _channel.invokeMethod('getFileList');
      return result;
    } catch (e) {
      return false;
    }
  }

  /// Request the device info (including battery) from the device
  static Future<bool> getInfo() async {
    try {
      final bool result = await _channel.invokeMethod('getInfo');
      return result;
    } catch (e) {
      return false;
    }
  }
}
