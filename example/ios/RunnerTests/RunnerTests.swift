import Flutter
import UIKit
import TikTokBusinessSDK
import XCTest

@testable import tiktok_events_sdk

// This demonstrates a simple unit test of the Swift portion of this plugin's implementation.
//
// See https://developer.apple.com/documentation/xctest for more information about using XCTest.

class RunnerTests: XCTestCase {

  func testGetPlatformVersion() {
    let plugin = TiktokEventsSdkPlugin()

    let call = FlutterMethodCall(methodName: "getPlatformVersion", arguments: [])

    let resultExpectation = expectation(description: "result block must be called.")
    plugin.handle(call) { result in
      XCTAssertEqual(result as! String, "iOS " + UIDevice.current.systemVersion)
      resultExpectation.fulfill()
    }
    waitForExpectations(timeout: 1)
  }

}
class ATTSuppressionValidationTests: XCTestCase {

  private func validate(_ options: [String: Any]) -> InitializeHandler.ATTValidationError? {
    return InitializeHandler.validateATTSuppressionConsent(
      options: options, isDebugMode: false, logLevel: TikTokLogLevelInfo)
  }

  func testAllowsSuppressionWithoutConsentDetails() {
    XCTAssertNil(validate(["displayAtt": false]))
  }

  func testAllowsSuppressionWithEmptyConsentDetails() {
    XCTAssertNil(validate([
      "displayAtt": false, "externalConsentTimestamp": "", "externalConsentStatus": "",
    ]))
  }

  func testAllowsValidConsentDetails() {
    XCTAssertNil(validate([
      "displayAtt": false,
      "externalConsentTimestamp": "2026-12-17T08:00:00Z",
      "externalConsentStatus": "granted",
    ]))
  }

  func testRejectsStatusWithoutTimestamp() {
    XCTAssertNotNil(validate(["displayAtt": false, "externalConsentStatus": "denied"]))
  }

  func testRejectsTimestampWithoutStatus() {
    XCTAssertNotNil(validate([
      "displayAtt": false, "externalConsentTimestamp": "2026-12-17T08:00:00Z",
    ]))
  }

  func testRejectsUnknownStatus() {
    XCTAssertNotNil(validate([
      "displayAtt": false,
      "externalConsentTimestamp": "2026-12-17T08:00:00Z",
      "externalConsentStatus": "maybe",
    ]))
  }

  func testRejectsTimestampThatIsNotIso8601() {
    XCTAssertNotNil(validate([
      "displayAtt": false,
      "externalConsentTimestamp": "17 Dec 2026",
      "externalConsentStatus": "granted",
    ]))
  }
}
