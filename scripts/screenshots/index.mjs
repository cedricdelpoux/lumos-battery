// Regenerates docs/screens.png from the demo data (no real device needed).
import {execFileSync, spawn} from "node:child_process"
import {mkdirSync, readFileSync, writeFileSync} from "node:fs"
import {tmpdir} from "node:os"
import {join} from "node:path"
import {createElement} from "react"
import {renderToStaticMarkup} from "react-dom/server"
import * as pi from "react-icons/pi"

const root = new URL("../../", import.meta.url).pathname
const CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
const URL_BASE = "http://localhost:5106/"
const out = join(tmpdir(), "lumos-screens")
mkdirSync(out, {recursive: true})

const COLORS = {red: "#ef4444", orange: "#f59e0b", green: "#22c55e"}
const levelColor = (l) =>
  l < 15 ? COLORS.red : l < 30 ? COLORS.orange : COLORS.green
const batteryIcon = (l) =>
  l < 10
    ? "Empty"
    : l < 35
      ? "Low"
      : l < 65
        ? "Medium"
        : l < 90
          ? "High"
          : "Full"
const icon = (name, size, color, opacity = 1) =>
  renderToStaticMarkup(
    createElement(pi[name], {size, color, style: {opacity, flex: "none"}})
  )
const battery = (l, size, opacity) =>
  icon(`PiBatteryVertical${batteryIcon(l)}Fill`, size, levelColor(l), opacity)

// Same order as the notification: lights on first, then off ones, by level
const LIGHTS = [
  {name: "Rear", level: 28, on: true},
  {name: "Helmet", level: 54, on: true},
  {name: "Saddle bag", level: 63, on: true},
  {name: "Front", level: 72, on: true},
  {name: "Kid front", level: 91, on: true},
  {name: "Trailer", level: 9, on: false},
  {name: "Backpack", level: 13, on: false},
  {name: "Kid rear", level: 41, on: false},
]

const appIcon = readFileSync(join(root, "resources/icon.svg"), "utf8")
  .replace("<!--shape-->", "")
  .replace(' rx="24"', "")

const shade = `<!doctype html><meta charset="utf-8"><style>
*{box-sizing:border-box;margin:0}
body{width:390px;height:844px;overflow:hidden;font:14px/1.3 Roboto,"Helvetica Neue",Arial,sans-serif;color:#e6e1e5;
background:linear-gradient(#2b2830,#1c1b20 60%)}
.bar{display:flex;justify-content:space-between;padding:14px 22px 0;font-size:14px}
.date{padding:40px 24px 22px;font-size:34px;font-weight:400}
.date small{display:block;font-size:14px;opacity:.7;margin-top:4px}
.card{margin:0 12px 6px;background:#2f2d35;border-radius:24px;padding:14px 16px}
.head{display:flex;align-items:center;gap:8px;font-size:12px;opacity:.85;margin-bottom:10px}
.logo{width:20px;height:20px;border-radius:50%;overflow:hidden;display:block}
.logo.warning{display:flex;align-items:center;justify-content:center;background:#f59e0b}
.logo:not(.warning) svg{width:100%;height:100%;transform:scale(1.7)}
.row{display:flex;gap:6px;align-items:center}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px 16px}
.cell{display:flex;align-items:center;gap:6px;min-width:0}
.cell b{font-weight:400;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;flex:1}
.cell span{font-weight:500}
.age{display:flex;align-items:center;gap:6px;margin-top:14px;font-size:12px;opacity:.75}
h4{font-size:15px;font-weight:500}
p{opacity:.8;margin-top:2px}
.label{margin:18px 24px 8px;font-size:12px;opacity:.6}
</style>
<div class="bar"><span>8:42</span><span>5G &nbsp;100%</span></div>
<div class="date">Sun, Dec 20<small>Notifications</small></div>
<div class="label">Collapsed</div>
<div class="card">
  <div class="head"><span class="logo">${appIcon}</span>Lumos battery · now</div>
  <div class="row">${LIGHTS.map((l) => battery(l.level, 28, l.on ? 1 : 0.35)).join("")}</div>
</div>
<div class="label">Expanded</div>
<div class="card">
  <div class="head"><span class="logo">${appIcon}</span>Lumos battery · now</div>
  <div class="grid">${LIGHTS.map(
    (l) =>
      `<div class="cell" style="opacity:${l.on ? 1 : 0.4}">${battery(l.level, 26)}<b>${l.name}</b><span style="color:${levelColor(l.level)}">${l.level}%</span></div>`
  ).join("")}</div>
  <div class="age">${icon("PiClockFill", 14, "#e6e1e5")}2 min ago</div>
</div>
<div class="label">Alert (optional)</div>
<div class="card">
  <div class="head"><span class="logo warning">${icon("PiBatteryWarningVerticalFill", 14, "#ffffff")}</span>Lumos battery · 2 min</div>
  <h4>Low battery</h4>
  <p>Rear: 28%</p>
</div>`

