package com.critetiontech.ctvitalio.utils

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The device token the login APIs (SendLoginOtp, VerifyOTP) require: the FCM token, else the
 * last cached one, else ANDROID_ID. The server rejects an empty value, so this never returns blank.
 * A fresh FCM token is cached for next time.
 */
suspend fun resolveDeviceToken(context: Context): String {
    val prefs = PrefsManager(context)
    val fcmToken = withTimeoutOrNull(5_000) {
        suspendCancellableCoroutine<String?> { cont ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) Log.w("DeviceToken", "FCM token fetch failed", task.exception)
                if (cont.isActive) cont.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }
    if (!fcmToken.isNullOrBlank()) prefs.saveDeviceToken(fcmToken)
    return fcmToken?.takeIf { it.isNotBlank() }
        ?: prefs.getDeviceToken()?.takeIf { it.isNotBlank() }
        ?: Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)?.takeIf { it.isNotBlank() }
        ?: "unknown"
}
