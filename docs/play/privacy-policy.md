# Qintar privacy policy

*Effective 12 December 2026. Applies to the Qintar app for Android
(`io.github.mehrdad_abdi.quranbookmarks`), published by Mehrdad Abdi.*

## In short

Qintar has no account, no ads, no analytics and no tracking. Everything you record in it stays on
your phone. The developer receives nothing from the app.

## What the app keeps, and where

Your readings, khatms, bookmarks and settings are stored only in the app's private storage on your
device. They are never sent to the developer or to anyone else.

- **Android backup.** If you have turned on Android's own backup or device-to-device transfer, Android
  may include this data (your readings, khatms, bookmarks and settings; not the Quran text or the audio
  cache) in your device backup. That backup is made and kept by Android under your own Google account
  settings; the developer cannot see it.
- **Backup files.** "Back up" in Settings writes a file only where you choose; "Restore" reads a file
  you pick.
- **Diagnostics.** Off unless you turn it on (Settings → About → Diagnostics). When on, it keeps a
  short record of what happened in the app (screens opened, settings changed, crashes, and, only with a
  second permission, screenshots taken with its bug button) in the app's private storage, and nothing
  else. It is never sent anywhere: it leaves your phone only if you save it with "Save report" and
  choose to share that file yourself.

## The internet

The Quran text, counting, statistics, reminders and backup all work without internet. The app uses
the network for one thing: **recitation audio**, which it streams or downloads from the public
Islamic Network CDN (`cdn.islamic.network`) when you press play or download a passage. Like any web
request, this shows that server your IP address and which recitation file is being fetched; no
information about you or your readings is sent. That service has its own privacy practices.

Links in the app (to tanzil.net, or to open an issue on GitHub) open in your browser only when you tap
them.

## Permissions

- **Notifications:** for the daily reminder you can turn on, and for audio playback controls.
- **Run at startup:** to set your reminder again after the phone restarts.
- **Foreground service (media playback):** to keep recitation playing while the screen is off or
  you use another app.
- **Internet and network state:** for recitation audio only.

## Children

Qintar is not directed at children and collects no personal information from anyone.

## Changes and contact

If this policy changes, the new version will be published at this address with a new effective date.
Questions: open an issue at https://github.com/mehrdad-abdi/Qintar/issues or write to the contact
address shown on the app's Google Play page.
