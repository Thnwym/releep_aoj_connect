import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'releep_aoj_connect_platform_interface.dart';

/// An implementation of [ReleepAojConnectPlatform] that uses method channels.
class MethodChannelReleepAojConnect extends ReleepAojConnectPlatform {
  /// The method channel used to interact with the native platform.
  @visibleForTesting
  final methodChannel = const MethodChannel('releep_aoj_connect');

  @override
  Future<String?> getPlatformVersion() async {
    final version =
        await methodChannel.invokeMethod<String>('getPlatformVersion');
    return version;
  }
}
