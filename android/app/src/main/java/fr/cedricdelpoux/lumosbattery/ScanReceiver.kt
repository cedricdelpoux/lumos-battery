package fr.cedricdelpoux.lumosbattery

import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val results = intent.getParcelableArrayListExtra(
            BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT, ScanResult::class.java,
        )
        val callbackType = intent.getIntExtra(BluetoothLeScanner.EXTRA_CALLBACK_TYPE, -1)
        val presenceScan = intent.getBooleanExtra(EXTRA_PRESENCE_SCAN, false)
        val addresses = results?.map { it.device.address }?.distinct().orEmpty()
        val interactive = context.getSystemService(PowerManager::class.java).isInteractive
        Log.d(
            LOG_TAG,
            "scan delivery: presenceScan=$presenceScan callbackType=$callbackType " +
                "addresses=$addresses screenOn=$interactive error=${intent.getIntExtra(BluetoothLeScanner.EXTRA_ERROR_CODE, 0)}",
        )
        if (addresses.isEmpty()) return
        val lost = callbackType == ScanSettings.CALLBACK_TYPE_MATCH_LOST
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val now = System.currentTimeMillis()
                if (results != null) AdvertJournal.record(app, results, now)
                if (lost) {
                    LightStore.markLost(app, addresses, now)
                    Presence.refreshReport(app)
                } else {
                    for (address in addresses) LightStore.touch(app, address, now)
                    results?.let {
                        LightStore.saveFirmwares(app, it)
                        LightStore.saveLevels(app, it, now)
                    }
                    Presence.onDetection(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
