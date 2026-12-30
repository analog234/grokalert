# GROKALERT

Urgent push alarm for AI agents.

GROKALERT is a sideloadable Android app plus a small Python sender. An assistant, cron job, or script can fire a high-priority Firebase Cloud Messaging (FCM) data message that wakes the phone, plays a loud looping alarm, and shows a full-screen alert even when the screen is locked.

Package name: `com.grokalert.app`  
minSdk 26, targetSdk 35  
Default alert title: `URGENT: CHECK YOUR AI AGENT!`

This repository is a native Android APK and CLI. It is not a web app.

## What you get

- `FirebaseMessagingService` that handles FCM **data-only** messages (`android.priority = HIGH`) so `onMessageReceived` still runs when the app is backgrounded or killed.
- `AlarmService` foreground siren using `AudioAttributes.USAGE_ALARM`, the system alarm ringtone (falls back to the ringtone), and a repeating vibration pattern.
- Full-screen `AlarmActivity` with `showWhenLocked` / `turnScreenOn` and a **STOP ALARM / ACKNOWLEDGE** button.
- Main screen with FCM token, Copy / Refresh, permission checklist, **Test Alarm (5s)**, and local alert history.
- `sender/send_grokalert.py` for FCM HTTP v1.

## 1. Create a free Firebase project

1. Open [Firebase Console](https://console.firebase.google.com/) and create a project. The Spark / free tier is enough for FCM.
2. Add an **Android** app with package name `com.grokalert.app`.
3. Download `google-services.json`.
4. Copy the template and drop in your real file:

   ```bash
   cp app/google-services.json.example app/google-services.json
   # then replace app/google-services.json with the file from Firebase Console
   ```

   `app/google-services.json` is gitignored. Do not commit it.
5. In Firebase Console, open **Project settings -> Service accounts -> Generate new private key**. Save that JSON somewhere private. The sender CLI uses it as `GOOGLE_APPLICATION_CREDENTIALS`. Never commit the service-account key.

## 2. Build the debug APK

Requirements: JDK 17+, Android SDK with platforms 34/35 and matching build-tools.

```bash
export ANDROID_HOME=/path/to/android-sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleDebug
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install on the phone (USB debugging on):

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy the APK to the phone and sideload it (allow install from unknown sources).

CI copies `app/google-services.json.example` into place so compilation can be checked without real secrets. A real Firebase file is still required on the phone before FCM tokens and live pushes will work.

## 3. First launch on the phone

1. Open GROKALERT.
2. Grant **Notifications**.
3. Allow **full-screen notifications**, **Do Not Disturb access**, **battery optimization exemption**, and **exact alarms**.
4. Tap **Copy Token**.
5. Tap **Test Alarm (5s)**, lock the phone, and confirm the siren plus full-screen alert. Tap **STOP ALARM / ACKNOWLEDGE** to silence it.

## 4. Send an urgent alarm from any agent, cron job, or script

```bash
python3 -m pip install -r sender/requirements.txt

export GOOGLE_APPLICATION_CREDENTIALS=/secure/path/firebase-service-account.json
export GROKALERT_FCM_TOKEN='paste-device-token-here'

python3 sender/send_grokalert.py \
  --title "URGENT: CHECK YOUR AI AGENT!" \
  --body "The overnight job needs a human now" \
  --source "Nightly Agent"
```

Useful flags:

- `--service-account` instead of `GOOGLE_APPLICATION_CREDENTIALS`
- `--token` instead of `GROKALERT_FCM_TOKEN`
- `--dry-run` to print the payload without sending

The CLI sends a **data-only** message (no `notification` block) with `android.priority = HIGH` and fields `title`, `body`, `source`, and `timestamp`.

Example cron entry:

```cron
*/15 * * * * GOOGLE_APPLICATION_CREDENTIALS=/secure/firebase.json GROKALERT_FCM_TOKEN=... python3 /opt/grokalert/sender/send_grokalert.py --body "Heartbeat check failed" --source "cron"
```

## FCM payload shape

```json
{
  "message": {
    "token": "DEVICE_FCM_TOKEN",
    "data": {
      "title": "URGENT: CHECK YOUR AI AGENT!",
      "body": "Short summary of the urgent event",
      "source": "Nightly Agent",
      "timestamp": "2026-12-30T11:00:00Z"
    },
    "android": {
      "priority": "HIGH"
    }
  }
}
```

## Tests

```bash
./gradlew testDebugUnitTest
python3 -m unittest discover -s sender -p 'test_*.py'
```

## Notes

- Alarm audio uses the alarm stream, so it can still be loud when media volume is low. The service also tries to raise `STREAM_ALARM` to max while ringing.
- Android 14+ may require granting full-screen intent access in system settings. The main screen checklist opens that page.
- Battery optimization exemption is strongly recommended so FCM can wake the app.
- Keep `google-services.json`, service-account JSON files, and FCM device tokens out of git.

## License

MIT. See [LICENSE](LICENSE).
