import {useCallback, useEffect, useRef, useState} from "react"
import {PiClock, PiGearSix, PiHourglassMedium} from "react-icons/pi"
import {
  BATTERY_COLORS,
  getBatteryIcon,
  getBatteryStatus,
  isLightOn,
  sortLights,
} from "./battery.js"
import {Button} from "./components/button.jsx"
import {Card} from "./components/card.jsx"
import {
  ActionsDialog,
  ForgetDialog,
  RenameDialog,
  SettingsDialog,
} from "./components/dialog.jsx"
import {
  forgetLight,
  getLights,
  getSettings,
  getStatus,
  isNative,
  onLightsChanged,
  renameLight,
  requestPermissions,
  setSettings,
} from "./native/lumos-battery.js"
import {getDemoMenuName, isDemo} from "./native/demo.js"
import {ago} from "./utils/ago.js"
import {remainingText} from "./utils/remaining.js"

const getStatusMessage = ({
  permissionsGranted,
  bluetoothOn,
  backgroundScanActive,
}) => {
  if (!permissionsGranted)
    return "Permissions missing: background detection is off."
  if (backgroundScanActive) return null
  if (!bluetoothOn)
    return "Background detection is off (Bluetooth is disabled)."
  return "Background detection is off."
}

const LONG_PRESS_MS = 500
const LONG_PRESS_MOVE_PX = 10

function useLongPress(callback) {
  const timer = useRef(null)
  const origin = useRef(null)

  const cancel = () => {
    clearTimeout(timer.current)
    origin.current = null
  }

  return {
    onPointerDown: (event) => {
      origin.current = {x: event.clientX, y: event.clientY}
      timer.current = setTimeout(callback, LONG_PRESS_MS)
    },
    onPointerMove: (event) => {
      if (!origin.current) return
      const dx = event.clientX - origin.current.x
      const dy = event.clientY - origin.current.y
      if (Math.hypot(dx, dy) > LONG_PRESS_MOVE_PX) cancel()
    },
    onPointerUp: cancel,
    onPointerLeave: cancel,
    onPointerCancel: cancel,
    onContextMenu: (event) => event.preventDefault(),
  }
}

function LightRow({light, now, onLongPress}) {
  const longPress = useLongPress(onLongPress)
  const color = BATTERY_COLORS[getBatteryStatus(light.level)]
  const BatteryIcon = light.level == null ? null : getBatteryIcon(light.level)
  const hasRemaining = light.level != null && light.minutesPerPercent != null

  return (
    <Card
      {...longPress}
      className={`flex items-center gap-3 px-4 py-3 select-none ${light.on ? "" : "opacity-50"}`}
    >
      <span className="w-7 shrink-0" style={{color}}>
        {BatteryIcon && <BatteryIcon className="size-7" />}
      </span>
      <div className="min-w-0 flex-1">
        <p className="truncate font-medium">{light.name}</p>
        {light.level == null ? (
          <p className="text-xs text-muted-foreground">
            Waiting for battery level
          </p>
        ) : (
          <p className="grid grid-cols-[6.5rem_1fr] text-xs text-muted-foreground tabular-nums">
            <span className="flex min-w-0 items-center gap-1.5">
              <PiClock className="shrink-0" />
              <span className="truncate">{ago(now - light.readAt)}</span>
            </span>
            <span className="flex min-w-0 items-center gap-1.5">
              <PiHourglassMedium className="shrink-0" />
              <span className="truncate">
                {hasRemaining
                  ? `${remainingText(light.level, light.minutesPerPercent)} left`
                  : "estimating…"}
              </span>
            </span>
          </p>
        )}
      </div>
      <span className="text-3xl font-bold" style={{color}}>
        {light.level == null ? "–" : `${light.level}%`}
      </span>
    </Card>
  )
}

