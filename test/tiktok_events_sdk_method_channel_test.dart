import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:tiktok_events_sdk/src/bridge/tiktok_events_sdk_method_channel.dart';
import 'package:tiktok_events_sdk/src/exceptions/tiktok_exception.dart';
import 'package:tiktok_events_sdk/tiktok_events_sdk.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  const MethodChannel channel = MethodChannel('tiktok_events_sdk');

  setUp(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (MethodCall methodCall) async {
          return Future.value();
        });
  });

  tearDown(() {
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  group('TikTokAndroidOptions', () {
    test('appSecret is null by default', () {
      const options = TikTokAndroidOptions();
      expect(options.appSecret, isNull);
    });

    test('appSecret is included in toMap when provided', () {
      const options = TikTokAndroidOptions(appSecret: 'test_secret');
      final map = options.toMap();
      expect(map['appSecret'], 'test_secret');
    });

    test('appSecret is null in toMap when not provided', () {
      const options = TikTokAndroidOptions();
      final map = options.toMap();
      expect(map['appSecret'], isNull);
    });

    test('copyWith preserves appSecret', () {
      const options = TikTokAndroidOptions(appSecret: 'test_secret');
      final copied = options.copyWith(disableAutoStart: true);
      expect(copied.appSecret, 'test_secret');
      expect(copied.disableAutoStart, isTrue);
    });

    test('equality includes appSecret', () {
      const a = TikTokAndroidOptions(appSecret: 'secret1');
      const b = TikTokAndroidOptions(appSecret: 'secret1');
      const c = TikTokAndroidOptions(appSecret: 'secret2');
      expect(a, equals(b));
      expect(a, isNot(equals(c)));
    });
  });

  group('native query results', () {
    final platform = MethodChannelTiktokEventsSdk();

    void reply(Object? Function() answer) {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(channel, (_) async => answer());
    }

    test('fetchDeferredDeepLink parses the native URL', () async {
      reply(() => 'myapp://product/42');
      expect(
        await platform.fetchDeferredDeepLink(),
        Uri.parse('myapp://product/42'),
      );
    });

    test('fetchDeferredDeepLink returns null without a link', () async {
      reply(() => null);
      expect(await platform.fetchDeferredDeepLink(), isNull);
    });

    test('fetchDeferredDeepLink throws TikTokException on errors', () async {
      reply(() => throw PlatformException(code: 'FETCH_FAILED'));
      await expectLater(
        platform.fetchDeferredDeepLink(),
        throwsA(isA<TikTokException>()),
      );
    });

    test('getTestEventCode maps an empty code to null', () async {
      reply(() => '');
      expect(await platform.getTestEventCode(), isNull);
      reply(() => 'TEST123');
      expect(await platform.getTestEventCode(), 'TEST123');
    });
  });
}
