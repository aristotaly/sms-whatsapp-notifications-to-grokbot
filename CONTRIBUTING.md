# Contributing

Issues and pull requests are welcome.

## Local check

Use JDK 17 and the Gradle wrapper (Gradle 8.11.1). Android SDK platform 35 and build-tools 35.0.0 must be installed.

```bash
export ANDROID_HOME="$HOME/android-sdk"
./gradlew testDebugUnitTest assembleDebug
```

## Translations

English lives in `app/src/main/res/values/strings.xml`. Hebrew lives in `values-he` and `values-iw` (the same file in both). Keep the string names in sync. The launcher name `notificationsToGrokbot` stays the same in every language.

## Secrets

Do not commit a webhook URL, Bearer secret, keystore, or keystore password. The app ships with an empty webhook URL on purpose. CI builds a debug APK and does not need signing secrets.

If you report a bug, remove your webhook URL and secret from logs and screenshots before you post them.
