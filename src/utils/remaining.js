export const remainingText = (level, minutesPerPercent) => {
  const minutes = Math.round(level * minutesPerPercent)
  if (minutes < 60) return `~${minutes} min`
  return `~${Math.floor(minutes / 60)} h ${String(minutes % 60).padStart(2, "0")}`
}
