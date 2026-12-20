import {
  PiBatteryVerticalEmptyFill,
  PiBatteryVerticalFullFill,
  PiBatteryVerticalHighFill,
  PiBatteryVerticalLowFill,
  PiBatteryVerticalMediumFill,
} from "react-icons/pi"

// Mirrors Config.kt
export const LOW_BATTERY_THRESHOLD = 15
export const MEDIUM_BATTERY_THRESHOLD = 30

export const getBatteryStatus = (level) => {
  if (level == null) return "unknown"
  if (level < LOW_BATTERY_THRESHOLD) return "low"
  if (level < MEDIUM_BATTERY_THRESHOLD) return "medium"
  return "good"
}

export const BATTERY_COLORS = {
  unknown: "#9ca3af",
  low: "#ef4444",
  medium: "#f59e0b",
  good: "#22c55e",
}

const ICON_STEPS = [
  [10, PiBatteryVerticalEmptyFill],
  [35, PiBatteryVerticalLowFill],
  [65, PiBatteryVerticalMediumFill],
  [90, PiBatteryVerticalHighFill],
]

export const getBatteryIcon = (level) =>
  ICON_STEPS.find(([max]) => level < max)?.[1] ?? PiBatteryVerticalFullFill

// Same rule as Presence.isPresent in Kotlin; the gone delay comes from getLights
export const isLightOn = (light, now, lightGoneAfterMs) =>
  light.lastSeenAt > light.lostAt && now - light.lastSeenAt < lightGoneAfterMs

// On lights first, then by battery ascending
export const sortLights = (lights) =>
  [...lights].sort(
    (a, b) =>
      Number(b.on) - Number(a.on) ||
      (a.level ?? Infinity) - (b.level ?? Infinity)
  )
