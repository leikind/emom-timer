# EMOM Timer

A minimal Android EMOM (Every Minute On the Minute) interval timer, written in Kotlin with Jetpack Compose.

## Features

- Configurable workout length (number of rounds) and round duration in seconds (5–3600).
- 10-second "Get Ready" countdown before the first round.
- Full-screen progress ring for the current round, with the remaining seconds counting down.
- Audible warning beeps for the last 3 seconds of a round and a start tone on every new round.
- Sound can be muted with a tap; the setting is remembered between sessions.
- Overall progress stripe showing the current round, the total, and the percentage completed.
- Pause / resume / stop during a workout.
- Lifetime stats (workouts completed and total minutes trained), shown by tapping the progress stripe.
- Screen stays on while a workout is running.
- The workout and its sounds go on in the background or with the screen off; a notification shows the round and the time left. Android asks once for permission to show it. If you refuse, the timer still works.
- Languages: English, Belarusian, Burmese, Dutch, French, German, Polish, Russian, Sinhala, Thai and Ukrainian. The app follows the phone's language; on Android 13 and later it can also be set per app.

The About screen, linked at the bottom of the setup screen, shows the version, credits and license.

## Building

```sh
./gradlew assembleDebug     # build the debug APK
```

Requires JDK 17 or newer and the Android SDK with platform `android-37.2`
(`sdkmanager "platforms;android-37.2"`). `minSdk` is 26. Set `ANDROID_HOME`, or write `sdk.dir=...` in
`local.properties`.

Checks: `bin/test` runs ktlint, detekt, the unit tests and Android Lint. The unit tests check the workout
timing and the sound decisions in `core/`, which is pure Kotlin without Android. Every build runs them
first, so a failing test stops it.

## Code style and checks

- **ktlint** with the `ktlint_official` style and the Compose Rules checks formatting and Compose
  usage. `./gradlew ktlintFormat` fixes most findings by itself. Settings are in `.editorconfig`.
- **detekt** with the Compose Rules looks for code smells: long or complex functions, magic numbers,
  swallowed exceptions. Settings are in `config/detekt/detekt.yml`. `config/detekt/baseline.xml`
  lists the findings that existed when detekt was added; only new findings fail the check. Fix one
  and run `./gradlew detektBaseline` to drop it from the list.
- **Android Lint** checks Android-specific issues.

## Install on your phone

1. On the phone, turn on Developer options (Settings › About phone › tap Build number 7 times),
   then turn on USB debugging in Settings › System › Developer options.
2. Connect the phone with USB and accept the prompt on the phone. `adb devices` must list it.
3. Install, or update over an older version, and start the app:

   ```sh
   bin/install-phone
   ```

   With more than one phone connected, pass its serial from `adb devices`:
   `bin/install-phone <serial>`.

Installing over the old version keeps your settings and stats. Uninstalling the app deletes them.

## Run in the emulator

```sh
bin/run-emulator [avd-name]
```

It uses the emulator that is already running, or starts the AVD you name (default: the first one in
`emulator -list-avds`), waits for it to boot, then builds, installs and starts the app.

## Release for Google Play

```sh
bin/release
```

It runs the tests and builds `app/build/outputs/bundle/release/app-release.aab`, signed with your upload key. The first
time, it explains how to create the key and a `keystore.properties` file pointing to it. Git ignores
that file and any `*.jks`; keep the key and its passwords safe and outside the project. Raise
`versionCode` in `app/build.gradle.kts` before each upload.

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md) — you may use, modify and share this software for
noncommercial purposes only. Copyright (c) 2026 Profy CommV.

Made by Yuri Leikind, published by Profy CommV (<http://profy.be>).
