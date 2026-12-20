package fr.cedricdelpoux.lumosbattery

import android.os.Bundle
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {
    // Capacitor needs local plugins registered before the bridge starts
    override fun onCreate(savedInstanceState: Bundle?) {
        registerPlugin(LumosBatteryPlugin::class.java)
        super.onCreate(savedInstanceState)
    }
}
