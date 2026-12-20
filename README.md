<div align="center">
  <h1 align="center">lumos-battery</h1>
  <br/>
  <p>
    <img src="./resources/icon.svg" alt="lumos-battery" height="100px">
  </p>
  <br/>

[![Build Status][badge-build]][actions] [![PRs welcome][badge-prs]](./CONTRIBUTING.md) [![MIT license][badge-licence]](./LICENSE) [![Sponsor][badge-sponsor]](#support-this-project)

</div>

---

An Android app that shows the battery level of Lumos Firefly Mini bike lights in a silent notification. It reads the level passively from the Bluetooth adverts of the lights, and it never connects to them.

<img src="docs/screens.png" alt="The light list, the long-press menu and the battery notification">

Capacitor Android app that keeps a battery report of Lumos Firefly Mini bike lights (BLE).
The official app gives no low-battery warning.

- Two low-power background BLE scans (PendingIntents, survive reboot and app update): one with ALL_MATCHES detects a light and saves the battery level carried by its adverts, one with FIRST_MATCH/MATCH_LOST tells when a light goes off.
- The battery level is read from the BLE adverts (see "Advert protocol" below). The app never connects to a light. The raw adverts are journaled to `files/adverts.csv` for debugging (`isoTime,epochMs,address,rssi,name,scanRecordHex`, rotated at 5 MB). Pull it with `adb shell run-as fr.cedricdelpoux.lumosbattery cat files/adverts.csv`.
- An optional low battery alert (off by default, toggled in the settings of the app) is sent once when a light drops below a threshold (30 % by default, adjustable from 5 to 50 %), and again only after its level went back to the threshold or above.
- A silent, pinned notification (custom RemoteViews, no title) lists only the lights detected during the current session (it starts at the first detection and ends when the notification is dismissed, or after 2 hours with every light off, `SESSION_IDLE_RESET_MS`). Collapsed, it is a single row of battery icons in their level color: the lights that are on first (seen after the last scanner MATCH_LOST and within `LIGHT_GONE_AFTER_MS`, 3 minutes), then the lights detected earlier but now off, dimmed. Expanded, it shows a 2-column grid (same order and dimming) with name and exact percentage, and the age of the last level. It is refreshed after each received level and when a light goes off, and becomes dismissible once none is on. Tapping it opens the app.
- Long-pressing a light in the app opens a menu to rename it or forget it (a forgotten light comes back if it is detected again).
- The app estimates the remaining time per light from the observed discharge rate (minutes per percent, measured over the last 5 percent lost, so it follows a mode change after about 5 %; an off light keeps the rate of its last use).
- A light that is off does not advertise, so the report shows the last known level and when its level was received.
- The app is read-only towards the lights: nothing is ever written to them.

## Architecture

- Web UI (Vite + React + Tailwind, English) in `src/`, bundled locally into the Capacitor app.
- Native code (Kotlin) in `android/app/src/main/java/fr/cedricdelpoux/lumosbattery/`: background scan, advert parsing, store, notifications and the `LumosBattery` Capacitor plugin (`getStatus`, `requestPermissions`, `getLights`, `getAdvertJournalInfo`, `getSettings`, `setSettings`, `rename`, `forget`, event `lightsChanged`).
- Icons are Phosphor Fill icons from `react-icons/pi`. `npm run icons` (`scripts/generate-icons.mjs`) renders the battery ones to Android VectorDrawables and the legacy launcher PNGs from `resources/icon.svg`.
- Battery thresholds and icon levels (empty < 10, low < 35, medium < 65, high < 90, full) live in `Config.kt` and are mirrored in `src/battery.js`.

## Build and install

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
npm install
npm run android
npm run install:android
adb shell am start -n fr.cedricdelpoux.lumosbattery/.MainActivity
```

`android/local.properties` needs `sdk.dir=~/Library/Android/sdk` (absolute path). `npm run dev` serves the UI on http://localhost:5106, where only a notice is shown since there is no Bluetooth.

## Advert protocol (firmware V1.67)

- Advertised name `FFMini`; while on, "LMM" adverts with manufacturer data company id `0x0F04` (`0b ff 04 0f ...` or `0c ff 04 0f ...` in the raw record).
- Manufacturer payload (bytes after the company id): `type(1) cc(1) netid(4) flag(1) 06(1) [param(1)]`, for example `03 cc 1a2b3c4d 80 06 42`.
- `type == 0x03`: the last byte (`param`, index 8) is the battery level in percent. Measured on a red light in steady mode, the remaining time is roughly proportional to it (36 % → 43 min, 16 % → 12 min, 7 % → 5 min) and the light switches off around 1 %. The app shows the advertised percent as is, red under 15 % (about 15 min left) and orange under 30 %. It is sent about every 78 s per light. Other types (`0x00` with param `04` or none, `0x06` with param `00`) are not battery and are ignored.
- The FFMini advert also carries manufacturer data with company id `0x0000` holding the firmware version as `major minor patch` (`01 06 07` is 1.6.7, shown as "V1.6(7)" by the official tool).
- The standard GATT Battery characteristic (`0x2A19`) always reads 100, so it is useless. Connecting to a light switches it off a few seconds later, so the app never connects.

The discharge measurements per mode (red steady and blinking, white normal and boost) and the reasons behind the color and recharge thresholds are in [docs/battery-measurements.md](docs/battery-measurements.md).

## Disclaimer

This is an unofficial project. It is not affiliated with or endorsed by Lumos / LumenLabs, and "Lumos" is their trademark.

## Support this project

<p align="center">
  <a href="https://github.com/cedricdelpoux"><img src="https://images.weserv.nl/?url=github.com/cedricdelpoux.png&w=128&h=128&fit=cover&mask=circle" width="64" height="64" alt="Cédric Delpoux"></a>
</p>

<p align="center">
  Hi, I'm <a href="https://cedricdelpoux.fr/en">Cédric</a>.<br>
  Between my three kids, I maintain <a href="https://github.com/cedricdelpoux">open source projects</a> during my free time.<br>
  If my work is useful to you, a star, a one-time tip or a monthly sponsorship all help a lot.<br>
  Thank you very much!
</p>

<p align="center">
  <a href="https://thanks.dev/u/gh/cedricdelpoux"><img src="https://img.shields.io/badge/thanks.dev-000000?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyMCI%2BPHBhdGggZmlsbD0ibm9uZSIgc3Ryb2tlPSIjZmZmIiBzdHJva2Utd2lkdGg9IjIuNiIgZD0iTTkgMkM2IDIgNS41IDMgNS41IDUuNVY4QzUuNSA5LjMgNC41IDEwIDIgMTBDNC41IDEwIDUuNSAxMC43IDUuNSAxMlYxNC41QzUuNSAxNyA2IDE4IDkgMThNMTUgMkMxOCAyIDE4LjUgMyAxOC41IDUuNVY4QzE4LjUgOS4zIDE5LjUgMTAgMjIgMTBDMTkuNSAxMCAxOC41IDEwLjcgMTguNSAxMlYxNC41QzE4LjUgMTcgMTggMTggMTUgMTgiLz48L3N2Zz4%3D" alt="thanks.dev"></a>
  <a href="https://github.com/sponsors/cedricdelpoux"><img src="https://img.shields.io/badge/GitHub%20Sponsors-ea4aaa?style=for-the-badge&logo=githubsponsors&logoColor=white" alt="GitHub Sponsors"></a>
  <a href="https://ko-fi.com/cedricdelpoux"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Ko-fi"></a>
  <a href="https://paypal.me/cedricdelpoux"><img src="https://img.shields.io/badge/PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white" alt="PayPal"></a>
</p>

[badge-build]: https://img.shields.io/github/actions/workflow/status/cedricdelpoux/lumos-battery/ci.yml?branch=main&style=flat-square
[badge-licence]: https://img.shields.io/badge/license-MIT-blue.svg?style=flat-square
[badge-prs]: https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat-square
[badge-sponsor]: https://img.shields.io/badge/sponsor-%E2%99%A5-ea4aaa.svg?style=flat-square
[actions]: https://github.com/cedricdelpoux/lumos-battery/actions/workflows/ci.yml
