# CeeCee

> **Status: unfinished and archived.** CeeCee is an Android app I stopped working on before it was done. The code is published as is, for reference and for anyone who wants to build on it. It gets no updates, and issues and pull requests are closed.

Notes, alarms, world clock, timers, stopwatch and a calendar in one Android app. It works fully offline and keeps everything encrypted on the phone.

![CeeCee screens](docs/screenshots/overview.png)

## Install
`dist/CeeCee-2.0.0.apk` → copy to your phone → open → allow "Install unknown apps". Android 8.0+ (API 26), arm64 / armv7 / x86_64.

CeeCee 2.0 uses a new app ID (`eu.darkzmaj.ceecee`), so it installs next to the old Cuki 1.0 app rather than over it.

## Pages
- **Today**: the time, your next alarm countdown, running timer, and everything due today and in the next two weeks. Swipe right to complete, left to delete. Completed tasks disappear automatically 24 hours after you finish them.
- **Notes**: notes grouped into projects with To do / In progress / Done / Ideas. Each note can have a checklist, a chat-style log of quick updates to yourself, and a due date with as many warnings as you like (e.g. 1 day, 1 hour, on time). Due dates ring like reminders and show in Today and Calendar.
- **Clock**: *Alarms* shows "Alarm in 7 hours 12 minutes" for the earliest alarm, then your alarms. *World clock* shows an analog clock and your cities.
- **Stopwatch**: a clean *Stopwatch* (start, pause, resume, stop) and a *Timer* with hour/minute/second wheels, presets and several timers at once.
- **Calendar**: month view with coloured dots and the selected day's agenda.

## Per-item settings
Almost everything is set on the alarm, timer, reminder or note itself, not globally:
- **Alarms**: time wheels, repeat days, name, sound, vibration pattern, volume, gradual fade-in, snooze on/off and length, auto-stop.
- **Ring screen design** (per alarm and per timer): presets (Midnight, Daylight, Sunrise, Ocean, Forest, Mono, Rose) with live previews, or your own: solid colour, gradient or photo, image darkening, text colour, slider colour, button shape (pill, rounded, square, circle) and button transparency.
- **Reminders**: date, time, repeat, end, alerts, sound, vibration, ring-like-an-alarm, pinned notification, snooze length, colour.

## Settings
Organised like Samsung settings: Appearance (theme, accent colour, font, text size, app background colour/gradient/photo, card transparency, button shape, animation speed, touch vibration), Lock & privacy, Date & time, Notifications & alarms, About.

## Security
- **No `INTERNET` permission.** The app cannot send data anywhere. Cloud backup and device transfer are disabled.
- All data lives in one vault file encrypted with **AES-256-GCM** (HKDF subkey) by the **Rust core**. The data key is wrapped by a non-exportable **Android Keystore** key. A tampered file is rejected.
- Optional lock: a **password** (PBKDF2-HMAC-SHA256, 120k iterations, random salt, constant-time check, escalating lockout after 5 wrong tries) with optional **fingerprint** unlock. Auto-lock: immediately to 15 minutes.
- Screenshot blocking (on by default) and private notification text.
- Alarms must ring while the app is locked, so the Keystore key is not bound to your login; the lock protects the UI.

## Architecture
| Layer | Tech |
|---|---|
| Native core (`rust/cuki_core`) | Rust: aes-gcm, hkdf, CSPRNG; exposed over JNI |
| App | Kotlin + Jetpack Compose (Material 3), kotlinx.serialization |
| Scheduling | AlarmManager exact alarms / `setAlarmClock`, foreground ringing service, reschedule on boot / time / time-zone change |

The Kotlin package stays `app.cuki` so the Rust JNI symbols don't change. Prebuilt `.so` files are in `app/src/main/jniLibs`, so you only need Rust if you change the core.

## Build
Requires JDK 17+ and the Android SDK.
```bash
./gradlew assembleRelease          # → app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest        # logic tests + Robolectric render & screenshot tests (PNGs in app/build/screens)
./build-rust.sh                    # only after editing rust/: needs rustup targets + NDK
cd rust/cuki_core && cargo test    # Rust unit tests
```
In `local.properties`, set `sdk.dir` to your SDK path.

**Signing:** `keystore/cuki-release.jks` + `keystore/signing.properties`, kept out of git. Back them up: updates must be signed with the same key.

## Credits
Developed by Maj Kovačič aka DarkZmaj, [darkzmaj.com](https://darkzmaj.com). Source: [github.com/darkzmaj/CeeCee](https://github.com/darkzmaj/CeeCee).

## License
MIT, see [LICENSE](LICENSE).
