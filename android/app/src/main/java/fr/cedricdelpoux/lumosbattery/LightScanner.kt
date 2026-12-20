package fr.cedricdelpoux.lumosbattery

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.util.Log

const val EXTRA_PRESENCE_SCAN = "presenceScan"
private const val REQUEST_ALL = 0
private const val REQUEST_PRESENCE = 2

object LightScanner {
    val filters: List<ScanFilter> = listOf(
        ScanFilter.Builder().setManufacturerData(LIGHT_COMPANY_ID, ByteArray(0)).build(),
        ScanFilter.Builder().setDeviceName(LIGHT_NAME).build(),
    )

    fun scanner(context: Context): BluetoothLeScanner? =
        context.getSystemService(BluetoothManager::class.java).adapter?.bluetoothLeScanner

    private fun pendingIntent(context: Context, presence: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context, if (presence) REQUEST_PRESENCE else REQUEST_ALL,
        Intent(context, ScanReceiver::class.java).putExtra(EXTRA_PRESENCE_SCAN, presence),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Registers the low-power background scans; returns true when the main scan is active. */
    @SuppressLint("MissingPermission")
    fun registerBackground(context: Context): Boolean {
        val scanner = scanner(context) ?: return false
        val all = start(scanner, pendingIntent(context, false), "all matches") {
            setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
        }
        // FIRST_MATCH / MATCH_LOST gives a real "light went off" signal
        start(scanner, pendingIntent(context, true), "presence") {
            setCallbackType(ScanSettings.CALLBACK_TYPE_FIRST_MATCH or ScanSettings.CALLBACK_TYPE_MATCH_LOST)
            setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            setNumOfMatches(ScanSettings.MATCH_NUM_ONE_ADVERTISEMENT)
        }
        return all
    }

    @SuppressLint("MissingPermission")
    private fun start(
        scanner: BluetoothLeScanner,
        pending: PendingIntent,
        label: String,
        configure: ScanSettings.Builder.() -> Unit,
    ): Boolean = try {
        scanner.stopScan(pending)
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).apply(configure).build()
        val code = scanner.startScan(filters, settings, pending)
        Log.d(LOG_TAG, "$label scan registered: result=$code")
        code == 0
    } catch (e: Exception) {
        Log.d(LOG_TAG, "$label scan registration failed: $e")
        false
    }
}
