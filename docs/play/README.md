# Publishing Qintar on Google Play

Everything Play Console asks for, ready to paste, and the order to do it in. Policies change: read
each form's own text in Play Console; where it disagrees with this page, the form wins (and update
this page).

| File | What it is |
|---|---|
| `listing-en.md`, `listing-fa.md`, `listing-ar.md` | App name, short and full description, release notes, per language |
| `privacy-policy.md` | The privacy policy; its public URL goes into Play Console |
| `graphics/` | Icon 512×512 and feature graphic 1024×500 per language (`tools/play/make_graphics.py`) |
| `screenshots/en`, `fa`, `ar` | Six phone screenshots per language, 1080×2160 |
| `testers.md` | How testers join, and the recruitment message in three languages |

Check the texts after any edit: `python3 -I tools/play/check_listing.py`.

## The account (done 2026-12-12)

- Personal developer account; identity verification pending.
- **Trader status: non-trader** (free, no ads, no purchases, published by a person). Change it in
  Play Console if the app ever earns money or moves to an organisation.
- A personal account must run a **closed test with at least 12 testers opted in for 14 days in a
  row** before it can apply for production. See `testers.md`.

## Order of work

1. Identity verified.
2. **Create app:** name `Qintar: Quran Reading Tracker`, default language English (United States),
   App, Free. Accept the declarations.
3. **App signing: use the existing key** (most important choice, cannot be changed later). Qintar
   is already installed from GitHub releases signed with `~/keys/qintar-release.jks`, and v1 users
   update in place with it (RELEASING.md). If Play signs with a key of its own, a Play install and a
   GitHub install can never update each other. When Play Console offers the app signing choice,
   pick the option to use your own key ("Use a different key" / "Export and upload a key from Java
   keystore"), follow its steps with Google's PEPK tool on `qintar-release.jks` (alias `qintar`),
   and upload the bundle signed with the same key. Keep the keystore and password backed up as before.
4. **Policy forms** (App content), answers below.
5. **Store listing** in English, then translations to Persian and Arabic; graphics from `graphics/` and `screenshots/`.
6. **Closed testing:** create a track, add the testers' Google Group, upload the `.aab` from
   `tools/release/build-signed.sh` (the same version as the GitHub release), roll out, share the
   opt-in link.
7. Fourteen days of testing; ship fixes as new versions to the same track.
8. **Apply for production access** (Dashboard), answering from the testing notes.
9. Production release; countries: all.

## App content: answers

### Privacy policy
URL: `https://github.com/mehrdad-abdi/Qintar/blob/main/docs/play/privacy-policy.md`
(live once this branch is merged to `main`).

### Ads
**No**, the app does not contain ads.

### App access
**All functionality is available without special access** (no login).

### Content rating (IARC questionnaire)
Category: **Reference, News, or Educational**. Answer **No** to violence, sexuality, language,
controlled substances, gambling and crude humour. User interaction: users cannot communicate
with each other, share their location, or buy digital goods. Expected result: rated for everyone
(Everyone / PEGI 3 / USK 0).

### Target audience and content
Age groups: **13–15, 16–17 and 18 and over** (not under 13). Choosing no under-13 group keeps the app
out of the Families programme. The app is not designed to appeal to children: **No**.

### News app
**No.**

### Government app, financial features, health apps
**No** to each (not a government app; no financial features; not a health app).

### Data safety
- Does the app collect or share any of the required user data types? **No.**
- Reasoning, in case a reviewer asks: everything stays on the device; nothing is sent to the
  developer. Android's own backup (Auto Backup) is a service of the platform under the user's
  account, which the Data safety form does not count as collection by the app. Recitation is
  streamed from a public CDN; the request carries no user data (only what any web request carries).
  Diagnostics never leave the device except as a file the user saves and shares.
- Is all data encrypted in transit? Not asked when nothing is collected; the CDN is HTTPS.
- Account creation: **the app does not allow users to create an account.**

### Foreground service permissions
Permission: `FOREGROUND_SERVICE_MEDIA_PLAYBACK`. Task: **Media playback**. Description to paste:

```
Qintar plays Quran recitation, ayah by ayah, when the user presses play in the reader or on a bookmark. The foreground service keeps that playback going while the screen is off or another app is in front, with the standard media notification to pause, skip or stop. Playback starts only from the user's tap and stops when the user stops it or the passage ends.
```

A short video may be asked for: record the emulator (`adb shell screenrecord`) while opening the
reader, pressing play, turning the screen off or going home, and stopping from the notification.
Upload it unlisted on YouTube or as a Drive link and paste the URL.

### Other permissions
`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`:
no declaration form. Exact alarms are not used.

## Store settings

- **App category:** Books & Reference. Tags (up to 5): Religion, Reading, Habit tracker, Education,
  Reference (pick what Play offers).
- **Contact details:** an email you are happy to show publicly; website
  `https://github.com/mehrdad-abdi/Qintar`.
- **External marketing:** your choice.

## Store listing graphics

| Asset | Size | File |
|---|---|---|
| App icon | 512×512 PNG, 32-bit | `graphics/icon-512.png` |
| Feature graphic | 1024×500 PNG or JPEG | `graphics/feature-graphic-{en,fa,ar}.png` |
| Phone screenshots | 2–8; long side at most twice the short side; each side 320–3840 px | `screenshots/{en,fa,ar}/*.png`, in file order |
| 7-inch and 10-inch tablet screenshots | optional; only needed to be featured for tablets | none yet |

The icon is an upscale of the 432 px launcher foreground, the only source there is. It looks fine
at 512, but a vector source would be better; redraw it when the icon is next touched.

### Making the screenshots again

They show a demo history, never anyone's real data:

1. `python3 -I tools/play/make_demo_backup.py <today> <time zone> <en|fa|ar> qintar-demo-<lang>.json`
   writes six weeks of readings ending today: a khatm at page 170 with a goal of 4 pages, morning
   and night bookmark groups, a 25-day streak, 117 ayahs today (between Qanit and Khashi').
2. Build `-Pqintar.v1UpgradeTest=true` (package without `.debug`) and install it on an emulator
   **that has no release build installed**, so the demo lands in its own copy of the app and not in
   the debug build that holds your data. Push the backup files to `Download/`.
3. Skip onboarding; Settings → Import a backup → the file → Replace everything. Then switch the
   language and import that language's file, so the names of the khatm and groups match.
4. Optionally turn on the status-bar demo mode (`settings put global sysui_demo_allowed 1`, then
   `am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0900`, etc.).
5. Take Today, the khatm reader (Continue), Bookmarks, Insights, Read and the khatm detail
   (scrolled to the calendar) with `adb exec-out screencap -p`, and crop each 1080×2400 shot to
   rows 150–2310. That removes the status and gesture bars and gives the 1:2 Play allows.

## Before the first upload

- Content licences: Tanzil text (CC BY 3.0, attribution in Settings → About → Sources and licences,
  and at the end of the description); Amiri Quran and Vazirmatn fonts (OFL, in the app's licences).
- **Recitation audio:** DESIGN.md §7.8 still asks to verify the Islamic Network CDN's usage terms
  before public distribution. Do this before production (it does not block the closed test).
- Name check: search Play for "Qintar" and "قنطار" for a clashing app.
- Smoke-test the signed release build on a device (RELEASING.md).
