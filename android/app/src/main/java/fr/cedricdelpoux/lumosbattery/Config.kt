package fr.cedricdelpoux.lumosbattery

const val LOW_BATTERY_THRESHOLD = 15
const val MEDIUM_BATTERY_THRESHOLD = 30

const val DEFAULT_ALERT_THRESHOLD = MEDIUM_BATTERY_THRESHOLD

enum class BatteryStatus { Unknown, Low, Medium, Good }

fun batteryStatus(level: Int?): BatteryStatus = when {
    level == null -> BatteryStatus.Unknown
    level < LOW_BATTERY_THRESHOLD -> BatteryStatus.Low
    level < MEDIUM_BATTERY_THRESHOLD -> BatteryStatus.Medium
    else -> BatteryStatus.Good
}

// Mirrored in src/battery.js
const val EMPTY_BATTERY_THRESHOLD = 10
const val LOW_ICON_THRESHOLD = 35
const val MEDIUM_ICON_THRESHOLD = 65
const val HIGH_ICON_THRESHOLD = 90

const val COLOR_RED = 0xFFEF4444.toInt()
const val COLOR_ORANGE = 0xFFF59E0B.toInt()
const val COLOR_GREEN = 0xFF22C55E.toInt()
const val COLOR_UNKNOWN = 0xFF9CA3AF.toInt()

fun batteryColor(level: Int?): Int = when (batteryStatus(level)) {
    BatteryStatus.Unknown -> COLOR_UNKNOWN
    BatteryStatus.Low -> COLOR_RED
    BatteryStatus.Medium -> COLOR_ORANGE
    BatteryStatus.Good -> COLOR_GREEN
}

fun batteryIcon(level: Int): Int = when {
    level < EMPTY_BATTERY_THRESHOLD -> R.drawable.ic_battery_empty
    level < LOW_ICON_THRESHOLD -> R.drawable.ic_battery_low
    level < MEDIUM_ICON_THRESHOLD -> R.drawable.ic_battery_medium
    level < HIGH_ICON_THRESHOLD -> R.drawable.ic_battery_high
    else -> R.drawable.ic_battery_full
}

fun List<Light>.sortedByBattery(): List<Light> = sortedBy { it.level ?: Int.MAX_VALUE }
// Fallback when the scanner reports no MATCH_LOST; mirrored to the UI through getLights
const val LIGHT_GONE_AFTER_MS = 3 * 60 * 1000L
// A report session whose lights have all been off this long is replaced by a new one
const val SESSION_IDLE_RESET_MS = 2 * 60 * 60 * 1000L
// Percent lost used for the rate, so it follows a mode change (about 7 min in boost, 40 min blinking)
const val RATE_WINDOW = 5
const val LOG_TAG = "LumosBattery"

const val LIGHT_NAME = "FFMini"
const val LIGHT_COMPANY_ID = 0x0F04
// The FFMini advert carries the firmware version under the zero company id
const val FIRMWARE_COMPANY_ID = 0x0000
