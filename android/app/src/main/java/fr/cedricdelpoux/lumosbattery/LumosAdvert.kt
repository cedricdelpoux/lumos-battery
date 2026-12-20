package fr.cedricdelpoux.lumosbattery

import android.bluetooth.le.ScanResult

private const val TYPE_BATTERY = 0x03
private const val BATTERY_INDEX = 8

object LumosAdvert {
    /** Battery percent carried by the "type 0x03" manufacturer adverts, null for any other advert. */
    fun batteryLevel(result: ScanResult): Int? {
        val payload = result.scanRecord?.getManufacturerSpecificData(LIGHT_COMPANY_ID) ?: return null
        if (payload.size <= BATTERY_INDEX || payload[0].toInt() != TYPE_BATTERY) return null
        return (payload[BATTERY_INDEX].toInt() and 0xFF).takeIf { it in 0..100 }
    }

    /** Firmware version `major.minor.patch` carried by the FFMini advert, null when absent. */
    fun firmware(result: ScanResult): String? {
        val payload = result.scanRecord?.getManufacturerSpecificData(FIRMWARE_COMPANY_ID) ?: return null
        if (payload.size < 3) return null
        return payload.take(3).joinToString(".") { (it.toInt() and 0xFF).toString() }
    }
}
