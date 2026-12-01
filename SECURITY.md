# Security

notificationsToGrokbot reads incoming SMS and the notification text of WhatsApp and WhatsApp Business, then POSTs a JSON preview to an https URL you choose. It does not send, reply to, or delete messages.

## Reporting a vulnerability

Open a private security advisory on this GitHub repository, or contact the maintainer directly. Do not include your webhook URL or Bearer secret in a public issue, pull request, or screenshot.

## What stays on the phone

- The Bearer secret is stored with EncryptedSharedPreferences (Android Keystore). It is not written to logcat.
- A short on-device log keeps recent previews so you can see what was forwarded or held. Cloud backup of app data is disabled.
- There is no analytics SDK and no ad SDK. The only network call is the POST to the URL you saved.

## What not to commit

Webhook URLs, bearer secrets, signing keys, and keystore passwords do not belong in git. The published release APK, when one is attached, is signed with a key that is not in this repository.
