package com.skeddy.main.data.repository

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.FcmRegisterRequest
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FcmRepository @Inject constructor(
    private val api: SkeddyApi,
) {

    // Retrieves the current FCM token from Firebase and registers it on the server.
    // Errors are logged but not propagated — callers should not fail due to FCM issues.
    suspend fun registerCurrentToken() {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            api.registerFcm(FcmRegisterRequest(fcmToken = token))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register FCM token", e)
        }
    }

    companion object {
        private const val TAG = "FcmRepository"
    }
}