export default function App() {
  const [status, setStatus] = useState(null)
  const [lights, setLights] = useState([])
  const [lightGoneAfterMs, setLightGoneAfterMs] = useState(0)
  const [now, setNow] = useState(Date.now())
  const [acting, setActing] = useState(null)
  const [renaming, setRenaming] = useState(null)
  const [forgetting, setForgetting] = useState(null)
  const [settings, setSettingsState] = useState(null)
  const [settingsOpen, setSettingsOpen] = useState(false)

  const refreshStatus = useCallback(async () => {
    setStatus(await getStatus())
  }, [])

  const askPermissions = useCallback(async () => {
    await requestPermissions()
    await refreshStatus()
  }, [refreshStatus])

  useEffect(() => {
    if (!isNative()) return
    const refreshLights = async () => {
      const result = await getLights()
      setLights(result.lights)
      const demoMenu = isDemo() && getDemoMenuName()
      if (demoMenu)
        setActing(result.lights.find((light) => light.name === demoMenu))
      setLightGoneAfterMs(result.lightGoneAfterMs)
    }
    const refreshAll = () => Promise.all([refreshStatus(), refreshLights()])
    const onVisible = () => !document.hidden && refreshAll()
    const listener = onLightsChanged(refreshLights)
    const timer = setInterval(() => setNow(Date.now()), 15_000)
    document.addEventListener("visibilitychange", onVisible)
    getStatus().then((current) => {
      setStatus(current)
      if (!current.permissionsGranted) askPermissions()
    })
    refreshLights()
    getSettings().then(setSettingsState)
    return () => {
      listener.then((handle) => handle.remove())
      clearInterval(timer)
      document.removeEventListener("visibilitychange", onVisible)
    }
  }, [refreshStatus, askPermissions])

  if (!isNative()) {
    return (
      <main className="mx-auto max-w-md p-4">
        <p className="text-sm text-muted-foreground">
          Lumos Battery reads the phone's Bluetooth: open the Android app to see
          your lights.
        </p>
      </main>
    )
  }

  const rename = async (name) => {
    await renameLight(renaming.address, name)
    setRenaming(null)
  }

  const forget = async () => {
    await forgetLight(forgetting.address)
    setForgetting(null)
  }

  const changeSettings = async (changes) => {
    setSettingsState((current) => ({...current, ...changes}))
    await setSettings(changes)
    // Enabling the alert needs the notification permission
    if (changes.lowBatteryAlert && !status?.permissionsGranted)
      await askPermissions()
  }

  const granted = status?.permissionsGranted

  return (
    <main className="mx-auto flex max-w-md flex-col gap-3 p-4 pt-[max(1rem,env(safe-area-inset-top))]">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-semibold">Lumos battery</h1>
        <button
          type="button"
          aria-label="Settings"
          onClick={() => setSettingsOpen(true)}
          className="-mr-2 flex size-10 cursor-pointer items-center justify-center rounded-full text-muted-foreground"
        >
          <PiGearSix className="size-6" />
        </button>
      </div>
      {status && getStatusMessage(status) && (
        <p className="text-sm text-muted-foreground">
          {getStatusMessage(status)}
        </p>
      )}
      {status && !granted && (
        <Button onClick={askPermissions}>Grant permissions</Button>
      )}
      {lights.length === 0 && (
        <p className="text-sm text-muted-foreground">
          No light detected yet. Switch a light on near the phone.
        </p>
      )}
      {sortLights(
        lights.map((light) => ({
          ...light,
          on: isLightOn(light, now, lightGoneAfterMs),
        }))
      ).map((light) => (
        <LightRow
          key={light.address}
          light={light}
          now={now}
          onLongPress={() => setActing(light)}
        />
      ))}
      <ActionsDialog
        light={acting}
        onRename={() => {
          setRenaming(acting)
          setActing(null)
        }}
        onForget={() => {
          setForgetting(acting)
          setActing(null)
        }}
        onClose={() => setActing(null)}
      />
      <SettingsDialog
        open={settingsOpen}
        settings={settings}
        onChange={changeSettings}
        onClose={() => setSettingsOpen(false)}
      />
      <ForgetDialog
        light={forgetting}
        onConfirm={forget}
        onClose={() => setForgetting(null)}
      />
      <RenameDialog
        light={renaming}
        onSubmit={rename}
        onClose={() => setRenaming(null)}
      />
    </main>
  )
}
