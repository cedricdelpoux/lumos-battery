# lumos-battery

Capacitor 8 Android app (Vite + React + Tailwind web UI, Kotlin native code). See README.md and docs/.

- The dev server runs on http://localhost:5106.
- Build: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` then `npm run android` (vite build, cap sync, gradle assembleDebug). `android/local.properties` needs `sdk.dir`.
- Install: `npm run install:android`, launch `fr.cedricdelpoux.lumosbattery/.MainActivity`.
- Web UI: `src/` (`App.jsx`, `components/`, `battery.js` mirrors the thresholds of `Config.kt`, `native/lumos-battery.js` wraps the plugin). In a browser there is no native platform and the UI only shows a notice.
- All native code is Kotlin in `android/app/src/main/java/fr/cedricdelpoux/lumosbattery/`. The `android/` folder is committed; Capacitor regenerates `capacitor.build.gradle` and `capacitor.settings.gradle` on sync. Kotlin plugins and WorkManager/DataStore dependencies are added by hand in `android/app/build.gradle` and `android/build.gradle`; `minSdkVersion` is 31 in `android/variables.gradle`.
- Plugin `LumosBattery` (`LumosBatteryPlugin.kt`, registered in `MainActivity.kt`):
  - `getStatus()` -> `{permissionsGranted, bluetoothOn, backgroundScanActive}` (also re-registers the background scan).
  - `requestPermissions()` -> asks BLUETOOTH_SCAN and POST_NOTIFICATIONS, then starts the background scan.
  - `getLights()` -> `{lights: [{address, name, level, firmware, readAt, lastSeenAt, lostAt}], lightGoneAfterMs}`; the UI computes "on" with `isLightOn` (`battery.js`), same rule as `Presence.isPresent`.
  - `getSettings()` -> `{lowBatteryAlert, lowBatteryThreshold}` and `setSettings({lowBatteryAlert?, lowBatteryThreshold?})` (`Settings.kt`, DataStore; the alert is off by default, threshold 30, range 5-50).
  - `getAdvertJournalInfo()` -> `{path, sizeBytes, lines}` of `filesDir/adverts.csv`.
  - `rename({address, name})` -> renames and refreshes the report notification when shown.
  - `forget({address})` -> removes the light from the store and refreshes the report notification when shown (it comes back if detected again).
  - event `lightsChanged` -> emitted on every `LightStore` change.
- The app must stay read-only towards the lights: never write to them.
- The app must never connect to a light: a GATT connection switches the light off a few seconds later, and its standard Battery characteristic is stuck at 100 anyway. The level comes from the BLE adverts (see docs/advert-protocol.md): manufacturer data company `0x0F04`, payload `type cc netid(4) flag 06 [param]`, and when `type == 0x03` the last byte (index 8) is the battery percent, sent about every 78 s. `LumosAdvert.batteryLevel` parses it; `ScanReceiver` calls `LightStore.saveLevels`. `readAt` means "level received at".
- `AdvertJournal` appends `isoTime,epochMs,address,rssi,name,scanRecordHex` to `filesDir/adverts.csv` (deduplicated per address, 60 s repeat, rotated at 5 MB to `adverts.1.csv`) for debugging. Pull it with `adb shell run-as fr.cedricdelpoux.lumosbattery cat files/adverts.csv`.
- UI text is English; code, comments and docs are English.
- Icons: Phosphor only (`react-icons/pi`): Fill for battery icons, regular (outline) for the others. After changing the notification icons run `npm run icons`; `resources/icon.svg` is the single icon source: `npm run icons` generates the adaptive foreground, monochrome, background colour and legacy PNGs from it, and the README uses it as logo.
