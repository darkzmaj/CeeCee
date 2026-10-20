# Cuki

Reminders, calendar, alarms, world clocks, timers and stopwatch in one Android app. It is fully offline and encrypted on the device.

## Install
`dist/Cuki-1.0.0.apk` → copy to your phone → open → allow "Install unknown apps". Android 8.0+ (API 26), arm64 / armv7 / x86_64.

## Features
- **Reminders & events**: date/time, end time, all-day, repeat (daily / weekdays / weekly / monthly / yearly, every N, until date). Pre-alerts are fully customisable (on time, 1/5/10/15/30 min, 1–2 h, 1–2 days, 1 week, or any custom value; pick as many as you like). Each reminder has its own sound, vibration pattern and colour. It can "ring like an alarm" or keep the notification pinned. Notification actions: Done / Snooze / Dismiss. Swipe right = done, swipe left = delete.
- **Calendar**: swipeable month view with coloured event dots, a day agenda, and quick add on any date.
- **Alarms**: repeat days, label, sound picker, volume, gradual fade-in, 9 vibration patterns, snooze length, auto-silence, skip next, and a full-screen "slide to stop" ring screen that works over the lock screen.
- **Clocks**: an animated analog clock plus your local time. The time zone is detected automatically and every alert re-anchors when you travel or change the clock. Add any number of world cities (searchable).
- **Timers**: type `1531` → 15 min 31 s. One-tap presets, several timers at once, live countdown notification, +1 min, per-timer sound and vibration.
- **Stopwatch** with laps (fastest and slowest are highlighted).
- **Customise everything**: theme (system/light/dark/AMOLED), Material You, primary and secondary colours (palette + HSV), 10 fonts, text size, corner radius, animation speed (or off), background style (Aurora / Mesh / Solid) and intensity, glass cards, haptics, nav labels, 12/24 h, seconds, week start, default alerts and sounds.

## Security
- **No `INTERNET` permission.** The app physically cannot send data anywhere. Cloud backup and device transfer are disabled.
- All data lives in one vault file encrypted with **AES-256-GCM** (HKDF subkey) by the **Rust core**. The data key is wrapped by a non-exportable **Android Keystore** key (StrongBox/TEE when available). A tampered file is rejected.
- Login is optional and off by default (open and go). You can enable:
  - **Google Authenticator** (RFC 6238 TOTP, verified in Rust in constant time, with replay protection and escalating lockout after 5 wrong codes). Enrol by QR code or manual key.
  - **Fingerprint** (BiometricPrompt, strong class only).
  - Policy: either one, or **both** (2-factor). Auto-lock: immediately / 30 s / 1 / 5 / 15 min.
- Screenshot blocking (on by default) and private notifications are available.
- Note: since there's no server, "end-to-end" here means data is encrypted at rest and never leaves the device. Alarms must be able to fire while the app is locked, so the Keystore key is not bound to your login; the login protects the UI.

## Architecture
| Layer | Tech |
|---|---|
| Native core (`rust/cuki_core`) | Rust: aes-gcm, hkdf, hmac-sha1 TOTP, CSPRNG, base32, QR generation; exposed over JNI |
| App | Kotlin + Jetpack Compose (Material 3), kotlinx.serialization |
| Scheduling | AlarmManager exact alarms / `setAlarmClock`, foreground ringing service, reschedule on boot / time / time-zone change |

Prebuilt `.so` files are in `app/src/main/jniLibs`, so you only need Rust if you change the core.

## Build on your PC
Requires JDK 17+ and the Android SDK (Android Studio installs it).
```bash
./gradlew assembleRelease          # → app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest        # recurrence tests + Robolectric UI render & screenshot tests (PNGs in app/build/screens)
./build-rust.sh                    # only after editing rust/: needs rustup targets + NDK
cd rust/cuki_core && cargo test    # Rust unit tests (incl. RFC 6238 vectors)
```
In `local.properties`, set `sdk.dir` to your SDK path (it is currently set to the cloud path).

**Signing:** `keystore/cuki-release.jks` + `keystore/signing.properties`. **Keep these safe and private.** Updates must be signed with the same key or Android will refuse to install them over the old app.
