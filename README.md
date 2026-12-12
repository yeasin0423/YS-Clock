# YS-Clock

A from-scratch Android clock app in Kotlin with a Samsung One UI inspired interface: alarms,
world clock, multiple timers, a stopwatch and resizable home screen widgets. The app opens on the
world clock; every screen has a phone and a landscape layout.

* **Package** `com.ys.clock`
* **Launcher label** Clock
* **Language** Kotlin 2.0.21 · Jetpack Compose (Material 3)
* **Min / target SDK** 26 / 34
* **Version** 2.5 (versionCode 25)
* **Licence** GPL-3.0 (see `LICENSE`)
* **Size** single APK, no native libs, no network access, no analytics

YS-Clock is an independent implementation. It reproduces the feature set of AOSP `DeskClock`
(alarms with repeat and snooze, world clock, multiple timers, stopwatch, widgets, ring-over-lock
alerts) but shares no code with it: the UI is Compose, the data layer is a small repository over
`SharedPreferences` + JSON, and the alert pipeline is built on `AlarmManager.setAlarmClock`,
foreground services and full screen notifications.

---

## 1. What is inside

| Area | Details |
| --- | --- |
| Alarm | create / edit / delete, repeat days, label, ringtone picker, vibration, per-alarm snooze length, gradual volume, delete-after-ringing, next-alarm countdown, exact-alarm permission prompt |
| Alarm alert | full screen over the keyguard, snooze + dismiss, volume-key actions, auto-silence, wake lock, high-importance notification with full screen intent |
| World clock | home city card with analog face, unlimited cities, day/night state, offset vs home, search over every IANA zone, remove with confirmation |
| Timer | several concurrent timers, keypad + presets, countdown ring, pause/resume/reset, +1 min, notification with live chronometer, full screen "timer finished" alert |
| Stopwatch | start/pause/lap/reset, lap list with split and total, state survives process death |
| Widgets | One digital widget (4x2 by default, resizable from 2x2 to the full screen) and a 2x2 analog face. The digital one draws straight on the wallpaper with `TextClock`, so it never wakes the app, and it is built from framework views only: a `LinearLayout` with three auto-sized `TextClock`s on proportional bands. The time is a single text run, so the hour and the minute can never drift apart, and there is no custom class for the launcher to fail to load. All three lines are pure white with a soft drop shadow — no accent, no theme colour — so the widget reads the same on any wallpaper |
| Icon | static adaptive icon: white dial, violet hour hand, graphite minute hand, frozen at 10:10 |
| Appearance | light / dark / system, Material You wallpaper palette on Android 12+ with nine manual accents as a fallback, tabular clock digits, rounded One UI surfaces, spring animations |
| Alarm alert | buttons or a single two-way slider (drag left to snooze, right to dismiss), chosen in Settings |

---

## 2. Launcher icon

The icon is a plain adaptive icon (`res/mipmap-anydpi-v26/ic_launcher.xml`):

| Layer | Content |
| --- | --- |
| background | neutral vertical gradient with a soft contact shadow and a white dial |
| foreground | violet hour hand, graphite minute hand, hub with a white highlight, frozen at 10:10 |
| monochrome | the same foreground, so themed icons keep the silhouette |

Version 1.1 tried the Launcher3 per-tick icon that AOSP DeskClock uses (`LEVEL_PER_TICK_ICON*`,
`HOUR_LAYER_INDEX`, `MINUTE_LAYER_INDEX` and a rotating `<layer-list>`). The declaration was
byte-identical to DeskClock, but the rotation is driven by the launcher, and several ROM launchers
pin the animated icon to the *stock* clock component by package name. On those builds a third-party
clock cannot animate no matter what it declares, so 1.2 drops the mechanism and the five
`com.android.launcher3.*` metadata entries along with it. The icon is now static, identical on
every launcher, and nothing in the app depends on launcher internals.

