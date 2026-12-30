package com.grokalert.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.grokalert.app.ui.MainScreen
import com.grokalert.app.ui.PermissionItem
import com.grokalert.app.ui.theme.GrokalertTheme

class MainActivity : ComponentActivity() {
    private var token by mutableStateOf("")
    private var tokenStatus by mutableStateOf("Fetching FCM token...")
    private var history by mutableStateOf<List<AlertHistoryEntry>>(emptyList())
    private var permissions by mutableStateOf<List<PermissionItem>>(emptyList())
    private var testScheduled by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshUi()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        token = TokenStore.load(this)
        refreshUi()
        fetchToken(force = token.isBlank())

        setContent {
            GrokalertTheme {
                MainScreen(
                    token = token,
                    tokenStatus = tokenStatus,
                    history = history,
                    permissions = permissions,
                    testScheduled = testScheduled,
                    onCopyToken = { copyToken() },
                    onRefreshToken = { fetchToken(force = true) },
                    onTestAlarm = { scheduleTestAlarm() },
                    onPermissionAction = { id -> handlePermissionAction(id) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
        val stored = TokenStore.load(this)
        if (stored.isNotBlank()) {
            token = stored
        }
    }

    private fun refreshUi() {
        history = AlertHistory.load(this)
        permissions = buildPermissionItems()
    }

    private fun fetchToken(force: Boolean) {
        if (!force && token.isNotBlank()) {
            tokenStatus = "Ready"
            return
        }
        tokenStatus = "Fetching FCM token..."
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { value ->
                    if (!value.isNullOrBlank()) {
                        token = value
                        TokenStore.save(this, value)
                        tokenStatus = "Ready"
                    } else {
                        tokenStatus = "Token empty. Check google-services.json and rebuild."
                    }
                }
                .addOnFailureListener { error ->
                    tokenStatus = "Token unavailable: ${error.message ?: "Firebase is not configured"}"
                }
        } catch (error: Exception) {
            tokenStatus = "Token unavailable: ${error.message ?: "Firebase is not configured"}"
        }
    }

    private fun copyToken() {
        if (token.isBlank()) {
            Toast.makeText(this, "No token to copy yet", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("GROKALERT FCM token", token))
        Toast.makeText(this, "FCM token copied", Toast.LENGTH_SHORT).show()
    }

    private fun scheduleTestAlarm() {
        val triggerAt = System.currentTimeMillis() + 5_000L
        val intent = Intent(this, TestAlarmReceiver::class.java).apply {
            action = TestAlarmReceiver.ACTION
        }
        val pending = PendingIntent.getBroadcast(
            this,
            TestAlarmReceiver.REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmManager = getSystemService(AlarmManager::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
            testScheduled = true
            Toast.makeText(this, "Test alarm in 5 seconds. Lock the phone if you want.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            // Fall back to an immediate delayed start while the app is open.
            window.decorView.postDelayed({
                TestAlarmReceiver().onReceive(this, intent)
            }, 5_000L)
            testScheduled = true
            Toast.makeText(this, "Exact alarm permission missing; using in-app 5s timer.", Toast.LENGTH_LONG).show()
        }
    }

    private fun handlePermissionAction(id: String) {
        when (id) {
            "notifications" -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openAppNotificationSettings()
                }
            }
            "fullscreen" -> openFullScreenIntentSettings()
            "dnd" -> startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            "battery" -> requestBatteryExemption()
            "exact" -> openExactAlarmSettings()
        }
    }

    private fun buildPermissionItems(): List<PermissionItem> {
        return listOf(
            PermissionItem(
                id = "notifications",
                title = getString(R.string.notification_permission),
                detail = "Required on Android 13+ so the alarm notification can appear.",
                granted = hasNotificationPermission(),
                actionLabel = "Grant",
            ),
            PermissionItem(
                id = "fullscreen",
                title = getString(R.string.fullscreen_permission),
                detail = "Lets GROKALERT open the full-screen alarm over the lock screen.",
                granted = canUseFullScreenIntent(),
                actionLabel = "Open settings",
            ),
            PermissionItem(
                id = "dnd",
                title = getString(R.string.dnd_permission),
                detail = "Allows the urgent alarm channel to bypass Do Not Disturb.",
                granted = hasDndAccess(),
                actionLabel = "Open settings",
            ),
            PermissionItem(
                id = "battery",
                title = getString(R.string.battery_permission),
                detail = "Stops Android from freezing GROKALERT in the background.",
                granted = isIgnoringBatteryOptimizations(),
                actionLabel = "Allow",
            ),
            PermissionItem(
                id = "exact",
                title = getString(R.string.exact_alarm_permission),
                detail = "Needed so Test Alarm (5s) can fire even if the screen is locked.",
                granted = canScheduleExactAlarms(),
                actionLabel = "Open settings",
            ),
        )
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            val manager = getSystemService(NotificationManager::class.java)
            manager?.areNotificationsEnabled() != false
        }
    }

    private fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= 34) {
            getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true
        } else {
            true
        }
    }

    private fun hasDndAccess(): Boolean {
        val manager = getSystemService(NotificationManager::class.java) ?: return false
        return manager.isNotificationPolicyAccessGranted
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val power = getSystemService(PowerManager::class.java) ?: return false
        return power.isIgnoringBatteryOptimizations(packageName)
    }

    private fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }

    private fun openFullScreenIntentSettings() {
        if (Build.VERSION.SDK_INT >= 34) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            openAppNotificationSettings()
        }
    }

    private fun requestBatteryExemption() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}
