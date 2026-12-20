package fr.cedricdelpoux.lumosbattery

import android.Manifest
import android.bluetooth.BluetoothManager
import android.os.Build
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.PermissionState
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val BLUETOOTH = "bluetooth"
private const val NOTIFICATIONS = "notifications"

@CapacitorPlugin(
    name = "LumosBattery",
    permissions = [
        Permission(
            alias = BLUETOOTH,
            strings = [Manifest.permission.BLUETOOTH_SCAN],
        ),
        Permission(alias = NOTIFICATIONS, strings = [Manifest.permission.POST_NOTIFICATIONS]),
    ],
)
class LumosBatteryPlugin : Plugin() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun load() {
        scope.launch {
            // The first emission is the current state, which getLights already returns
            LightStore.lights(context).drop(1).collect { notifyListeners("lightsChanged", JSObject()) }
        }
    }

    override fun handleOnDestroy() {
        scope.cancel()
    }

    // Before Android 13, notifications need no permission
    private fun hasPermissions() =
        getPermissionState(BLUETOOTH) == PermissionState.GRANTED &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                getPermissionState(NOTIFICATIONS) == PermissionState.GRANTED)

    @PluginMethod
    fun getStatus(call: PluginCall) {
        val granted = hasPermissions()
        val bluetoothOn = context.getSystemService(BluetoothManager::class.java).adapter?.isEnabled == true
        val result = JSObject()
        result.put("permissionsGranted", granted)
        result.put("bluetoothOn", bluetoothOn)
        result.put("backgroundScanActive", granted && LightScanner.registerBackground(context))
        call.resolve(result)
    }

    @PluginMethod
    override fun requestPermissions(call: PluginCall) {
        if (hasPermissions()) {
            call.resolve()
            return
        }
        val aliases = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            arrayOf(BLUETOOTH)
        } else {
            arrayOf(BLUETOOTH, NOTIFICATIONS)
        }
        requestPermissionForAliases(aliases, call, "onPermissionsResult")
    }

    @PermissionCallback
    private fun onPermissionsResult(call: PluginCall) {
        if (hasPermissions()) LightScanner.registerBackground(context)
        call.resolve()
    }

    @PluginMethod
    fun getLights(call: PluginCall) {
        scope.launch {
            val lights = JSArray()
            LightStore.snapshot(context).forEach { light ->
                val item = JSObject()
                item.put("address", light.address)
                item.put("name", light.name)
                item.put("level", light.level)
                item.put("firmware", light.firmware)
                item.put("readAt", light.readAt)
                item.put("lastSeenAt", light.lastSeenAt)
                item.put("lostAt", light.lostAt)
                light.minutesPerPercent?.let { item.put("minutesPerPercent", it) }
                lights.put(item)
            }
            val result = JSObject()
            result.put("lights", lights)
            result.put("lightGoneAfterMs", LIGHT_GONE_AFTER_MS)
            call.resolve(result)
        }
    }

    @PluginMethod
    fun getSettings(call: PluginCall) {
        scope.launch {
            val settings = SettingsStore.get(context)
            val result = JSObject()
            result.put("lowBatteryAlert", settings.lowBatteryAlert)
            result.put("lowBatteryThreshold", settings.lowBatteryThreshold)
            call.resolve(result)
        }
    }

    @PluginMethod
    fun setSettings(call: PluginCall) {
        scope.launch {
            SettingsStore.set(context, call.getBoolean("lowBatteryAlert"), call.getInt("lowBatteryThreshold"))
            call.resolve()
        }
    }

    @PluginMethod
    fun getAdvertJournalInfo(call: PluginCall) {
        val info = AdvertJournal.info(context)
        val result = JSObject()
        result.put("path", info.path)
        result.put("sizeBytes", info.sizeBytes)
        result.put("lines", info.lines)
        call.resolve(result)
    }

    @PluginMethod
    fun rename(call: PluginCall) {
        val address = call.getString("address")
        val name = call.getString("name")
        if (address == null || name == null) {
            call.reject("address and name are required")
            return
        }
        scope.launch {
            LightStore.rename(context, address, name)
            if (Notifier.isReportShown(context)) {
                val lights = LightStore.sessionSnapshot(context)
                Notifier.showReport(context, lights, Presence.anyPresent(lights, System.currentTimeMillis()))
            }
            call.resolve()
        }
    }

    @PluginMethod
    fun forget(call: PluginCall) {
        val address = call.getString("address")
        if (address == null) {
            call.reject("address is required")
            return
        }
        scope.launch {
            LightStore.forget(context, address)
            if (Notifier.isReportShown(context)) {
                val lights = LightStore.sessionSnapshot(context)
                Notifier.showReport(context, lights, Presence.anyPresent(lights, System.currentTimeMillis()))
            }
            call.resolve()
        }
    }
}
