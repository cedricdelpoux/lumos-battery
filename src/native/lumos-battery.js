import {Capacitor, registerPlugin} from "@capacitor/core"
import {
  demoLights,
  demoSettings,
  demoStatus,
  isDemo,
  setDemoSettings,
} from "./demo.js"

const LumosBattery = registerPlugin("LumosBattery")

export const isNative = () => isDemo() || Capacitor.isNativePlatform()

export const getStatus = () =>
  isDemo() ? Promise.resolve(demoStatus()) : LumosBattery.getStatus()

export const requestPermissions = () =>
  isDemo() ? Promise.resolve() : LumosBattery.requestPermissions()

export const getLights = () =>
  isDemo() ? Promise.resolve(demoLights()) : LumosBattery.getLights()

export const getSettings = () =>
  isDemo() ? Promise.resolve(demoSettings()) : LumosBattery.getSettings()

export const setSettings = (changes) => {
  if (!isDemo()) return LumosBattery.setSettings(changes)
  setDemoSettings(changes)
  return Promise.resolve()
}

export const renameLight = (address, name) =>
  isDemo() ? Promise.resolve() : LumosBattery.rename({address, name})

export const forgetLight = (address) =>
  isDemo() ? Promise.resolve() : LumosBattery.forget({address})

export const onLightsChanged = (callback) =>
  isDemo()
    ? Promise.resolve({remove: () => {}})
    : LumosBattery.addListener("lightsChanged", callback)

export const getAdvertJournalInfo = () => LumosBattery.getAdvertJournalInfo()
