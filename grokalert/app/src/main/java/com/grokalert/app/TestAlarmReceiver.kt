package com.grokalert.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val payload = AlertPayload(
            title = AlertPayload.DEFAULT_TITLE,
            body = "Test alarm from GROKALERT. Tap STOP ALARM / ACKNOWLEDGE to silence.",
            source = "Test Alarm",
            timestamp = AlertPayload.formatUtc(System.currentTimeMillis()),
        )
        AlarmLauncher.start(context.applicationContext, payload)
    }

    companion object {
        const val REQUEST_CODE = 5005
        const val ACTION = "com.grokalert.app.action.TEST_ALARM"
    }
}
