package fr.cedricdelpoux.lumosbattery

import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import java.io.File
import java.time.Instant

private const val JOURNAL_NAME = "adverts.csv"
private const val JOURNAL_ROTATED_NAME = "adverts.1.csv"
private const val JOURNAL_MAX_BYTES = 5L * 1024 * 1024
private const val JOURNAL_REPEAT_MS = 60_000L
private const val JOURNAL_HEADER = "isoTime,epochMs,address,rssi,name,scanRecordHex"

/** Raw advertisement journal, kept for debugging the adverts. */
object AdvertJournal {
    private class Last(val hex: String, val at: Long)

    private val last = HashMap<String, Last>()
    private val seenPayloads = HashMap<String, MutableSet<String>>()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    private fun csv(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    @Synchronized
    fun record(context: Context, results: Collection<ScanResult>, now: Long) {
        val lines = StringBuilder()
        for (result in results) {
            val address = result.device.address
            val hex = result.scanRecord?.bytes?.toHex().orEmpty()
            val previous = last[address]
            if (previous != null && previous.hex == hex && now - previous.at < JOURNAL_REPEAT_MS) continue
            last[address] = Last(hex, now)
            if (seenPayloads.getOrPut(address) { HashSet() }.add(hex)) {
                Log.d(LOG_TAG, "new advert payload for $address: $hex")
            }
            val name = result.scanRecord?.deviceName.orEmpty()
            lines.append("${Instant.ofEpochMilli(now)},$now,$address,${result.rssi},${csv(name)},$hex\n")
        }
        if (lines.isEmpty()) return
        runCatching {
            val file = File(context.filesDir, JOURNAL_NAME)
            if (file.length() > JOURNAL_MAX_BYTES) {
                file.renameTo(File(context.filesDir, JOURNAL_ROTATED_NAME))
            }
            if (!file.exists() || file.length() == 0L) file.appendText("$JOURNAL_HEADER\n")
            file.appendText(lines.toString())
        }.onFailure { Log.d(LOG_TAG, "advert journal write failed: $it") }
    }

    data class Info(val path: String, val sizeBytes: Long, val lines: Int)

    fun info(context: Context): Info {
        val file = File(context.filesDir, JOURNAL_NAME)
        val count = if (file.exists()) file.useLines { seq -> seq.count() - 1 }.coerceAtLeast(0) else 0
        return Info(file.absolutePath, file.length(), count)
    }
}
