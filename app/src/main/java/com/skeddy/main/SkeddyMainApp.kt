package com.skeddy.main

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.skeddy.main.fcm.SkeddyFirebaseService
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SkeddyMainApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val ridesChannel = NotificationChannel(
            SkeddyFirebaseService.CHANNEL_RIDES,
            getString(R.string.notif_channel_rides),
            NotificationManager.IMPORTANCE_HIGH
        )

        val alertsChannel = NotificationChannel(
            SkeddyFirebaseService.CHANNEL_ALERTS,
            getString(R.string.notif_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            setSound(alarmSound, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500)
        }

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannels(listOf(ridesChannel, alertsChannel))
    }
}
