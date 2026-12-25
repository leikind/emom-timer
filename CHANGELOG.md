# Changelog

## 1.1.0 - 2026-09-13

- The overall workout percentage now steps at the middle of a round instead of at its start
- The finish screen now shows the all-time workout and minute totals
- Stopping a workout now asks for confirmation
- Optional special set: name it, make it recur every 2nd to 5th round, and get a heads-up on the circle plus a distinct chime a quarter of a round before it starts
- The setup form no longer shifts when the special set option is switched on
- The first setup field is now called "Number of rounds", which is what it always set
- The finish screen now shows the real length of the workout instead of its number of rounds
- The app now follows the phone's language, with translations into Belarusian, Burmese, Dutch, French, German, Polish, Russian, Sinhala, Thai and Ukrainian; on Android 13 and later the language can also be set for this app alone
- Helper scripts in `bin/`: install on a phone, run in the emulator, run the tests and lint, and build a signed App Bundle for Google Play
- Going back during a workout now asks before stopping it
- The status bar icons are now readable when the phone uses the light theme
- The workout keeps running with its sounds when the app is in the background or the screen is off, and a notification shows the round and the time left
- New About screen with the version, credits and license, opened from a small link at the bottom of the setup screen; the version and author line is gone from the top
- The app now targets Android 17 and is built with current tools and libraries; on tablets it can rotate, and the workout screen fits a low landscape window
- The workout timing now has unit tests, and every build runs them first
- The code is now checked with ktlint, detekt and the Compose Rules, together with the tests and lint in `bin/test`
- The application ID is now `be.profy.emom`, so this version installs as a new app next to the old one and starts with default settings

## 1.0 - 2026-09-08

- First version
