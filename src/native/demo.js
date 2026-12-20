// Fixtures for the README screenshots, only used with ?demo in a browser
const MINUTE = 60_000
const LIGHT_GONE_AFTER_MS = 3 * MINUTE

const LIGHTS = [
  {name: "Front", level: 72, on: true, readMin: 1, rate: 3.0},
  {name: "Rear", level: 28, on: true, readMin: 1, rate: 2.0},
  {name: "Helmet", level: 54, on: true, readMin: 2, rate: 8.1},
  {name: "Kid front", level: 91, on: true, readMin: 1, rate: 3.0},
  {name: "Backpack", level: 13, on: false, readMin: 47, rate: 2.0},
  {name: "Kid rear", level: 41, on: false, readMin: 130, rate: null},
  {name: "Trailer", level: 9, on: false, readMin: 26, rate: 8.1},
  {name: "Saddle bag", level: 63, on: true, readMin: 1, rate: null},
]

export const isDemo = () => new URLSearchParams(location.search).has("demo")

export const getDemoMenuName = () =>
  new URLSearchParams(location.search).get("menu")

let settings = {lowBatteryAlert: false, lowBatteryThreshold: 30}
export const demoSettings = () => ({...settings})
export const setDemoSettings = (changes) => {
  settings = {...settings, ...changes}
}

export const demoStatus = () => ({
  permissionsGranted: true,
  bluetoothOn: true,
  backgroundScanActive: true,
})

export const demoLights = () => {
  const now = Date.now()
  return {
    lightGoneAfterMs: LIGHT_GONE_AFTER_MS,
    lights: LIGHTS.map(({name, level, on, readMin, rate}) => ({
      address: `C0:FF:EE:00:${name.length.toString(16).padStart(2, "0")}:${name.charCodeAt(0).toString(16).toUpperCase()}`,
      name,
      level,
      firmware: "1.6.7",
      readAt: now - readMin * MINUTE,
      lastSeenAt: now - (on ? readMin * MINUTE : (readMin + 5) * MINUTE),
      lostAt: on ? 0 : now - readMin * MINUTE,
      minutesPerPercent: rate,
    })),
  }
}
