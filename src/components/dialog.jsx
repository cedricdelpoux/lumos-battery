import * as Dialog from "@radix-ui/react-dialog"
import {
  PiBatteryWarningVerticalFill,
  PiCpu,
  PiPencilSimple,
  PiTrash,
} from "react-icons/pi"
import {BATTERY_COLORS, getBatteryStatus} from "../battery"

const CONTENT_CLASS =
  "fixed top-1/2 left-1/2 w-[calc(100%-2rem)] max-w-sm -translate-x-1/2 -translate-y-1/2 rounded-lg bg-card p-4 text-card-foreground shadow-lg"

export function ActionsDialog({light, onRename, onForget, onClose}) {
  return (
    <Dialog.Root
      open={Boolean(light)}
      onOpenChange={(open) => !open && onClose()}
    >
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/50" />
        <Dialog.Content className={CONTENT_CLASS}>
          <Dialog.Title className="truncate text-lg font-semibold">
            {light?.name}
          </Dialog.Title>
          <div className="mb-2 flex flex-col gap-0.5 text-xs text-muted-foreground">
            {light?.firmware && (
              <span className="flex items-center gap-1.5">
                <PiCpu className="shrink-0" />
                Firmware {light.firmware}
              </span>
            )}
            <span className="font-mono">{light?.address}</span>
          </div>
          <Dialog.Description className="sr-only">
            Actions for this light
          </Dialog.Description>
          <button
            type="button"
            onClick={onRename}
            className="flex h-11 w-full cursor-pointer items-center gap-3 text-base"
          >
            <PiPencilSimple className="size-5" />
            Rename
          </button>
          <button
            type="button"
            onClick={onForget}
            className="flex h-11 w-full cursor-pointer items-center gap-3 text-base text-red-600 dark:text-red-400"
          >
            <PiTrash className="size-5" />
            Forget
          </button>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

function AlertPreview({level, enabled}) {
  const color = BATTERY_COLORS[getBatteryStatus(level)]
  return (
    <div className={`flex flex-col gap-1 ${enabled ? "" : "opacity-40"}`}>
      <span className="text-xs text-muted-foreground">Preview</span>
      <div className="rounded-[20px] bg-zinc-800 px-4 py-3 text-zinc-100">
        <div className="mb-2 flex items-center gap-2 text-xs text-zinc-400">
          <span
            className="flex size-5 items-center justify-center rounded-full text-white"
            style={{backgroundColor: color}}
          >
            <PiBatteryWarningVerticalFill className="size-3.5" />
          </span>
          Lumos battery · now
        </div>
        <div className="text-sm font-semibold">Low battery</div>
        <div className="text-sm text-zinc-300">Rear: {level}%</div>
      </div>
    </div>
  )
}

export function SettingsDialog({open, settings, onChange, onClose}) {
  const enabled = Boolean(settings?.lowBatteryAlert)
  const threshold = settings?.lowBatteryThreshold ?? 30

  return (
    <Dialog.Root open={open} onOpenChange={(next) => !next && onClose()}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/50" />
        <Dialog.Content className={`${CONTENT_CLASS} flex flex-col gap-4`}>
          <Dialog.Title className="text-lg font-semibold">
            Settings
          </Dialog.Title>
          <Dialog.Description className="sr-only">
            Low battery alert
          </Dialog.Description>
          <label className="flex cursor-pointer items-start gap-3">
            <input
              type="checkbox"
              checked={enabled}
              onChange={(event) =>
                onChange({lowBatteryAlert: event.target.checked})
              }
              className="mt-0.5 size-5 shrink-0 cursor-pointer accent-zinc-500 dark:accent-zinc-300"
            />
            <span>
              <span className="block text-base">Low battery alert</span>
              <span className="block text-sm text-muted-foreground">
                Notify once when a light drops below the threshold.
              </span>
            </span>
          </label>
          <label
            className={`flex flex-col gap-2 ${enabled ? "" : "opacity-50"}`}
          >
            <span className="text-base">Alert below {threshold} %</span>
            <input
              type="range"
              min={5}
              max={50}
              step={5}
              value={threshold}
              disabled={!enabled}
              onChange={(event) =>
                onChange({lowBatteryThreshold: Number(event.target.value)})
              }
              className="w-full cursor-pointer accent-zinc-500 dark:accent-zinc-300 disabled:cursor-not-allowed"
            />
          </label>
          <AlertPreview level={threshold - 1} enabled={enabled} />
          <div className="flex justify-end">
            <button
              type="button"
              onClick={onClose}
              className="h-9 cursor-pointer rounded-md bg-primary px-4 text-sm font-medium text-primary-foreground"
            >
              Close
            </button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export function ForgetDialog({light, onConfirm, onClose}) {
  return (
    <Dialog.Root
      open={Boolean(light)}
      onOpenChange={(open) => !open && onClose()}
    >
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/50" />
        <Dialog.Content className={`${CONTENT_CLASS} flex flex-col gap-4`}>
          <Dialog.Title className="text-lg font-semibold">
            Forget {light?.name}?
          </Dialog.Title>
          <Dialog.Description className="text-sm text-muted-foreground">
            It will come back if it is detected again.
          </Dialog.Description>
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={onClose}
              className="h-9 cursor-pointer px-4 text-sm text-muted-foreground"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={onConfirm}
              className="h-9 cursor-pointer rounded-md bg-red-600 px-4 text-sm font-medium text-white"
            >
              Forget
            </button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

export function RenameDialog({light, onSubmit, onClose}) {
  const submit = (event) => {
    event.preventDefault()
    onSubmit(new FormData(event.currentTarget).get("name"))
  }

  return (
    <Dialog.Root
      open={Boolean(light)}
      onOpenChange={(open) => !open && onClose()}
    >
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-black/50" />
        <Dialog.Content className={CONTENT_CLASS}>
          <form onSubmit={submit} className="flex flex-col gap-4">
            <Dialog.Title className="text-lg font-semibold">
              Rename light
            </Dialog.Title>
            <Dialog.Description className="sr-only">
              New name of the light
            </Dialog.Description>
            <input
              name="name"
              defaultValue={light?.name}
              autoFocus
              className="h-10 rounded-md border border-input bg-background px-3 text-base"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={onClose}
                className="h-9 cursor-pointer px-4 text-sm text-muted-foreground"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="h-9 cursor-pointer rounded-md bg-primary px-4 text-sm font-medium text-primary-foreground"
              >
                OK
              </button>
            </div>
          </form>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
