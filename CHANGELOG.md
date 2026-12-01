# Changelog

## 1.1.1

- Thinner arrow in the app icon.
- README demo GIF.
- Signed with the same key as v1.1.0, so that version updates in place. Uninstall v1.0.0 first if it is still installed.

## 1.1.0

- New app icon.
- Uninstall v1.0.0 before installing v1.1.0. This build is signed with a different key, so it will not install over v1.0.0.

## 1.0.0

First public release of notificationsToGrokbot.

- Forwards incoming SMS and WhatsApp or WhatsApp Business notification previews as JSON to a webhook URL the user pastes.
- Does not send, reply to, or delete messages.
- English and Hebrew UI, with a System / English / עברית switch and right-to-left layout for Hebrew.
- Optional filters: channels, contacts, address-book groups, unknown numbers, links, business senders, keywords, WhatsApp chat type, and quiet hours. Every filter is off until the user turns it on.
- Bearer secret stored in EncryptedSharedPreferences. The webhook URL is empty until the user pastes one.
- Sideload APK only. Not published on Google Play.
