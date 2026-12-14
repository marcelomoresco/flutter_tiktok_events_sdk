import Flutter
import TikTokBusinessSDK
import Foundation

struct FetchDeferredDeepLinkHandler {
    static func handle(call: FlutterMethodCall, result: @escaping FlutterResult) {
        TikTokBusiness.fetchDeferredDeeplink { url, error in
            // The SDK answers on a network thread; Flutter results must go out on the main thread.
            DispatchQueue.main.async {
                if let error = error as NSError? {
                    result(FlutterError(
                        code: "FETCH_DEFERRED_DEEP_LINK_FAILED",
                        message: error.localizedDescription,
                        details: error.code
                    ))
                } else {
                    result(url?.absoluteString)
                }
            }
        }
    }
}
