import 'package:plugin_platform_interface/plugin_platform_interface.dart';

import 'releep_aoj_connect_method_channel.dart';

abstract class ReleepAojConnectPlatform extends PlatformInterface {
  /// Constructs a ReleepAojConnectPlatform.
  ReleepAojConnectPlatform() : super(token: _token);

  static final Object _token = Object();

  static ReleepAojConnectPlatform _instance = MethodChannelReleepAojConnect();

  /// The default instance of [ReleepAojConnectPlatform] to use.
  ///
  /// Defaults to [MethodChannelReleepAojConnect].
  static ReleepAojConnectPlatform get instance => _instance;

  /// Platform-specific implementations should set this with their own
  /// platform-specific class that extends [ReleepAojConnectPlatform] when
  /// they register themselves.
  static set instance(ReleepAojConnectPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<String?> getPlatformVersion() {
    throw UnimplementedError('platformVersion() has not been implemented.');
  }
}
