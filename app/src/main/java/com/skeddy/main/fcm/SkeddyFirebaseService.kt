package com.skeddy.main.fcm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.skeddy.main.MainActivity
import com.skeddy.main.R
import com.skeddy.main.data.local.TokenManager
import com.skeddy.main.data.remote.SkeddyApi
import com.skeddy.main.data.remote.models.FcmRegisterRequest
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SkeddyFirebaseService : FirebaseMessagingService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SkeddyFirebaseServiceEntryPoint {
        fun api(): SkeddyApi
        fun tokenManager(): TokenManager
    }

    private val entryPoint: SkeddyFirebaseServiceEntryPoint? by lazy {
        try {
            EntryPointAccessors.fromApplication(
                applicationContext,
                SkeddyFirebaseServiceEntryPoint::class.java
            )
        } catch (e: Exception) {
            Log.w(TAG, "Hilt component not available, skipping injection", e)
            null
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token received")

        val ep = entryPoint ?: return
        if (ep.tokenManager().isLoggedIn()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ep.api().registerFcm(FcmRegisterRequest(fcmToken = token))
                    Log.d(TAG, "FCM token registered on server")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to register FCM token", e)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        when (data[KEY_TYPE]) {
            TYPE_RIDE_ACCEPTED -> showRideAcceptedNotification(data)
            TYPE_SEARCH_OFFLINE -> showSearchOfflineNotification(data)
            else -> Log.w(TAG, "Unknown FCM message type: ${data[KEY_TYPE]}")
        }
    }

    private fun showRideAcceptedNotification(data: Map<String, String>) {
        val price = data[KEY_PRICE] ?: return
        val pickupTime = data[KEY_PICKUP_TIME] ?: ""
        val pickupLocation = data[KEY_PICKUP_LOCATION] ?: ""

        val title = getString(R.string.notif_ride_accepted_title, price)
        val body = getString(R.string.notif_ride_accepted_body, pickupTime, pickupLocation)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TO, NAV_EVENTS)
        }

        val rideId = data[KEY_RIDE_ID]
        val notificationId = rideId?.hashCode() ?: NOTIFICATION_ID_RIDE_DEFAULT

        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_RIDES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId, notification)
    }

    private fun showSearchOfflineNotification(data: Map<String, String>) {
        val title = getString(R.string.notif_offline_title)
        val body = getString(R.string.notif_offline_body)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TO, NAV_DASHBOARD)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID_OFFLINE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID_OFFLINE, notification)
    }

    companion object {
        private const val TAG = "SkeddyFCM"

        const val CHANNEL_RIDES = "rides"
        const val CHANNEL_ALERTS = "alerts"

        const val EXTRA_NAVIGATE_TO = "navigate_to"
        const val NAV_EVENTS = "events"
        const val NAV_DASHBOARD = "dashboard"

        private const val KEY_TYPE = "type"
        private const val KEY_PRICE = "price"
        private const val KEY_RIDE_ID = "ride_id"
        private const val KEY_PICKUP_TIME = "pickup_time"
        private const val KEY_PICKUP_LOCATION = "pickup_location"

        private const val TYPE_RIDE_ACCEPTED = "RIDE_ACCEPTED"
        private const val TYPE_SEARCH_OFFLINE = "SEARCH_OFFLINE"

        private const val NOTIFICATION_ID_RIDE_DEFAULT = 1001
        private const val NOTIFICATION_ID_OFFLINE = 1002
    }
}
