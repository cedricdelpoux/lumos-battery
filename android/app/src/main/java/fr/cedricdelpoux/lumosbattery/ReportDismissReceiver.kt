package fr.cedricdelpoux.lumosbattery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The user swiped the report away: the next detection starts a new session. */
class ReportDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Notifier.cancelAgeRefresh(app)
                LightStore.endSession(app)
            } finally {
                pending.finish()
            }
        }
    }
}