The same dial geometry is drawn by `ClockFaceRenderer` for the analog widget, so icon and widget
match.

---

## 3. Architecture

```
com.ys.clock
├── MainActivity.kt            single activity, edge to edge, hosts ClockApp()
├── ClockApplication.kt        channels, re-arms alarms/timers on cold start
├── data/                      models + repositories (StateFlow, JSON in SharedPreferences)
│   ├── Alarm.kt               Alarm model, next-trigger math, AlarmRepository
│   ├── TimerRepository.kt     TimerItem + CRUD
│   ├── StopwatchRepository.kt stopwatch state and laps
│   ├── WorldClockRepository.kt
│   ├── SettingsRepository.kt  theme, accent, 12/24h, snooze, ramp, ...
│   ├── Cities.kt              zone → "City, Country" labels, search
│   ├── Formats.kt             time/duration/offset formatting
│   └── Ids.kt                 monotonic ids
├── alarm/                     scheduler, receiver, ring service, alert activity
├── timer/                     TimerCenter (state + alarm + notification), service, receiver, alert
├── notify/                    channels, notification builders, Ringer (sound + vibration)
├── receiver/                  boot / time change
├── widget/                    three providers, per-minute scheduler, face renderer
└── ui/
    ├── ClockApp.kt            scaffold, bottom navigation, tab routing
    ├── OneUi.kt               cards, switches, pills, headers, empty states
    ├── theme/Theme.kt         palettes, tokens, typography
    ├── alarm/                 list, editor, alert screen
    ├── world/                 home card, city list, picker
    ├── timer/                 setup keypad, running timers
    ├── stopwatch/
    ├── settings/
    └── common/                numeric keypad, analog clock
```

Design rules that keep the screens consistent:

* **Surfaces** — 26–30dp corner radii, `#F1F2F5` page background with white cards in light mode,
  `#0A0B0D` page with `#17181C` cards in dark mode. No elevation shadows except the FAB.
* **Type** — a light, tight, tabular display face for every clock reading (76 / 62 / 44sp) and a
  compact 14–16sp text scale for everything else.
* **Colour** — one accent drives switches, rings, FABs, the analog hour hand and the widget's hour
  digits; tinted `accentSoft` surfaces replace hard borders.
* **Motion** — tab cross-fade + 40dp rise, card press scale 0.982, spring switches, animated
  progress rings, pulsing alert halo.
* **Layout** — content is capped at 640dp portrait / 820dp landscape and centred, so a phone held
  sideways or a tablet does not stretch rows across the screen. Screens that cannot fit vertically
  in landscape switch to two columns (alarm editor, timer setup) or scroll.

---

## 4. How alarms are scheduled

1. `AlarmScheduler.rescheduleAll()` cancels every alarm pending intent it has on record and re-arms
   the enabled ones.
2. Each alarm is registered with `AlarmManager.setAlarmClock(...)`, so the system treats it as a
   user visible alarm: it survives Doze, wakes the device and shows in the status bar.
3. The broadcast starts `AlarmRingService`, which goes foreground, acquires a partial wake lock,
   posts a high-importance notification with a full screen intent and starts ringing.
4. Firing, snoozing and dismissing are three separate transitions, all pure functions on `Alarm`:

   | Event | One-shot alarm | Repeating alarm |
   | --- | --- | --- |
   | fires | switched **off**, row kept | stays on, re-armed for its next day |
   | snooze | **on** again, rings in `snoozeMinutes` | on, rings in `snoozeMinutes` |
   | dismiss | stays off (deleted when "delete after use") | stays on, next day |

   A one-shot alarm is switched off while it rings so it cannot come back tomorrow — but it is not
   deleted, because the snooze still has to find the row. Snoozing arms it again; that is the whole
   reason "snooze" used to do nothing for a one-shot alarm.
