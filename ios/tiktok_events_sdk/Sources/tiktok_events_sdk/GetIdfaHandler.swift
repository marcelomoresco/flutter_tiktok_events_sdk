import Flutter
import Foundation
import AppTrackingTransparency
import AdSupport

struct GetIdfaHandler {
    // Without ATT permission, iOS returns an all-zero identifier.
    private static let zeroIdfa = UUID(uuid: (0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))

    static func handle(call: FlutterMethodCall, result: @escaping FlutterResult) {
        guard TrackingConsent.isAuthorized else {
            result(nil)
            return
        }

        // Read the identifier from the system, not TikTok's cached copy, which
        // can be the all-zero value captured before permission was granted.
        let idfa = ASIdentifierManager.shared().advertisingIdentifier
        result(idfa == zeroIdfa ? nil : idfa.uuidString)
    }
}
