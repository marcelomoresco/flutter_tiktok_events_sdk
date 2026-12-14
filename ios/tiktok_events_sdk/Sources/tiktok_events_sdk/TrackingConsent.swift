import Flutter
import Foundation
import AppTrackingTransparency

// Once identify has run, TikTok sends hashed email and phone with each upload
// batch. Uploads may only start after the user has allowed tracking.
enum TrackingConsent {
    static var isAuthorized: Bool {
        ATTrackingManager.trackingAuthorizationStatus == .authorized
    }

    static func notGrantedError() -> FlutterError {
        let status = ATTrackingManager.trackingAuthorizationStatus
        return FlutterError(
            code: "CONSENT_NOT_GRANTED",
            message: "Cannot enable tracking: ATT authorization is not granted (status: \(status.rawValue))",
            details: [
                "status": status.rawValue,
                "description": describe(status)
            ]
        )
    }

    private static func describe(_ status: ATTrackingManager.AuthorizationStatus) -> String {
        switch status {
        case .notDetermined:
            return "ATT permission has not been requested yet"
        case .restricted:
            return "ATT permission is restricted by parental controls or device management"
        case .denied:
            return "User has denied ATT permission"
        case .authorized:
            return "ATT permission is authorized"
        @unknown default:
            return "Unknown ATT status"
        }
    }
}