5. Editing an alarm that is snoozed drops the snooze, because it belongs to the old schedule:
   `Alarm.afterEdit()` clears `snoozeUntil` whenever the hour, the minute or the repeat days change.
   `nextRing()` checks the snooze first, so a leftover one would keep returning the snoozed instant
   and the new time would look like it never took effect. Changing only the label, sound or switches
   keeps the snooze. `AlarmRepository.upsert()` applies this, so every caller gets the same rule.
6. Every armed alarm id is written to `ys_alarm_scheduled`, and `rescheduleAll()` cancels *by that
   list*, not by the repository. An alarm deleted from the list is gone from the repository before
   anything can cancel it, which is how a stale `setAlarmClock` entry used to survive as a phantom
   "alarm set" icon in the status bar. A reboot clears any entry armed by an older version.

`BootReceiver` re-arms everything after a reboot, an app update, a time change or a time-zone
change.

Timers work the same way but with `setExactAndAllowWhileIdle`; while running, the notification uses
`setUsesChronometer` + `setChronometerCountDown`, so the countdown in the shade is animated by the
system and the app does not need to stay awake.

---

## 5. Build

Requirements: JDK 17, Android SDK 34, Gradle 8.9.

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release-unsigned.apk
```

The release build is minified with R8 and deliberately left **unsigned**: no keystore is stored in
this repository, so the build output cannot be installed as it is. Sign it with your own key before
handing it out:

```bash
$ANDROID_HOME/build-tools/34.0.0/apksigner sign \
  --ks my-release.jks --ks-key-alias mykey \
  --out YS-Clock-2.5.apk app/build/outputs/apk/release/app-release-unsigned.apk
```

Debug build:

```bash
./gradlew assembleDebug
```

The screenshots in `docs/screenshots` are plain PNGs taken from a running build; there is no
screenshot-testing plugin, no test source set and no test-only dependency in this project.

### Releases from CI

`.github/workflows/build-release.yml` builds the APK. It runs on demand from the Actions tab, and on
any pushed tag that starts with `v`.

```bash
git tag v2.5 && git push origin v2.5
```

What the job does: Temurin 17 on `ubuntu-24.04` with the Gradle cache enabled, reads `versionName`
and `versionCode` out of `app/build.gradle.kts`, runs `./gradlew assembleRelease --no-daemon`,
confirms with `apksigner` that the APK really is unsigned and with `zipalign -c -p 4` that it is
4-byte aligned, prints its SHA-256, uploads the unsigned APK and the R8 `mapping.txt` as artifacts,
then creates the GitHub release `v<versionName>`.

Two things that follow from the unsigned build: the release is created **without** an APK attached —
the signed file is uploaded by hand — and re-running the workflow for a version that already has a
release leaves that release alone. Bump `versionName` and `versionCode` before tagging; the version
always comes from Gradle, a tag is only a trigger.

---

## 6. Permissions

| Permission | Why |
| --- | --- |
| `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` | alarms and timers must fire on time |
| `RECEIVE_BOOT_COMPLETED` | re-arm alarms after a reboot |
| `WAKE_LOCK` | keep the CPU alive while an alarm rings |
| `VIBRATE` | alarm and timer vibration |
| `POST_NOTIFICATIONS` | countdown notifications and alert fallbacks |
| `FOREGROUND_SERVICE(_MEDIA_PLAYBACK)` | ring until dismissed |
| `USE_FULL_SCREEN_INTENT` | show the alert over the lock screen |
| `DISABLE_KEYGUARD` | dismiss the keyguard for the alert |

No internet permission is requested.

---

## 7. Notes

* The ringtone picker uses the system `ACTION_RINGTONE_PICKER`; picked sounds are stored as URIs.
  If a provider refuses direct `MediaPlayer` access, playback falls back to `android.media.Ringtone`.
* `android:appCategory` is `productivity`; Android 14 users can grant full-screen alerts from
  Settings → Alarms → Full-screen alerts.
* Timers and alarms keep working when the app is swiped away, because all state lives in
  repositories and the alarm pipeline is independent of the activity.
