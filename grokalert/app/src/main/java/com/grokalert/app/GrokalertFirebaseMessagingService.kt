package com.grokalert.app

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class GrokalertFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        TokenStore.save(applicationContext, token)
        Log.i(TAG, "FCM registration token refreshed")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data.toMutableMap()
        if (data["title"].isNullOrBlank()) {
            message.notification?.title?.let { data["title"] = it }
        }
        if (data["body"].isNullOrBlank()) {
            message.notification?.body?.let { data["body"] = it }
        }
        val payload = AlertPayload.fromMap(data)
        Log.i(TAG, "Received GROKALERT push from ${payload.source}")
        AlarmLauncher.start(applicationContext, payload)
    }

    companion object {
        private const val TAG = "GROKALERT"
    }
}
