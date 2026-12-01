# notificationsToGrokbot

Android app that forwards an SMS, or a WhatsApp / WhatsApp Business notification preview, as JSON to a Grok Bot routine webhook. It never sends, replies to, or deletes a message.

The launcher name is **notificationsToGrokbot** in English and in Hebrew. The UI follows the phone language, and there is an in-app switch: System / English / עברית. Hebrew layout is right to left. A Hebrew copy of this guide is in [README.he.md](README.he.md).

This is a **sideload-only** app. It is not on Google Play. Play’s SMS and Call Log policy does not allow an app that reads SMS this way unless it is the user’s default messaging or assistant app, and this project is neither.

## What it sends

`POST` to the URL you paste, with:

```http
Content-Type: application/json
Authorization: Bearer <the secret you pasted>
```

SMS:

```json
{"source":"sms","from":"<number>","contact":"<name or empty>","text":"<body>","at":"<ISO-8601 timestamp>"}
```

WhatsApp and WhatsApp Business:

```json
{"source":"whatsapp","from":"<notification title>","contact":"<notification title>","text":"<notification text>"}
```

Quotes, backslashes, and newlines in the text are escaped so the JSON stays valid. The app does not add a hardcoded webhook. The URL field starts empty.

## Create the Grok Bot routine

1. In Grok Bot, create a routine whose trigger is a webhook.
2. Copy the webhook URL and the secret that the routine shows you. The URL must be `https`.
3. Do not commit either value, and do not paste them into an issue.
4. Install notificationsToGrokbot and open **Connection**.
5. Paste the URL, paste the Bearer secret, and save. The secret is stored with EncryptedSharedPreferences and is not written to logcat.
6. Use **Send test**. That posts one sample event and ignores filters. Turn **Monitoring** on when you want real messages.

## Install

The release file name is `notificationsToGrokbot-v1.0.0.apk`.

On a Samsung phone:

1. Copy the APK to the phone.
2. Allow install from unknown sources for the app that opens the file (Files, Chrome, or Gmail). On One UI: Settings → Security and privacy → Install unknown apps.
3. Open the APK and install it.
4. Grant the permissions below, paste the webhook URL and secret, turn off battery optimization, then turn monitoring on.

The APK attached to a GitHub release is signed with a one-off release key that is **not** in this repository. A later build signed with a different key will not install over it; uninstall first. `./gradlew assembleDebug` produces a debug-signed APK instead. There is no signing keystore in git.

## Permissions

| Permission | Why |
| --- | --- |
| SMS (`RECEIVE_SMS`) | Read an SMS as it arrives. Older threads are not read. |
| Notifications | Show the persistent “monitor is on” notification. |
| Notification access | Read WhatsApp and WhatsApp Business notification text only. |
| Contacts (optional) | Resolve a display name, and run the unknown-number, contact, group, and business filters. |
| Ignore battery optimizations | Ask Samsung not to stop the foreground service. |
| Internet | `POST` the JSON preview. |
| Foreground service | Keep a low-priority ongoing notification so the process is less likely to be killed. |
| Boot completed | Start the monitor again after reboot if you left it on. |

## Filters

Every filter is off until you turn it on. Until then, messages on an enabled channel are forwarded.

- **Channels.** SMS, WhatsApp (including WhatsApp Business), or both. Both start on.
- **Only these contacts / Block these contacts.** Pick people from the address book. Block wins if someone is on both lists. An empty allowlist, once switched on, holds every message, and the screen says so.
- **Contact groups.** Groups from the phone address book (`ContactsContract`), not WhatsApp groups. If the phone returns no groups, the controls are hidden and nothing is dropped because of them.
- **Unknown numbers.** SMS from a number that is not in your contacts, and WhatsApp when the title or sender can be matched to a name or number. Needs the contacts permission. Someone on your business list counts as business, not as unknown. If the app cannot tell, it does not drop the message.
- **Links.** `http`, `https`, and bare domains in the SMS body or the notification text.
- **Business senders.** The WhatsApp Business app, SMS from letter sender IDs or short codes of 3 to 6 digits, and a list you edit. A list match is classified as business even if another filter would also match. A business account inside regular WhatsApp counts when you add it to that list.
- **Keywords.** Any phrases you type, in any language. Matching ignores letter case.
- **WhatsApp chat type.** 1:1 or group, only when the notification itself sets that flag. If the flag is missing, the message is still forwarded.
- **Quiet hours.** The phone’s local time. You can forward only inside the window, or pause inside it. A window that crosses midnight is supported.

Each of those can be off, “do not forward”, or “only these”, except the channel switches, the contact lists, and the quiet-hours modes, which have their own on/off controls. The status screen shows which restrictions are on, and each recent row shows the categories that matched.

## Samsung battery

Turn off battery optimization for this app. On Galaxy, also open Settings → Battery → Background usage limits → Never sleeping apps, and add notificationsToGrokbot. A persistent notification stays up while monitoring is on.

## Limitations

- WhatsApp coverage is the notification preview only. Muted chats, and any chat that does not post a notification, do not appear.
- The app does not use an unofficial WhatsApp API, does not read WhatsApp’s database, and does not use an accessibility service.
- RCS chats often never arrive as SMS. Those messages are not seen.
- Identical notification updates from the same chat inside a short window are sent once.

## Build from source

| Tool | Version |
| --- | --- |
| JDK | 17 |
| Gradle | 8.11.1 (wrapper) |
| Android Gradle Plugin | 8.8.2 |
| Kotlin | 2.1.10 |
| compileSdk / targetSdk | 35 |
| minSdk | 28 |
| Build-tools | 35.0.0 |

```bash
export ANDROID_HOME="$HOME/android-sdk"
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

A release APK is signed only when you point Gradle at a keystore that stays outside the repo:

```bash
export RELEASE_STORE_FILE="/path/to/release.jks"
export RELEASE_STORE_PASSWORD="..."
export RELEASE_KEY_ALIAS="release"
export RELEASE_KEY_PASSWORD="..."
./gradlew assembleRelease
```

Do not commit that keystore or those passwords.

GitHub Actions (`.github/workflows/ci.yml`) runs the unit tests and builds a debug APK on every push and pull request. It does not have a signing secret.

## Privacy

No analytics, no ads, and no third-party trackers. Message previews are sent only to the webhook URL you enter. The Bearer secret is stored in EncryptedSharedPreferences. App data is excluded from cloud backup.

## License

[MIT](LICENSE). Copyright 2026 Kfir Sasson.
