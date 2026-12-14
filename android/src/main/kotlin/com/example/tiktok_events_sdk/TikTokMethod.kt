package com.example.tiktok_events_sdk

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.tiktok.TikTokBusinessSdk
import com.tiktok.TikTokBusinessSdk.TTConfig
import com.tiktok.appevents.TTPurchaseInfo
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.security.MessageDigest
import java.util.regex.Pattern
import org.json.JSONObject

object TikTokMethodName {
    const val INITIALIZE: String = "initialize"
    const val IDENTIFY: String = "identify"
    const val SEND_EVENT: String = "sendEvent"
    const val SEND_CUSTOM_EVENT: String = "sendCustomEvent"
    const val LOGOUT: String = "logout"
    const val START_TRACK: String = "startTrack"
    const val IS_ALREADY_INITIALIZED: String = "isAlreadyInitialized"
    const val SET_TRACKING_ENABLED: String = "setTrackingEnabled"
    const val IS_TRACKING_ENABLED: String = "isTrackingEnabled"
    const val FLUSH: String = "flush"
    const val UPDATE_ACCESS_TOKEN: String = "updateAccessToken"
    const val FETCH_DEFERRED_DEEP_LINK: String = "fetchDeferredDeepLink"
    const val GET_TEST_EVENT_CODE: String = "getTestEventCode"
    const val TRACK_GOOGLE_PLAY_PURCHASE: String = "trackGooglePlayPurchase"
}