// Drives headless Chrome over CDP to get a dark phone viewport
const PORT = 9333
const browser = spawn(
  CHROME,
  [
    "--headless=new",
    "--hide-scrollbars",
    "--disable-gpu",
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${join(out, "profile")}`,
    "about:blank",
  ],
  {stdio: "ignore"}
)
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const connect = async () => {
  for (let i = 0; i < 60; i++) {
    try {
      const pages = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
      const page = pages.find((p) => p.type === "page")
      if (page) return new WebSocket(page.webSocketDebuggerUrl)
    } catch {}
    await sleep(250)
  }
  throw new Error("Chrome did not start")
}

const open = async () => {
  const ws = await connect()
  await new Promise((r) => ws.addEventListener("open", r))
  let id = 0
  const pending = new Map()
  ws.addEventListener("message", ({data}) => {
    const message = JSON.parse(data)
    pending.get(message.id)?.(message)
  })
  return (method, params = {}) =>
    new Promise((resolve) => {
      pending.set(++id, resolve)
      ws.send(JSON.stringify({id, method, params}))
    })
}

let send
const shot = async (url, file, width, height, scale) => {
  send ??= await open()
  await send("Emulation.setDeviceMetricsOverride", {
    width,
    height,
    deviceScaleFactor: scale,
    mobile: false,
  })
  await send("Emulation.setEmulatedMedia", {
    features: [{name: "prefers-color-scheme", value: "dark"}],
  })
  await send("Page.navigate", {url})
  await sleep(1500)
  const {result} = await send("Page.captureScreenshot", {format: "png"})
  writeFileSync(file, Buffer.from(result.data, "base64"))
}

const vite = spawn("npx", ["vite", "--port", "5106", "--strictPort"], {
  cwd: root,
  stdio: "ignore",
})
try {
  for (let i = 0; i < 60; i++) {
    try {
      if ((await fetch(URL_BASE)).ok) break
    } catch {}
    await new Promise((r) => setTimeout(r, 500))
  }
  await shot(`${URL_BASE}?demo`, join(out, "list.png"), 390, 844, 3)
  await shot(`${URL_BASE}?demo&menu=Rear`, join(out, "menu.png"), 390, 844, 3)
  writeFileSync(join(out, "shade.html"), shade)
  await shot(
    `file://${join(out, "shade.html")}`,
    join(out, "shade.png"),
    390,
    844,
    3
  )

  const frame = (name) =>
    `<img src="data:image/png;base64,${readFileSync(join(out, name)).toString("base64")}">`
  writeFileSync(
    join(out, "screens.html"),
    `<!doctype html><meta charset="utf-8"><style>
*{margin:0}body{background:#000;width:1330px;height:924px;display:flex;gap:40px;padding:40px}
img{width:390px;height:844px;border-radius:36px;display:block}</style>
${["list.png", "menu.png", "shade.png"].map(frame).join("")}`
  )
  await shot(
    `file://${join(out, "screens.html")}`,
    join(root, "docs/screens.png"),
    1330,
    924,
    2
  )
} finally {
  browser.kill()
  vite.kill()
}
console.log(`Wrote docs/screens.png (frames in ${out})`)
