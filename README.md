<p align="right"><b>English</b> | <a href="README.ru.md">Русский</a></p>

<p align="center">
  <img src="docs/logo.svg" width="128" height="128" alt="PickItUp! logo">
</p>

<h1 align="center">PickItUp!</h1>

<p align="center">
  Ozon and Wildberries pickup codes on your Pebble. Show the watch at the pickup point instead of
  reaching for the phone.
</p>

<p align="center">
  <img src="docs/screenshots/watch.png" alt="The watchapp on Pebble 2 Duo, Pebble Time (Wildberries QR), Time Round, Time 2, Round 2 (Wildberries) and the original Pebble (accounts list)">
</p>

<p align="center">
  <img src="docs/screenshots/phone-main.png" width="280" alt="Companion: main screen">
  &nbsp;&nbsp;
  <img src="docs/screenshots/phone-settings.png" width="280" alt="Companion: settings">
</p>

> [!NOTE]
> **Project status:** PickItUp! is maintained with AI (written mostly with Claude Code) and is at
> an early stage: it started as a personal project. Expect active development and possible bugs.
> See [Contributing](#contributing).

## How it works

- **Android companion** — you log in to Ozon or Wildberries once inside the app; it fetches your
  pickup code and sends it to the watch. Several accounts fit on one phone (e.g. the family's,
  or Ozon and Wildberries side by side): swipe between their codes. It wakes up on its own when
  the watch asks for the code, and can refresh it in the background (every N hours or daily at a
  set time). Ozon accounts moved to another country's site (ozon.by, ozon.kz...) work too.
- **Watchapp** — draws the code itself (Ozon: a Code 128 barcode, Wildberries: a QR code) and
  keeps it on the watch, so it works without a phone connection; Wildberries gives a week of
  daily codes and the watch moves to the next one at midnight by itself. One build for every Pebble: Pebble, Pebble Steel, Pebble Time,
  Time Steel, Time Round, Pebble 2, Pebble 2 Duo, Pebble Time 2, Pebble Round 2.

Watch buttons: SELECT — barcode / QR, hold SELECT — link to the phone app
(BACK closes it), UP / DOWN — previous / next account (with two or more, the watchapp opens on a
list of accounts). The footer shows when the code was updated ("upd today 14:05", or "outdated").

The companion is a Material 3 app with light and dark themes, Material You colours and a Russian
or English interface. It shows the same code on the phone, which watch is connected and whether it got each code,
and has a demo mode for screenshots. It checks GitHub Releases for new versions by itself and
installs an update in two taps (Android asks once to allow installs from PickItUp!).

## Install

Requires Android 12+ and the Pebble app (Core Devices).

1. Download `pickitup.apk` (the GitHub button below or [Releases](https://github.com/RealGrapie/PickItUp/releases/latest)),
   install it and log in to Ozon or Wildberries.
2. Install the watchapp from the Pebble App Store or Rebble, or sideload `pickitup.pbw` from the
   same release via the Pebble app.

<p align="center">
  <a href="https://github.com/RealGrapie/PickItUp/releases/latest/download/pickitup.apk"><img src="docs/badges/github-en.svg" height="48" alt="Get it on GitHub"></a>
  &nbsp;
  <a href="https://apps.repebble.com/a085bb50ce2e4a239f1a1870"><img src="docs/badges/pebble-appstore-en.svg" height="48" alt="Get it on Pebble App Store"></a>
  &nbsp;
  <a href="https://apps.rebble.io/en_US/application/6adfa2c6d0da320009a522f3"><img src="docs/badges/rebble-en.svg" height="48" alt="Get it on Rebble App Store"></a>
</p>

## Build

- Watch: Pebble SDK 4.44 — `cd watch && pebble build` → `build/watch.pbw`
- Android: `cd android && ./gradlew assembleRelease` (JDK 17+, Android SDK 37) →
  `app/build/outputs/apk/release/app-release.apk`. Unit tests: `./gradlew testDebugUnitTest`.

Release builds are signed with the key from `android/keystore.properties` (not in the repo:
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); without that file they get the debug
key, which is fine for your own builds. GitHub Actions builds the APK and runs the tests on every
push.

## Privacy

Your logins stay in the app's WebView on your phone (one separate profile per account).
PickItUp! itself has no analytics, trackers or servers: it only talks to the marketplaces' own
websites (which load their own scripts, as in a browser) and sends the code to the Pebble app on
the same phone. Anyone who has your code can collect your orders, so don't post screenshots of it.

## Disclaimer

PickItUp! is an unofficial app and is not affiliated with, endorsed by or connected to Ozon or
Wildberries. "Ozon" and "Wildberries" are trademarks of their respective owners. The app uses
their websites the same way a browser does, on behalf of the logged-in user; your session stays
on your phone.

## Contributing

PickItUp! is written mostly with AI (Claude Code) and developed through AI-assisted workflows.

- Issues with bugs or feature ideas are welcome.
- Pull requests are welcome too, but this is a personal project without formal contribution
  guidelines, and changes may be declined to keep it aligned with its author's needs.
- Code and architecture follow AI-friendly patterns: [CLAUDE.md](CLAUDE.md) holds the project
  context, conventions and hard-won rules, so start there, with or without an AI assistant.

## Roadmap

- [ ] More marketplaces
- [x] Several accounts on one phone, switching between their codes on the watch (1.6)
- [x] Wildberries (1.6)
- [x] The morning update comes exactly on time (1.5)
- [x] The Ozon login no longer drops after a few days (1.5)
- [x] No Ozon requests through a VPN (1.5)

## Acknowledgements

- [Mamkin-Xakep](https://github.com/Mamkin-Xakep) for the original idea of the app.

## License

[MIT](LICENSE) © 2026 Grapie. Material icons: Apache License 2.0 (Google).
Store badges use the Google Sans Flex and Roboto fonts (SIL OFL 1.1); the GitHub, Pebble App
Store and Rebble logos belong to their owners.
