# Build and install

[Back to the README](../README.md)

There is no published APK yet, so the app is built from source and installed on your phone with `adb`. It needs Android 12 or later.

## Prerequisites

You need Node.js 22.12 or later, and Android Studio for its JDK and its Android SDK. Create `android/local.properties` with the absolute path of your SDK (this file is ignored by git):

```properties
sdk.dir=/Users/you/Library/Android/sdk
```

Then point `JAVA_HOME` to the JDK bundled with Android Studio and install the dependencies:

```shell
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
npm install
```

## Build

```shell
npm run android
```

This runs the Vite build, syncs Capacitor and assembles the debug APK with Gradle.

## Install on your phone

Enable USB debugging on your phone, connect it, then run:

```shell
npm run install:android
adb shell am start -n fr.cedricdelpoux.lumosbattery/.MainActivity
```

## First launch

The app asks for two permissions: Bluetooth (nearby devices) to listen to your lights, and notifications to show the battery report. Once both are granted, the background scan starts and the lights appear as soon as they are detected.

## Trying the interface in a browser

`npm run dev` serves the interface on http://localhost:5106. In a browser there is no Bluetooth, so the app only shows a notice.
