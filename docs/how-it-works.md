# How it works

[Back to the README](../README.md)

This page describes what the app does behind the notification. The way the battery level is read from the lights is in the [advert protocol](advert-protocol.md).

## Architecture

- The web interface (Vite, React and Tailwind, in English) lives in `src/` and is bundled locally into the Capacitor app.
- The native code (Kotlin) lives in `android/app/src/main/java/fr/cedricdelpoux/lumosbattery/`. It handles the background scan, the advert parsing, the store, the notifications and the `LumosBattery` Capacitor plugin (`getStatus`, `requestPermissions`, `getLights`, `getAdvertJournalInfo`, `getSettings`, `setSettings`, `rename`, `forget` and the event `lightsChanged`).
- The icons are Phosphor Fill icons from `react-icons/pi`. `npm run icons` (`scripts/generate-icons.mjs`) renders the battery ones to Android VectorDrawables, and the legacy launcher PNGs from `resources/icon.svg`.
- The battery thresholds and icon levels (empty under 10, low under 35, medium under 65, high under 90, then full) live in `Config.kt` and are mirrored in `src/battery.js`.

## Detecting the lights

Two low-power background Bluetooth scans run through PendingIntents, so they survive a reboot and an app update. The first one uses ALL_MATCHES: it detects a light and saves the battery level carried by its adverts. The second one uses FIRST_MATCH and MATCH_LOST: it tells when a light goes off.

A light counts as on when it was seen after the last MATCH_LOST and within `LIGHT_GONE_AFTER_MS` (3 minutes). A light that is off does not advertise, so the report shows its last known level and when that level was received.

The app is read-only towards the lights: nothing is ever written to them, and the app never connects to them.

## The notification

The notification is silent and pinned, and it uses custom RemoteViews with no title. It lists only the lights detected during the current session. A session starts at the first detection and ends when the notification is dismissed, or after 2 hours with every light off (`SESSION_IDLE_RESET_MS`).

- Collapsed, it is a single row of battery icons in their level color. The lights that are on come first, then the lights detected earlier but now off, dimmed.
- Expanded, it shows a two-column grid with the same order and dimming, with the name and the exact percentage of each light, and the age of its last level.
- It is refreshed after each received level and when a light goes off. It becomes dismissible once no light is on, and tapping it opens the app.

## Remaining time

The app estimates the remaining time of each light from the observed discharge rate, in minutes per percent. The rate is measured over the last 5 percent lost, so it follows a mode change after about 5 %. A light that is off keeps the rate of its last use.

## Low battery alert

The alert is optional and off by default, and it is toggled in the settings of the app. It is sent once when a light drops below the threshold (30 % by default, adjustable from 5 to 50 %). It is armed again only after the level of that light went back to the threshold or above.

## Renaming and forgetting lights

A long press on a light in the app opens a menu to rename it or forget it. A forgotten light comes back if it is detected again.

## Advert journal

For debugging, the raw adverts are appended to `files/adverts.csv` in the app storage, with the columns `isoTime,epochMs,address,rssi,name,scanRecordHex`. Each address is deduplicated with a 60 second repeat, and the file is rotated at 5 MB to `adverts.1.csv`. You can pull it with:

```shell
adb shell run-as fr.cedricdelpoux.lumosbattery cat files/adverts.csv
```
