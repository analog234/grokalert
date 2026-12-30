package com.grokalert.app

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

object AlarmLauncher {
    const val ACTION_START = "com.grokalert.app.action.START_ALARM"
    const val ACTION_STOP = "com.grokalert.app.action.STOP_ALARM"

    fun start(context: Context, payload: AlertPayload) {
        AlertHistory.add(context, payload)
        val appContext = context.applicationContext
        val serviceIntent = Intent(appContext, AlarmService::class.java).apply {
            action = ACTION_START
            putExtra(AlertPayload.EXTRA_TITLE, payload.title)
            putExtra(AlertPayload.EXTRA_BODY, payload.body)
            putExtra(AlertPayload.EXTRA_SOURCE, payload.source)
            putExtra(AlertPayload.EXTRA_TIMESTAMP, payload.timestamp)
        }
        ContextCompat.startForegroundService(appContext, serviceIntent)

        val activityIntent = Intent(appContext, AlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION,
            )
            putExtra(AlertPayload.EXTRA_TITLE, payload.title)
            putExtra(AlertPayload.EXTRA_BODY, payload.body)
            putExtra(AlertPayload.EXTRA_SOURCE, payload.source)
            putExtra(AlertPayload.EXTRA_TIMESTAMP, payload.timestamp)
        }
        try {
            appContext.startActivity(activityIntent)
        } catch (_: Exception) {
            // Full-screen intent notification from AlarmService is the fallback path.
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        val stopIntent = Intent(appContext, AlarmService::class.java).apply {
            action = ACTION_STOP
        }
        try {
            appContext.startService(stopIntent)
        } catch (_: Exception) {
            appContext.stopService(Intent(appContext, AlarmService::class.java))
        }
    }

    fun payloadFromIntent(intent: Intent?): AlertPayload {
        val extras = intent?.extras
        val data = mutableMapOf<String, String>()
        extras?.getString(AlertPayload.EXTRA_TITLE)?.let { data["title"] = it }
        extras?.getString(AlertPayload.EXTRA_BODY)?.let { data["body"] = it }
        extras?.getString(AlertPayload.EXTRA_SOURCE)?.let { data["source"] = it }
        extras?.getString(AlertPayload.EXTRA_TIMESTAMP)?.let { data["timestamp"] = it }
        return AlertPayload.fromMap(data)
    }
}