sealed class TikTokMethod(
    val type: String,
) {
    abstract fun call(
        context: Context,
        call: MethodCall,
        result: MethodChannel.Result,
        exception: Exception?,
    )

    fun MethodChannel.Result.emitError(
        errorMessage: String,
        exception: Exception? = null,
        showDetails: Boolean = false,
    ) {
        // Show detailed error messages in debug mode, generic messages in production
        val isDebugMode =
            try {
                val clazz = Class.forName("com.example.tiktok_events_sdk.BuildConfig")
                clazz.getField("DEBUG").getBoolean(null)
            } catch (e: Exception) {
                false
            }

        val finalErrorMessage =
            if (isDebugMode && showDetails && exception != null) {
                "$errorMessage: ${exception.message}"
            } else {
                errorMessage
            }

        // Only include stack traces in debug builds to prevent information disclosure
        val stackTrace =
            if (isDebugMode && showDetails) {
                Thread.currentThread().stackTrace.map { element -> element.toString() }
            } else {
                null
            }

        this.error(tikTokErrorTag, finalErrorMessage, stackTrace)
    }

    private val tikTokErrorTag: String = "TikTok Error"

    object Initialize : TikTokMethod(type = TikTokMethodName.INITIALIZE) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val appId = call.argument<String>("appId")
                val tiktokAppId = call.argument<String>("tiktokId")
                val isDebugMode = call.argument<Boolean>("isDebugMode") ?: false
                val logLevelString: String? = call.argument<String?>("logLevel")
                val logLevel =
                    if (logLevelString != null) {
                        TikTokUtils.mapLogLevel(logLevelString)
                    } else {
                        TikTokBusinessSdk.LogLevel.INFO
                    }

                val options = call.argument<Map<String, Any>>("options") ?: emptyMap()

                // Validate required parameters
                if (appId.isNullOrEmpty() || tiktokAppId.isNullOrEmpty()) {
                    result.emitError(
                        "Parameters 'appId' or 'tiktokId' were not provided or are invalid.",
                    )
                    return
                }

                val appSecret = options["appSecret"] as? String

                var ttConfig =
                    if (!appSecret.isNullOrEmpty()) {
                        TTConfig(context, appSecret)
                    } else {
                        TTConfig(context)
                    }
                        .setAppId(appId)
                        .setTTAppId(tiktokAppId)
                        .setLogLevel(logLevel)

                ttConfig = TikTokUtils.configureAndroidOptions(options, ttConfig)

                if (isDebugMode) {
                    ttConfig.openDebugMode()
                }

                TikTokBusinessSdk.initializeSdk(ttConfig)
                setIsInitialized(true)
                result.success("TikTok SDK initialized!")
            } catch (e: Exception) {
                // Show detailed error in debug mode, generic error in production
                result.emitError("An error occurred during TikTok SDK initialization.", e, true)
            }
        }
    }

    object Identify : TikTokMethod(type = TikTokMethodName.IDENTIFY) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val externalId = call.argument<String>("externalId")
                val externalUserName = call.argument<String>("externalUserName")
                val phoneNumber = call.argument<String>("phoneNumber")
                val email = call.argument<String>("email")

                TikTokBusinessSdk.identify(externalId, externalUserName, phoneNumber, email)

                result.success("User identified successfully!")
            } catch (e: Exception) {
                // Show detailed error in debug mode, generic error in production
                result.emitError("An error occurred during user identification.", e, true)
            }
        }
    }

    object SendEvent : TikTokMethod(type = TikTokMethodName.SEND_EVENT) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val eventTypeName = call.argument<String>("event_type_name") ?: "none"
                val parameters = call.argument<Map<String, Any>>("parameters") ?: emptyMap()
                val eventId = call.argument<String>("event_id")
                val eventName = call.argument<String>("event_name")

                // Validate required parameters
                if (eventName.isNullOrEmpty()) {
                    result.emitError("Parameter 'event_name' was not provided or is invalid.")
                    return
                }

                // Validate event name format
                if (!eventName.matches(Regex("^[a-zA-Z0-9_]+$"))) {
                    result.emitError(
                        "Event name contains invalid characters. Use only letters, numbers, and underscore.",
                    )
                    return
                }

                val event =
                    when (eventTypeName) {
                        "None" -> TikTokUtils.createBaseEvent(eventName, eventId, parameters)
                        "AddToCart" -> TikTokUtils.createAddToCartEvent(eventId, parameters)
                        "AddToWishlist" -> TikTokUtils.createAddToWishlistEvent(eventId, parameters)
                        "Checkout" -> TikTokUtils.createCheckoutEvent(eventId, parameters)
                        "Purchase" -> TikTokUtils.createPurchaseEvent(eventId, parameters)
                        "ViewContent" -> TikTokUtils.createViewContentEvent(eventId, parameters)
                        else -> TikTokUtils.createBaseEvent(eventTypeName, eventId, parameters)
                    }

                TikTokBusinessSdk.trackTTEvent(event)
                result.success("Event '$eventName' sent successfully!")
            } catch (e: Exception) {
                // Show detailed error in debug mode, generic error in production
                result.emitError("An error occurred while sending the event.", e, true)
            }
        }
    }

    object Logout : TikTokMethod(type = TikTokMethodName.LOGOUT) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                TikTokBusinessSdk.logout()
                result.success("TikTok SDK logout!")
            } catch (e: Exception) {
                // Show detailed error in debug mode, generic error in production
                result.emitError("An error occurred during logout.", e, true)
            }
        }
    }

    object StartTrack : TikTokMethod(type = TikTokMethodName.START_TRACK) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                // Require explicit consent parameter to comply with privacy regulations (GDPR/CCPA)
                val hasConsent = call.argument<Boolean>("hasConsent") ?: false

                if (!hasConsent) {
                    // Do not start tracking without explicit consent
                    result.emitError(
                        "Cannot start tracking: User consent is required but not provided. " +
                            "Please call startTrack with 'hasConsent: true' only after obtaining explicit user opt-in.",
                    )
                    return
                }

                TikTokBusinessSdk.startTrack()
                result.success("TikTok Start Tracking!")
            } catch (e: Exception) {
                // Show detailed error in debug mode, generic error in production
                result.emitError("An error occurred while starting tracking.", e, true)
            }
        }
    }

    object IsAlreadyInitialized : TikTokMethod(type = TikTokMethodName.IS_ALREADY_INITIALIZED) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                result.success(isInitialized)
            } catch (e: Exception) {
                result.emitError("Failed to check initialization status.", e, true)
            }
        }
    }

    object SetTrackingEnabled : TikTokMethod(type = TikTokMethodName.SET_TRACKING_ENABLED) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val enabled = call.argument<Boolean>("enabled")
                if (enabled == null) {
                    result.emitError("Parameter 'enabled' was not provided.")
                    return
                }
                TikTokBusinessSdk.setSdkGlobalSwitch(enabled)
                result.success("TikTok tracking enabled set to $enabled")
            } catch (e: Exception) {
                result.emitError("An error occurred while toggling tracking.", e, true)
            }
        }
    }

    object IsTrackingEnabled : TikTokMethod(type = TikTokMethodName.IS_TRACKING_ENABLED) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                result.success(TikTokBusinessSdk.getSdkGlobalSwitch())
            } catch (e: Exception) {
                result.emitError("Failed to read tracking enabled state.", e, true)
            }
        }
    }

    object Flush : TikTokMethod(type = TikTokMethodName.FLUSH) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                TikTokBusinessSdk.flush()
                result.success("TikTok flush triggered")
            } catch (e: Exception) {
                result.emitError("An error occurred while flushing events.", e, true)
            }
        }
    }

    object UpdateAccessToken : TikTokMethod(type = TikTokMethodName.UPDATE_ACCESS_TOKEN) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val accessToken = call.argument<String>("accessToken")
                if (accessToken.isNullOrEmpty()) {
                    result.emitError("Parameter 'accessToken' was not provided or is empty.")
                    return
                }
                TikTokBusinessSdk.updateAccessToken(accessToken)
                result.success("TikTok access token updated")
            } catch (e: Exception) {
                result.emitError("An error occurred while updating the access token.", e, true)
            }
        }
    }

    object FetchDeferredDeepLink : TikTokMethod(type = TikTokMethodName.FETCH_DEFERRED_DEEP_LINK) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                TikTokBusinessSdk.fetchDeferredDeeplinkWithCompletion { deepLinkUrl, errorData ->
                    // The SDK answers on a network thread; Flutter results must go out on the main thread.
                    Handler(Looper.getMainLooper()).post {
                        if (errorData != null) {
                            result.error("FETCH_DEFERRED_DEEP_LINK_FAILED", errorData.msg, errorData.code)
                        } else {
                            result.success(deepLinkUrl)
                        }
                    }
                }
            } catch (e: Exception) {
                result.emitError("An error occurred while fetching the deferred deep link.", e, true)
            }
        }
    }

    object GetTestEventCode : TikTokMethod(type = TikTokMethodName.GET_TEST_EVENT_CODE) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                result.success(TikTokBusinessSdk.getTestEventCode())
            } catch (e: Exception) {
                result.emitError("Failed to read the test event code.", e, true)
            }
        }
    }

    object TrackGooglePlayPurchase : TikTokMethod(type = TikTokMethodName.TRACK_GOOGLE_PLAY_PURCHASE) {
        override fun call(
            context: Context,
            call: MethodCall,
            result: MethodChannel.Result,
            exception: Exception?,
        ) {
            try {
                val purchaseJson = call.argument<String>("purchaseJson")
                val skuDetailsJson = call.argument<String>("skuDetailsJson")
                if (purchaseJson.isNullOrEmpty() || skuDetailsJson.isNullOrEmpty()) {
                    result.emitError("Parameters 'purchaseJson' and 'skuDetailsJson' are required.")
                    return
                }
                val purchaseInfo =
                    TTPurchaseInfo(
                        JSONObject(purchaseJson),
                        JSONObject(skuDetailsJson),
                        call.argument<String>("eventId"),
                    )
                TikTokBusinessSdk.trackGooglePlayPurchase(purchaseInfo)
                result.success("Google Play purchase tracked")
            } catch (e: Exception) {
                result.emitError("An error occurred while tracking the Google Play purchase.", e, true)
            }
        }
    }

    companion object {
        @Volatile
        private var isInitialized: Boolean = false

        fun setIsInitialized(value: Boolean) {
            isInitialized = value
        }

        fun getCall(type: String): TikTokMethod? =
            listOf(
                Initialize,
                Identify,
                SendEvent,
                Logout,
                StartTrack,
                IsAlreadyInitialized,
                SetTrackingEnabled,
                IsTrackingEnabled,
                Flush,
                UpdateAccessToken,
                FetchDeferredDeepLink,
                GetTestEventCode,
                TrackGooglePlayPurchase,
            ).firstOrNull { it.type == type }
    }
}
