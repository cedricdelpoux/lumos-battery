// Renders the react-icons used by the notification to Android VectorDrawables, and the launcher icons.
import {execFileSync} from "node:child_process"
import {mkdirSync, readFileSync, writeFileSync} from "node:fs"
import {createElement} from "react"
import {renderToStaticMarkup} from "react-dom/server"
import * as pi from "react-icons/pi"

const res = new URL("../android/app/src/main/res/", import.meta.url).pathname
const drawable = `${res}drawable/`
mkdirSync(drawable, {recursive: true})

const ICONS = {
  ic_battery_empty: "PiBatteryVerticalEmptyFill",
  ic_battery_low: "PiBatteryVerticalLowFill",
  ic_battery_medium: "PiBatteryVerticalMediumFill",
  ic_battery_high: "PiBatteryVerticalHighFill",
  ic_battery_full: "PiBatteryVerticalFullFill",
  ic_stat_battery: "PiBatteryVerticalHighFill",
  ic_battery_warning: "PiBatteryWarningVerticalFill",
  ic_clock: "PiClockFill",
}

const toVector = (name) => {
  const svg = renderToStaticMarkup(createElement(pi[name]))
  const paths = [...svg.matchAll(/<path d="([^"]+)"/g)]
    .map(
      ([, d]) =>
        `    <path\n        android:fillColor="#FFFFFFFF"\n        android:pathData="${d}" />`
    )
    .join("\n")
  return `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="256"
    android:viewportHeight="256">
${paths}
</vector>
`
}

for (const [file, name] of Object.entries(ICONS)) {
  writeFileSync(`${drawable}${file}.xml`, toVector(name))
}

const source = readFileSync(
  new URL("../resources/icon.svg", import.meta.url),
  "utf8"
)

// Adaptive icon (API 26+) from resources/icon.svg
const fail = (what) => {
  throw new Error(`resources/icon.svg: ${what} not found`)
}
const background = source.match(
  /<rect id="bg"[^>]*fill="(#[0-9a-fA-F]{6})"/
)?.[1]
if (!background) fail("background rect")
const num = (v) => String(Number(v))
const groups = []
let current
for (const m of source.matchAll(/<(\/?)(g|path)\b([^>]*)>/g)) {
  const [, closing, tag, attrs] = m
  if (tag === "g") {
    current = closing ? undefined : {attrs, paths: []}
    if (current) groups.push(current)
  } else if (!closing) {
    const d = attrs.match(/\sd="([^"]+)"/)?.[1]
    if (!d) fail("path data")
    if (current) current.paths.push({d, stroke: true})
    else groups.push({attrs, paths: [{d, stroke: false}]})
  }
}
if (groups.length !== 2) fail("the text group and the battery path")
const strokeWidth = source.match(/stroke-width="(\d+)"/)?.[1]
if (!strokeWidth) fail("stroke-width")
const vectorPath = ({d, stroke}) =>
  stroke
    ? `        <path
            android:pathData="${d}"
            android:strokeColor="#FFFFFFFF"
            android:strokeWidth="${strokeWidth}"
            android:strokeLineCap="round"
            android:strokeLineJoin="round" />`
    : `        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="${d}" />`
const vectorGroup = ({attrs, paths}) => {
  const t = attrs.match(/translate\(([\d.]+) ([\d.]+)\) scale\(([\d.]+)\)/)
  if (!t) fail("group transform")
  return `    <group
        android:translateX="${num(t[1])}"
        android:translateY="${num(t[2])}"
        android:scaleX="${num(t[3])}"
        android:scaleY="${num(t[3])}">
${paths.map(vectorPath).join("\n")}
    </group>`
}
const foreground = `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
${groups.map(vectorGroup).join("\n")}
</vector>
`
mkdirSync(`${res}drawable-v24/`, {recursive: true})
writeFileSync(`${res}drawable-v24/ic_launcher_foreground.xml`, foreground)
writeFileSync(`${drawable}ic_launcher_monochrome.xml`, foreground)
writeFileSync(
  `${res}values/ic_launcher_background.xml`,
  `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF${background.slice(1).toUpperCase()}</color>
</resources>
`
)

// Legacy launcher PNGs (API < 26), cropped around the safe zone
const legacy = (shape) =>
  source
    .replace('viewBox="0 0 108 108"', 'viewBox="15 15 78 78"')
    .replace(' rx="24"', "")
    .replace("<!--shape-->", shape)
    .replace('<rect id="bg"', '<rect clip-path="url(#c)" id="bg"')
const SQUARE =
  '<clipPath id="c"><rect x="15" y="15" width="78" height="78" rx="17"/></clipPath>'
const ROUND = '<clipPath id="c"><circle cx="54" cy="54" r="39"/></clipPath>'
const SIZES = {mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192}
for (const [density, size] of Object.entries(SIZES)) {
  for (const [suffix, shape] of [
    ["ic_launcher", SQUARE],
    ["ic_launcher_round", ROUND],
  ]) {
    execFileSync(
      "rsvg-convert",
      ["-w", size, "-h", size, "-o", `${res}mipmap-${density}/${suffix}.png`],
      {input: legacy(shape)}
    )
  }
}
