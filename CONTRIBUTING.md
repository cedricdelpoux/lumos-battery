# Contributing

Pull requests are welcome, and thank you for taking the time to help. For bugs and feature requests, please [create an issue](https://github.com/cedricdelpoux/lumos-battery/issues).

## Setup

You need Node.js 22.12 or later, and Android Studio for its JDK and its Android SDK. Create `android/local.properties` with the absolute path of your SDK (this file is ignored by git):

```properties
sdk.dir=/Users/you/Library/Android/sdk
```

Then point `JAVA_HOME` to the JDK bundled with Android Studio and install the dependencies:

```shell
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
npm install
```

## Commands

```shell
npm run dev              # web UI on http://localhost:5106, without Bluetooth
npm run android          # vite build, cap sync and gradle assembleDebug
npm run install:android  # adb install of the debug APK
npm run icons            # regenerate the notification icons and the launcher icons (from resources/icon.svg)
```

The dev server is pinned to port 5106. In a browser there is no native platform, so the UI only shows a notice: the Bluetooth features need a real Android device. After `npm run install:android`, launch the app with `adb shell am start -n fr.cedricdelpoux.lumosbattery/.MainActivity`.

The raw adverts received by the app are journaled for debugging. You can pull the journal with:

```shell
adb shell run-as fr.cedricdelpoux.lumosbattery cat files/adverts.csv
```

## Rules for the lights

The app must stay read-only towards the lights. Please never write to them, and never connect to a light: a GATT connection switches it off a few seconds later. The battery level comes from the Bluetooth adverts only, as described in the [advert protocol](README.md#advert-protocol-firmware-v167).

## Commit messages

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org): `type: subject`, for example `fix:`, `feat:`, `chore:` or `docs:`. The subject starts with a verb in the imperative mood, such as `fix: refresh the notification when a light goes off`.
