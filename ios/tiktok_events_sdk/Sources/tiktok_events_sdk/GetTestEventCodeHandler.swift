import Flutter
import TikTokBusinessSDK
import Foundation

struct GetTestEventCodeHandler {
    static func handle(call: FlutterMethodCall, result: @escaping FlutterResult) {
        result(TikTokBusiness.getTestEventCode())
    }
}
