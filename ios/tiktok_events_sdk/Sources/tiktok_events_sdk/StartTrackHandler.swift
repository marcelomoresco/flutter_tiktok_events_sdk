import Flutter
import TikTokBusinessSDK
import Foundation

struct StartTrackHandler {
    static func handle(call: FlutterMethodCall, result: @escaping FlutterResult) {
        guard TrackingConsent.isAuthorized else {
            result(TrackingConsent.notGrantedError())
            return
        }

        TikTokBusiness.setTrackingEnabled(true)
        result("TikTok SDK start track successfully!")
    }
}
